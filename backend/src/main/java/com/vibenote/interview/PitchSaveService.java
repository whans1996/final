package com.vibenote.interview;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.common.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 소개 자료 생성 결과 기록 (I-2 AC1·AC4·AC6·AC10·AC11). LLM 호출과 분리한 짧은 트랜잭션으로, 상태가 PENDING일 때만 바꾼다. 다시 만들기가
 * 실패하면 이전 내용을 두고 DONE으로 되돌리고, 처음 만들기가 실패하면 내용 없는 FAILED다.
 */
@Service
public class PitchSaveService {

    private final PitchMapper mapper;
    private final Clock clock;

    public PitchSaveService(PitchMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    /** 아직 PENDING인 소개 자료 (생성기 입력). 이미 끝났거나 없으면 empty. */
    @Transactional(readOnly = true)
    public Optional<AnalysisPitch> findPending(long pitchId) {
        return mapper.findById(pitchId).filter(p -> p.getStatus() == InterviewStatus.PENDING);
    }

    /** 내용을 바꾸고 DONE으로 (AC6). 그 사이 복구 등으로 이미 끝났으면 바꾸지 않는다. */
    @Transactional
    public boolean complete(long pitchId, PitchContent content) {
        return complete(pitchId, content, null);
    }

    /**
     * @param attempt 시작 때 읽은 실행 번호 (#386). 다시 시도로 번호가 바뀌었으면 저장하지 않는다. null이면 번호를 보지 않는다(접수 직후 실행기
     *     거절)
     */
    @Transactional
    public boolean complete(long pitchId, PitchContent content, Integer attempt) {
        return mapper.complete(pitchId, content, now(), attempt) == 1;
    }

    /** PENDING을 FAILED로, 이전 내용이 있으면 DONE으로 되돌린다. 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 새 트랜잭션으로 쓴다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long pitchId, ErrorCode code) {
        markFailed(pitchId, code, null);
    }

    /**
     * @param attempt 시작 때 읽은 실행 번호 (#386). 다시 시도로 번호가 바뀌었으면 저장하지 않는다. null이면 번호를 보지 않는다(접수 직후 실행기
     *     거절)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long pitchId, ErrorCode code, Integer attempt) {
        mapper.markFailed(pitchId, code.name(), now(), attempt);
    }

    /** PENDING을 모두 FAILED·ANALYSIS_500으로 (서버 재시작, AC10). 바꾼 수를 돌려준다. */
    @Transactional
    public int failInterrupted() {
        return failInterrupted(null);
    }

    /** 그 시각보다 오래 멈춘 것만 FAILED·ANALYSIS_500으로 (WP-2 AC25 감시). {@code null}이면 모두. */
    @Transactional
    public int failInterrupted(LocalDateTime before) {
        return mapper.failAllPending(ErrorCode.ANALYSIS_500.name(), now(), before);
    }

    /** 분석 삭제·실패 분석 재실행 때 그 분석의 소개 자료를 지운다. 삭제 트랜잭션 안에서 함께 처리된다 (AC11). */
    @EventListener
    public void onAnalysisDeleted(AnalysisDeletedEvent event) {
        mapper.deleteByAnalysis(event.analysisId());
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
