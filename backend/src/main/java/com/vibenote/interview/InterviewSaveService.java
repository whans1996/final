package com.vibenote.interview;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.common.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 면접 질문 생성 결과 기록 (I-1a AC1·AC4·AC6·AC10·AC11). LLM 호출과 분리한 짧은 트랜잭션으로, 상태가 PENDING일 때만 바꾼다. 처음 생성이
 * 실패한 FAILED는 질문 행이 없고, 다시 만들기가 실패한 FAILED는 이전 묶음이 그대로 남는다 (#460).
 */
@Service
public class InterviewSaveService {

    private final InterviewMapper mapper;
    private final Clock clock;

    public InterviewSaveService(InterviewMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    /** 아직 PENDING인 면접 (생성기 입력). 이미 끝났거나 없으면 empty. */
    @Transactional(readOnly = true)
    public Optional<AnalysisInterview> findPending(long interviewId) {
        return mapper.findById(interviewId).filter(i -> i.getStatus() == InterviewStatus.PENDING);
    }

    /**
     * 이전 질문을 보관하고 새 묶음을 지금 묶음으로, DONE으로 (AC6, #460: 이전 묶음·답은 지우지 않는다). 그 사이 복구 등으로 이미 끝났으면 아무것도 바꾸지
     * 않는다.
     *
     * @param ownedPaths 만들 때 쓴 담당 폴더 (T-1b AC5). 비었으면 {@code owned_paths}를 NULL로
     */
    @Transactional
    public boolean complete(
            long interviewId, List<GeneratedQuestion> questions, List<String> ownedPaths) {
        return complete(interviewId, questions, ownedPaths, null);
    }

    /**
     * @param attempt 시작 때 읽은 실행 번호 (#386). 다시 시도로 번호가 바뀌었으면 저장하지 않는다. null이면 번호를 보지 않는다(접수 직후 실행기
     *     거절)
     */
    @Transactional
    public boolean complete(
            long interviewId,
            List<GeneratedQuestion> questions,
            List<String> ownedPaths,
            Integer attempt) {
        if (mapper.complete(interviewId, now(), ownedPaths.isEmpty() ? null : ownedPaths, attempt)
                != 1) {
            return false;
        }
        mapper.archiveQuestions(interviewId, now());
        if (!questions.isEmpty()) {
            mapper.insertQuestions(interviewId, mapper.nextGeneration(interviewId), questions);
        }
        return true;
    }

    /**
     * PENDING을 FAILED로. 이전 묶음(다시 만들기 전 질문·답)은 그대로 둔다 (#460 I-4). 이전 묶음이 있으면 FAILED 대신 DONE으로 되돌리고
     * 실패는 error_code로만 남기며 쓴 다시 만들기 횟수를 돌려준다 (#473). 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 새 트랜잭션으로 쓴다.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long interviewId, ErrorCode code) {
        markFailed(interviewId, code, null);
    }

    /**
     * @param attempt 시작 때 읽은 실행 번호 (#386). 다시 시도로 번호가 바뀌었으면 저장하지 않는다. null이면 번호를 보지 않는다(접수 직후 실행기
     *     거절)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long interviewId, ErrorCode code, Integer attempt) {
        mapper.markFailed(interviewId, code.name(), now(), attempt);
    }

    /** PENDING을 모두 FAILED·ANALYSIS_500으로 (서버 재시작, AC10). 바꾼 수를 돌려준다. */
    @Transactional
    public int failInterrupted() {
        return failInterrupted(null);
    }

    /** 그 시각보다 오래 멈춘 것만 FAILED·ANALYSIS_500으로 (WP-2 AC25 감시). {@code null}이면 모두. */
    @Transactional
    public int failInterrupted(LocalDateTime before) {
        // #460: 다시 만들기 중이던 면접의 이전 묶음은 지우지 않는다
        return mapper.failAllPending(ErrorCode.ANALYSIS_500.name(), now(), before);
    }

    /** 분석 삭제·실패 분석 재실행 때 그 분석의 면접 질문을 지운다. 삭제 트랜잭션 안에서 함께 처리된다 (AC11). */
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
