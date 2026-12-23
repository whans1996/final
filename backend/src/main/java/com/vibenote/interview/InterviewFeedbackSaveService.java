package com.vibenote.interview;

import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ConceptStatus;
import com.vibenote.reviewplan.AutoPlanOutcome;
import com.vibenote.reviewplan.ReviewPlanReason;
import com.vibenote.reviewplan.ReviewPlanService;
import com.vibenote.reviewplan.ReviewPlanService.WrongResult;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 면접 답 피드백 결과 기록 (I-1b AC1·AC4·AC5·AC11). LLM 호출과 분리한 짧은 트랜잭션으로, 답이 PENDING일 때만 바꾼다. */
@Service
public class InterviewFeedbackSaveService {

    private final InterviewMapper mapper;
    private final AnalysisConceptService conceptService;
    private final ReviewPlanService reviewPlanService;
    private final Clock clock;

    public InterviewFeedbackSaveService(
            InterviewMapper mapper,
            AnalysisConceptService conceptService,
            ReviewPlanService reviewPlanService,
            Clock clock) {
        this.mapper = mapper;
        this.conceptService = conceptService;
        this.reviewPlanService = reviewPlanService;
        this.clock = clock;
    }

    /** 아직 PENDING인 답 (생성기 입력). 이미 끝났거나 없으면 empty. */
    @Transactional(readOnly = true)
    public Optional<InterviewAnswer> findPending(long answerId) {
        return mapper.findAnswer(answerId)
                .filter(a -> a.getStatus() == InterviewAnswerStatus.PENDING);
    }

    /**
     * 빠지거나 틀린 개념을 복습에 넣고(사유 INTERVIEW, AC5) 피드백과 DONE을 한 트랜잭션으로 기록한다. 답 행을 먼저 잠가, 그새 지워졌거나(분석 삭제·다시
     * 만들기) 이미 끝났으면 복습도 넣지 않는다.
     *
     * <p>퀴즈 제출(L-1c)과 같은 잠금 규칙: READ COMMITTED로 돌고 복습을 넣기 전에 그 개념들의 계획 행을 개념 id 순서로 먼저 잠근다.
     * REPEATABLE READ면 TODO가 없는 개념의 잠금 읽기가 gap 잠금을 잡아, 같은 개념을 넣는 다른 답·퀴즈 제출과 교착이 났다 (PR 리뷰, {@code
     * InterviewFeedbackSaveServiceTest#AC5_같은_회원_같은_개념의_…}).
     *
     * @param analysisId 답이 속한 분석 (카드 공개 상태를 본다)
     * @return 기록했으면 true
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean complete(long answerId, long analysisId, InterviewFeedbackParser.Parsed parsed) {
        return complete(answerId, analysisId, parsed, null);
    }

    /**
     * @param attempt 시작 때 읽은 실행 번호 (#386). 다시 시도로 번호가 바뀌었으면 저장하지 않는다. null이면 번호를 보지 않는다(접수 직후 실행기
     *     거절). 번호가 다르면 복습 계획도 넣지 않는다
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean complete(
            long answerId,
            long analysisId,
            InterviewFeedbackParser.Parsed parsed,
            Integer attempt) {
        return complete(answerId, analysisId, parsed, attempt, null);
    }

    /**
     * 피드백과 코드 대조 결과를 함께 기록한다 (FR-1e AC53~AC57). 대조에 근거 줄 있는 꼬리 질문이 있으면 피드백 꼬리 질문을 그것으로 바꿔 기존 꼬리 답
     * 흐름({@code follow_up_of})이 그대로 쓰게 한다. 그 꼬리 질문은 포인트가 없어 등급만 매긴다.
     *
     * @param match 대조 결과. 실패했으면 null (피드백만 기록)
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean complete(
            long answerId,
            long analysisId,
            InterviewFeedbackParser.Parsed parsed,
            Integer attempt,
            InterviewMatch match) {
        if (mapper.lockPendingAnswer(answerId).isEmpty()) {
            return false;
        }
        InterviewAnswer answer = mapper.findAnswer(answerId).orElseThrow();
        if (attempt != null && answer.getAttempt() != attempt) {
            return false;
        }
        LocalDateTime now = now();
        List<StoredFeedback.ReviewItem> review =
                addReviews(answer.getUserId(), analysisId, parsed.reviewConceptIds(), now);
        boolean codeFollowUp =
                match != null && match.followUpQuestion() != null && !parsed.saidNothing();
        StoredFeedback feedback =
                new StoredFeedback(
                        parsed.coveredPoints(),
                        parsed.missedPoints(),
                        parsed.conceptErrors(),
                        parsed.advice(),
                        review,
                        parsed.hint(),
                        codeFollowUp ? match.followUpQuestion() : parsed.followUp(),
                        codeFollowUp ? List.of() : parsed.followUpKeyPoints(),
                        parsed.elements(),
                        parsed.conclusionFirst(),
                        parsed.elementTips(),
                        codeFollowUp ? match.followUpEvidence() : null);
        return mapper.completeAnswer(
                        answerId,
                        parsed.grade(),
                        feedback,
                        match == null ? null : match.claims().toArray(AnswerClaim[]::new),
                        match == null ? null : match.rubric(),
                        now,
                        attempt)
                == 1;
    }

    /**
     * L-1c 오답 규칙: 공개·검수 중 카드는 내일부터 빈 날짜에 TODO(이미 있으면 그 날짜), 숨김·연결 없는 카드는 넣지 않는다 (AC5).
     *
     * @return 개념 id 오름차순 결과
     */
    private List<StoredFeedback.ReviewItem> addReviews(
            long userId, long analysisId, Set<Long> conceptIds, LocalDateTime now) {
        if (conceptIds.isEmpty()) {
            return List.of();
        }
        // 숨김이 아닌 연결 카드 (findForQuiz가 HIDDEN을 뺀다)
        Map<Long, String> status =
                conceptService.findForQuiz(analysisId).stream()
                        .collect(
                                Collectors.toMap(
                                        LinkedConcept::conceptId,
                                        LinkedConcept::status,
                                        (a, b) -> a));
        List<Long> plannable = conceptIds.stream().filter(status::containsKey).toList();
        // 개념 id 순서로 먼저 잠근다 (퀴즈 제출과 같은 순서, 교착 방지)
        reviewPlanService.lockForQuiz(userId, plannable);
        Map<Long, WrongResult> added =
                reviewPlanService
                        .addAutoPlans(
                                userId,
                                plannable,
                                now.toLocalDate().plusDays(1),
                                ReviewPlanReason.INTERVIEW)
                        .stream()
                        .collect(Collectors.toMap(WrongResult::conceptId, Function.identity()));
        List<StoredFeedback.ReviewItem> items = new ArrayList<>();
        for (long id : conceptIds) {
            AutoPlanOutcome outcome =
                    AutoPlanOutcome.forWrong(
                            added.get(id), ConceptStatus.PUBLISHED.name().equals(status.get(id)));
            items.add(new StoredFeedback.ReviewItem(id, outcome.action(), outcome.planDate()));
        }
        return items;
    }

    /** PENDING을 FAILED로. 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 새 트랜잭션으로 쓴다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long answerId, ErrorCode code) {
        markFailed(answerId, code, null);
    }

    /**
     * @param attempt 시작 때 읽은 실행 번호 (#386). 다시 시도로 번호가 바뀌었으면 저장하지 않는다. null이면 번호를 보지 않는다(접수 직후 실행기
     *     거절)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long answerId, ErrorCode code, Integer attempt) {
        mapper.markAnswerFailed(answerId, code.name(), now(), attempt);
        mapper.deleteFailedFeedbackUsages(answerId);
    }

    /** PENDING 답을 모두 FAILED·ANALYSIS_500으로 (서버 재시작, AC11). 바꾼 수를 돌려준다. */
    @Transactional
    public int failInterrupted() {
        return failInterrupted(null);
    }

    /** 그 시각보다 오래 멈춘 것만 FAILED·ANALYSIS_500으로 (WP-2 AC25 감시). {@code null}이면 모두. */
    @Transactional
    public int failInterrupted(LocalDateTime before) {
        int failed = mapper.failAllPendingAnswers(ErrorCode.ANALYSIS_500.name(), now(), before);
        mapper.deleteFailedFeedbackUsages(null);
        return failed;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    /** 실행기에서 시작할 때 (UC-1 S2). 감시는 이 시각부터 잰다. */
    @Transactional
    public void markStarted(long id) {
        mapper.markAnswerStarted(id, now());
    }
}
