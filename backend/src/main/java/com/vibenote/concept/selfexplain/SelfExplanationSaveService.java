package com.vibenote.concept.selfexplain;

import com.vibenote.common.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 설명 피드백 결과 기록 (WP-7 AC32·AC33). LLM 호출과 분리한 짧은 트랜잭션으로, PENDING일 때만 바꾼다. */
@Service
public class SelfExplanationSaveService {

    private final SelfExplanationMapper mapper;
    private final Clock clock;

    public SelfExplanationSaveService(SelfExplanationMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    /** 아직 PENDING인 설명 (글 포함). 이미 끝났거나 지웠거나 없으면 empty. */
    @Transactional(readOnly = true)
    public Optional<SelfExplanation> findPending(long id) {
        return mapper.findById(id)
                .filter(e -> e.getStatus() == SelfExplanationStatus.PENDING)
                .filter(e -> e.getDeletedAt() == null && e.getText() != null);
    }

    @Transactional
    public boolean complete(long id, SelfExplanationResult result) {
        return mapper.complete(id, result, now()) == 1;
    }

    /** 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 새 트랜잭션으로 쓴다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long id, ErrorCode code) {
        mapper.markFailed(id, code.name(), now());
    }

    /** 서버 재시작: PENDING을 모두 FAILED·ANALYSIS_500으로 (AC33, F-28b와 같은 복구). */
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
