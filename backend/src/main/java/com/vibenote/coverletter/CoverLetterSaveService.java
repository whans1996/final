package com.vibenote.coverletter;

import com.vibenote.common.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 자소서 검증 결과 기록 (WP-9 AC2·AC4·AC5). LLM 호출과 분리한 짧은 트랜잭션으로, PENDING일 때만 바꾼다. 원문 저장을 끈 검증은
 * DONE·FAILED를 쓰는 같은 UPDATE에서 원문을 지운다 (결정 13).
 */
@Service
public class CoverLetterSaveService {

    private final CoverLetterMapper mapper;
    private final Clock clock;

    public CoverLetterSaveService(CoverLetterMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    /** 아직 PENDING인 검증 (원문 포함). 이미 끝났거나 없으면 empty. */
    @Transactional(readOnly = true)
    public Optional<CoverLetterCheck> findPending(long checkId) {
        return mapper.findById(checkId).filter(c -> c.getStatus() == CoverLetterStatus.PENDING);
    }

    /**
     * @param ownedPaths 판정에 쓴 담당 폴더. 비었으면 NULL로 둔다
     */
    @Transactional
    public boolean complete(long checkId, CoverLetterResult result, List<String> ownedPaths) {
        return mapper.complete(checkId, result, ownedPaths.isEmpty() ? null : ownedPaths, now())
                == 1;
    }

    /** 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 새 트랜잭션으로 쓴다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long checkId, ErrorCode code) {
        mapper.markFailed(checkId, code.name(), now());
    }

    /** 서버 재시작: PENDING을 모두 FAILED·ANALYSIS_500으로 (AC5). */
    @Transactional
    public int failInterrupted() {
        return failInterrupted(null);
    }

    /** 그 시각보다 오래 멈춘 것만 (WP-2 AC25 감시). {@code null}이면 모두. */
    @Transactional
    public int failInterrupted(LocalDateTime before) {
        return mapper.failAllPending(ErrorCode.ANALYSIS_500.name(), now(), before);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    /** 실행기에서 시작할 때 (UC-1 S2). 감시는 이 시각부터 잰다. */
    @Transactional
    public void markStarted(long id) {
        mapper.markStarted(id, now());
    }
}
