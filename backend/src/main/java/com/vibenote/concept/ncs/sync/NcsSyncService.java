package com.vibenote.concept.ncs.sync;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ncs.sync.dto.NcsSyncResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 관리자 NCS 동기화 (K-2a AC10·AC11). 모든 쪽을 트랜잭션 밖에서 받아 6종 세분류·구버전 제외로 거른 뒤, 짧은 트랜잭션 하나로 upsert한다. 받다가
 * 실패하면 아무것도 쓰지 않는다. 능력단위는 지우지 않는다 (카드 연결 보존). 거르는 규칙은 스냅샷 생성기 {@code scripts/lib/ncs.mjs}와 같다.
 */
@Service
public class NcsSyncService {

    private static final Logger log = LoggerFactory.getLogger(NcsSyncService.class);

    /** 응답의 전체 건수가 어긋나도 끝없이 돌지 않게 (12-02 기준 16쪽) */
    static final int MAX_PAGES = 100;

    private final NcsProperties props;
    private final NcsClient ncsClient;
    private final NcsSyncMapper ncsSyncMapper;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public NcsSyncService(
            NcsProperties props,
            NcsClient ncsClient,
            NcsSyncMapper ncsSyncMapper,
            TransactionTemplate transactionTemplate,
            Clock clock) {
        this.props = props;
        this.ncsClient = ncsClient;
        this.ncsSyncMapper = ncsSyncMapper;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    public NcsSyncResponse sync() {
        if (!props.hasServiceKey()) throw new BusinessException(ErrorCode.NCS_001);
        Map<String, NcsApiItem> kept = fetchKept();
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        NcsSyncResponse result = transactionTemplate.execute(status -> save(kept, now));
        log.info("NCS 동기화: {}", result);
        return result;
    }

    /** 코드 순서를 지키며 같은 코드는 한 번만. 전체 마감({@code ncs.total-timeout})을 넘으면 남은 쪽을 받지 않는다 (O-1a AC10) */
    private Map<String, NcsApiItem> fetchKept() {
        Map<String, NcsApiItem> kept = new LinkedHashMap<>();
        int received = 0;
        Instant deadline = clock.instant().plus(props.totalTimeout());
        try {
            for (int pageNo = 1; pageNo <= MAX_PAGES; pageNo++) {
                NcsPage page = ncsClient.fetchPage(pageNo, props.pageSize());
                received += page.items().size();
                page.items().stream()
                        .filter(NcsApiItem::kept)
                        .forEach(i -> kept.putIfAbsent(i.code(), i));
                if (page.items().isEmpty() || received >= page.totalCount()) return kept;
                if (clock.instant().isAfter(deadline)) {
                    log.warn(
                            "NCS 동기화: 전체 마감 {}을 넘어 {}쪽에서 멈춤 (받은 {}/{}건)",
                            props.totalTimeout(),
                            pageNo,
                            received,
                            page.totalCount());
                    throw new BusinessException(ErrorCode.NCS_002);
                }
            }
        } catch (NcsApiException e) {
            throw new BusinessException(ErrorCode.NCS_002);
        }
        log.warn("NCS 동기화: {}쪽을 넘어 멈춤 (받은 {}건)", MAX_PAGES, received);
        return kept;
    }

    private NcsSyncResponse save(Map<String, NcsApiItem> kept, LocalDateTime now) {
        Map<String, NcsUnitRow> existing =
                ncsSyncMapper.findAll().stream()
                        .collect(Collectors.toMap(NcsUnitRow::code, Function.identity()));
        int created = 0;
        int updated = 0;
        int unchanged = 0;
        for (NcsApiItem item : kept.values()) {
            NcsUnitRow row = NcsUnitRow.of(item, now);
            NcsUnitRow old = existing.get(item.code());
            if (old == null) created++;
            else if (old.sameContent(row)) unchanged++;
            else updated++;
            // 같아도 받은 시각을 남긴다: 시드(R__seed_ncs_units.sql)가 더 오래된 스냅샷으로 덮어쓰지 않는다
            ncsSyncMapper.upsert(row);
        }
        return new NcsSyncResponse(kept.size(), created, updated, unchanged);
    }
}
