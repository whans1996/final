package com.vibenote.analysis.concept;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.concept.AnalysisConceptMapper.LinkRow;
import com.vibenote.analysis.concept.ExtractedConcept.NewConcept;
import com.vibenote.analysis.version.BaseLinks;
import com.vibenote.analysis.version.VersionCompareService;
import com.vibenote.concept.ConceptDraftService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 검증한 개념 항목을 저장한다 (F-08 AC1·AC5, K-1 AC7·AC10). 기준 분석이 있으면 안 바뀐 파일의 연결을 복사해 채운다 (P-1b AC4). 새 초안
 * INSERT와 analysis_concepts INSERT를 한 트랜잭션으로 한다.
 */
@Service
public class ConceptLinkService {

    private static final Logger log = LoggerFactory.getLogger(ConceptLinkService.class);

    private final ConceptDraftService draftService;
    private final AnalysisConceptMapper mapper;
    private final AnalysisService analysisService;
    private final VersionCompareService versionCompareService;
    private final ConceptExtractProperties properties;

    public ConceptLinkService(
            ConceptDraftService draftService,
            AnalysisConceptMapper mapper,
            AnalysisService analysisService,
            VersionCompareService versionCompareService,
            ConceptExtractProperties properties) {
        this.draftService = draftService;
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.versionCompareService = versionCompareService;
        this.properties = properties;
    }

    /**
     * @param items {@link ConceptResponseParser}가 정리한 항목 (상한·중복 처리 끝)
     */
    @Transactional
    public void save(long analysisId, List<ExtractedConcept> items) {
        save(analysisId, items, null, false);
    }

    /**
     * @param items {@link ConceptResponseParser}가 정리한 항목 (상한·중복 처리 끝)
     * @param base 추출 전에 읽어 둔 기준 분석의 연결 (P-1b AC4). 없으면 null
     */
    @Transactional
    public void save(long analysisId, List<ExtractedConcept> items, BaseLinks base) {
        save(analysisId, items, base, false);
    }

    /**
     * 연결을 저장하고 같은 트랜잭션에서 추출 결과 상태(READY·EMPTY·FAILED, WP-5 AC34)를 남긴다. 저장과 상태 사이에 끊겨 상태가 null로 남지
     * 않게 한 번에 쓰고, 그 사이 취소·삭제됐으면 상태도 쓰지 않는다.
     *
     * @param failed 추출이 실패했는지 (실패면 FAILED, 아니면 숨기지 않은 연결 수로 READY·EMPTY)
     */
    @Transactional
    public void save(
            long analysisId, List<ExtractedConcept> items, BaseLinks base, boolean failed) {
        // LLM을 기다리는 동안 탈퇴로 중단·삭제됐으면 초안도 연결도 남기지 않는다 (#91)
        if (!analysisService.lockInProgress(analysisId)) {
            return;
        }
        int inserted = insertLinks(analysisId, items, Set.of(), properties.maxLinks());
        // P-1b AC4: 기준 분석의 연결을 안 바뀐 파일로 복사해 남은 자리를 채우고 새 개념을 표시한다 (기준이 없으면 아무것도 하지 않는다)
        versionCompareService.copyConceptLinks(analysisId, base, properties.maxLinks() - inserted);
        mapper.markExtracted(analysisId, failed);
    }

    /**
     * 다시 뽑기 결과를 저장하고 상태를 끝낸다 (WP-5 AC35). 이미 연결된 카드(숨긴 연결·손으로 단 연결 포함)는 건드리지 않고 새 카드의 AI 연결만 남은
     * 자리({@code max-links} − 지금 연결 수)만큼 더한다. 그 사이 삭제·재시작 정리로 RUNNING이 아니면 아무것도 하지 않는다.
     *
     * @param items 추출 결과. 추출이 실패했으면 null
     */
    @Transactional
    public void saveRerun(long analysisId, List<ExtractedConcept> items, Integer attempt) {
        // UC-1: 실행 번호가 다르면(감시가 실패시킨 뒤 다시 요청됨) 이 옛 실행의 결과는 버린다
        if (mapper.lockRerunning(analysisId, attempt).isEmpty()) {
            return;
        }
        if (items != null) {
            List<Long> linked = mapper.findLinkedConceptIds(analysisId);
            int cap = Math.max(0, properties.maxLinks() - linked.size());
            // 남은 자리보다 많은 새 초안 카드를 만들지 않게 미리 자른다
            List<ExtractedConcept> fresh =
                    items.stream()
                            .filter(i -> i.conceptId() == null || !linked.contains(i.conceptId()))
                            .limit(cap)
                            .toList();
            insertLinks(analysisId, fresh, Set.copyOf(linked), cap);
        }
        mapper.finishRerun(analysisId, items == null, attempt);
    }

    /**
     * 초안을 만들고 연결을 넣는다. {@code skip}에 든 카드와 {@code cap}을 넘는 연결은 넣지 않는다.
     *
     * @return 넣은 연결 수
     */
    private int insertLinks(
            long analysisId, List<ExtractedConcept> items, Set<Long> skip, int cap) {
        // 동시에 도는 분석끼리 같은 이름들을 반대 순서로 INSERT하면 데드락이 나므로 초안은 이름 순으로 먼저 만든다
        Map<NewConcept, Long> created = new HashMap<>();
        items.stream()
                .map(ExtractedConcept::draft)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(d -> d.name().toLowerCase(Locale.ROOT)))
                .forEach(d -> created.put(d, create(d)));

        // 이름이 콜레이션으로만 같거나(악센트 등) 카탈로그를 읽은 뒤 숨겨진 카드에 UNIQUE 충돌로 닿으면 연결하지 않는다 (K-1 AC10)
        Set<Long> hidden = draftService.findHiddenIds(created.values());
        List<LinkRow> links = new ArrayList<>();
        Set<Long> seen = new HashSet<>(hidden);
        seen.addAll(skip);
        for (ExtractedConcept item : items) {
            long conceptId =
                    item.conceptId() != null ? item.conceptId() : created.get(item.draft());
            // 초안이 UNIQUE 충돌로 이미 연결한 카드를 가리키면 PK가 겹치므로 첫 항목만 쓴다
            if (links.size() < cap && seen.add(conceptId)) {
                links.add(
                        LinkRow.of(conceptId, item.fileId(), item.lineHint(), item.contextNote()));
            }
        }
        // 카탈로그를 읽은 뒤 관리자가 지운 카드(F-13)는 FK 위반 대신 빠진다 (#77)
        int inserted = links.isEmpty() ? 0 : mapper.insertAll(analysisId, links);
        if (inserted < links.size()) {
            log.warn(
                    "analysis {}: 추출 중 삭제된 개념 {}개를 연결하지 않았다 (요청 id 목록 {})",
                    analysisId,
                    links.size() - inserted,
                    links.stream().map(LinkRow::conceptId).toList());
        }
        return inserted;
    }

    private long create(NewConcept draft) {
        return draftService.createDraft(
                draft.name(),
                draft.category(),
                draft.difficulty(),
                draft.summary(),
                draft.body(),
                draft.summaryBeginner(),
                draft.summaryJunior(),
                draft.summarySenior());
    }
}
