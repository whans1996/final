package com.vibenote.coverletter;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.interview.CoverLetterInterviewQuestion;
import com.vibenote.interview.InterviewService;
import com.vibenote.llm.LlmBudget;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 자소서 → 면접 질문 (FR-1f AC67). 코드 근거 확인을 끝낸 내 자소서(CHECK·DONE)의 강조 문장에서 질문 3개를 만들어 그 분석의 면접 목록에 붙인다.
 * 접수(202)와 저장은 짧은 트랜잭션이고 LLM 호출은 {@link CoverLetterQuestionGenerator}가 트랜잭션 밖에서 한다.
 *
 * <p>검증 기록 하나에 한 번만 만든다 (실패하면 다시 받는다). 자소서 확인 하루 한도 안에서만 생기므로 따로 한도를 두지 않는다.
 */
@Service
public class CoverLetterQuestionService {

    /** 이보다 오래 PENDING이면 서버가 꺼져 멈춘 것으로 보고 다시 받는다 (조회에서는 FAILED로 보인다). */
    static final Duration STALE_AFTER = Duration.ofMinutes(5);

    static final String NOT_READY_MESSAGE = "코드 근거 확인을 끝낸 자소서에서만 면접 질문을 만들 수 있습니다.";
    static final String NO_SENTENCE_MESSAGE = "면접 질문을 만들 문장이 없습니다. 코드와 관련된 문장이 있는 자소서로 해 주세요.";
    static final String ALREADY_MESSAGE = "이미 이 자소서로 면접 질문을 만들었거나 만드는 중입니다.";

    private final CoverLetterMapper mapper;
    private final InterviewService interviewService;
    private final LlmBudget llmBudget;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public CoverLetterQuestionService(
            CoverLetterMapper mapper,
            InterviewService interviewService,
            LlmBudget llmBudget,
            ApplicationEventPublisher events,
            Clock clock) {
        this.mapper = mapper;
        this.interviewService = interviewService;
        this.llmBudget = llmBudget;
        this.events = events;
        this.clock = clock;
    }

    /**
     * 판단 순서: 404(남의 것·없는 것) → 409(CHECK DONE 아님, 질문 만들 문장 없음) → 503(비상 스위치·서비스 하루 상한) → 409(이미
     * 만들었거나 만드는 중). 마지막 판정은 UPDATE 한 번이라 같은 요청이 겹쳐도 하나만 접수된다.
     */
    @Transactional
    public CoverLetterQuestionsAcceptedResponse request(long userId, long checkId) {
        CoverLetterCheck check =
                mapper.findOwned(checkId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.COVER_LETTER_404));
        if (check.getMode() != CoverLetterMode.CHECK
                || check.getStatus() != CoverLetterStatus.DONE
                || check.getResult() == null) {
            throw new BusinessException(ErrorCode.COVER_LETTER_409, NOT_READY_MESSAGE, null);
        }
        if (CoverLetterQuestionPrompts.pick(check).isEmpty()) {
            throw new BusinessException(ErrorCode.COVER_LETTER_409, NO_SENTENCE_MESSAGE, null);
        }
        if (!llmBudget.available()) {
            throw new BusinessException(ErrorCode.LLM_001);
        }
        LocalDateTime now = now();
        if (mapper.startQuestions(checkId, userId, now, now.minus(STALE_AFTER)) != 1) {
            throw new BusinessException(ErrorCode.COVER_LETTER_409, ALREADY_MESSAGE, null);
        }
        events.publishEvent(new CoverLetterQuestionsRequestedEvent(checkId, now));
        return new CoverLetterQuestionsAcceptedResponse(checkId, CoverLetterQuestionStatus.PENDING);
    }

    /** 그 접수가 아직 PENDING이면 그 검증 (원문 포함). 이미 끝났거나 다시 받았거나 지워졌으면 empty. */
    @Transactional(readOnly = true)
    public Optional<CoverLetterCheck> findRequested(long checkId, LocalDateTime requestedAt) {
        return mapper.findById(checkId)
                .filter(c -> c.getQuestionStatus() == CoverLetterQuestionStatus.PENDING)
                .filter(c -> requestedAt.equals(c.getQuestionRequestedAt()));
    }

    /** 상태를 DONE으로 바꾸고 질문을 면접 목록에 붙인다. 그 접수가 더는 PENDING이 아니면 아무것도 넣지 않는다. */
    @Transactional
    public boolean complete(
            long checkId,
            long analysisId,
            LocalDateTime requestedAt,
            List<CoverLetterInterviewQuestion> questions) {
        if (mapper.finishQuestions(checkId, requestedAt, CoverLetterQuestionStatus.DONE) != 1) {
            return false;
        }
        interviewService.attachCoverLetterQuestions(analysisId, questions);
        return true;
    }

    /** 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 새 트랜잭션으로 쓴다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long checkId, LocalDateTime requestedAt) {
        mapper.finishQuestions(checkId, requestedAt, CoverLetterQuestionStatus.FAILED);
    }

    /** 조회에 보일 상태: 오래 멈춘 PENDING은 FAILED (다시 요청할 수 있다). */
    static CoverLetterQuestionStatus shownStatus(CoverLetterCheck check, LocalDateTime now) {
        if (check.getQuestionStatus() == CoverLetterQuestionStatus.PENDING
                && check.getQuestionRequestedAt() != null
                && check.getQuestionRequestedAt().isBefore(now.minus(STALE_AFTER))) {
            return CoverLetterQuestionStatus.FAILED;
        }
        return check.getQuestionStatus();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    /** 서버 재시작: 만들던 면접 질문을 모두 FAILED로. 바꾼 수를 돌려준다. */
    @Transactional
    public int failInterrupted() {
        return mapper.failInterruptedQuestions();
    }
}
