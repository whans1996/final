package com.vibenote.interview;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 면접 답 접수·다시 시도·조회 (I-1b AC1·AC6~AC10). 피드백 생성(LLM)은 {@link InterviewFeedbackGenerator}가 트랜잭션 밖에서
 * 한다. 접수·다시 시도는 회원 행 → 분석 행 순으로 잠근 채 판정해 같은 분석의 면접 다시 만들기(I-1a)와 차례로 처리되고, 같은 회원의 하루 피드백 한도(F-28a
 * AC3~AC5)를 함께 넘지 못한다. 잠금 순서는 분석 요청·재실행과 같다(회원 → 분석).
 */
@Service
public class InterviewAnswerService {

    /** 서버 재시작·큐 거부·예기치 못한 오류 (AC11). */
    static final String INTERRUPTED_MESSAGE = "피드백 생성이 중단되었습니다. 다시 시도해 주세요.";

    /** 걸린 시간 상한 (AC35, 1시간). */
    static final int MAX_ELAPSED_SECONDS = 3600;

    /** 공통 LLM_502 문구 대신 면접 답에 보이는 문구 (AC4). */
    static final String INVALID_RESPONSE_MESSAGE = "AI 응답 형식이 올바르지 않아 피드백을 만들지 못했습니다. 다시 시도해 주세요.";

    private final InterviewMapper mapper;
    private final AnalysisService analysisService;
    private final AnalysisConceptService conceptService;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final InterviewFeedbackProperties properties;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public InterviewAnswerService(
            InterviewMapper mapper,
            AnalysisService analysisService,
            AnalysisConceptService conceptService,
            UserService userService,
            AiUsageService aiUsageService,
            InterviewFeedbackProperties properties,
            ApplicationEventPublisher events,
            Clock clock) {
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.conceptService = conceptService;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.properties = properties;
        this.events = events;
        this.clock = clock;
    }

    /**
     * 질문에 답을 보낸다 (AC1·AC6·AC7). 커밋된 뒤 피드백 생성이 시작된다 ({@link InterviewFeedbackLauncher}).
     *
     * <p>READ COMMITTED: 주인 확인 SELECT가 잠금보다 먼저라 REPEATABLE READ면 스냅샷이 그때 고정되어, 잠금을 기다린 뒤에도 앞선 요청이
     * 넣은 PENDING 답·다시 만들기 상태를 보지 못한다 (동시 요청 테스트에서 둘 다 202).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InterviewAnswerResponse submit(long userId, long questionId, String rawAnswer) {
        return submit(userId, questionId, new InterviewAnswerRequest(rawAnswer, null, null));
    }

    /**
     * 꼬리 질문 답·걸린 시간까지 받는다 (WP-9 AC35). 판단 순서: 400(답·걸린 시간) → 404(질문) → 400(원래 답) → 409 → 503·429.
     * 꼬리 답도 같은 질문의 답이라 PENDING 판정·하루 피드백 한도에 함께 센다.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InterviewAnswerResponse submit(
            long userId, long questionId, InterviewAnswerRequest request) {
        String answer = validate(request.answer());
        Integer elapsed = request.elapsedSeconds();
        if (elapsed != null && (elapsed < 0 || elapsed > MAX_ELAPSED_SECONDS)) {
            throw new BusinessException(
                    ErrorCode.COMMON_400,
                    Map.of("elapsedSeconds", "걸린 시간은 0~" + MAX_ELAPSED_SECONDS + "초여야 해요."));
        }
        AnswerSource source = Objects.requireNonNullElse(request.source(), AnswerSource.TEXT);
        validateDelivery(source, request.delivery());
        AnswerTarget target =
                mapper.findQuestionTarget(questionId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.INTERVIEW_404));
        User user = userService.lockActiveMember(userId);
        lockAndCheck(userId, target);
        if (request.followUpOf() != null && request.followUpNo() != null) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("followUpNo", "꼬리 질문 번호와 원래 답을 함께 보낼 수 없어요."));
        }
        // AU-1 AC45: 저장한 꼬리 질문에 답하면 그 꼬리 질문 글·포인트로 채점한다
        InterviewFollowUp stored =
                request.followUpNo() == null
                        ? null
                        : storedFollowUp(questionId, request.followUpNo());
        StoredFeedback parentFeedback =
                request.followUpOf() == null
                        ? null
                        : followUpParent(userId, questionId, request.followUpOf());
        String followUpQuestion = parentFeedback == null ? null : parentFeedback.followUp();
        if (mapper.countPendingAnswersOfQuestion(questionId) > 0) {
            throw new BusinessException(ErrorCode.INTERVIEW_001);
        }
        aiUsageService.checkAvailable(user, AiLimitKind.INTERVIEW_FEEDBACK);
        InterviewAnswer created = InterviewAnswer.pending(questionId, userId, answer, now());
        created.setSource(source);
        created.setDelivery(request.delivery());
        if (followUpQuestion != null) {
            created.setFollowUpOf(request.followUpOf());
            created.setFollowUpQuestion(followUpQuestion);
            // #460 I-1: 꼬리 답은 꼬리 질문의 포인트로 채점한다 (원래 답 피드백에서 복사, 없으면 빈 목록 = 등급만)
            created.setFollowUpKeyPoints(
                    Objects.requireNonNullElse(
                                    parentFeedback.followUpKeyPoints(), List.<String>of())
                            .toArray(String[]::new));
        }
        if (stored != null) {
            created.setFollowUpNo(request.followUpNo());
            created.setFollowUpQuestion(stored.question());
            created.setFollowUpKeyPoints(stored.keyPoints().toArray(String[]::new));
        }
        created.setElapsedSeconds(elapsed);
        mapper.insertAnswer(created);
        mapper.recordFeedbackUsage(userId, created.getId(), created.getCreatedAt());
        events.publishEvent(new InterviewFeedbackRequestedEvent(created.getId()));
        return response(mapper.findAnswer(created.getId()).orElseThrow(), Map.of());
    }

    /**
     * 꼬리 질문을 낳은 원래 답의 꼬리 질문 글 (AC35). 같은 질문의 내 원래 답(꼬리 답이 아님, 깊이 1)이고 피드백이 DONE이며 {@code followUp}이
     * 있어야 한다. 아니면 400 {@code details.followUpOf} (남의 답·없는 답도 같다).
     */
    /** 질문의 저장한 꼬리 질문 {@code no}번 (1부터). 없으면 400 {@code details.followUpNo}. */
    private InterviewFollowUp storedFollowUp(long questionId, int no) {
        List<InterviewFollowUp> followUps =
                mapper.findQuestion(questionId)
                        .map(InterviewQuestionRow::followUpList)
                        .orElse(List.of());
        if (no < 1 || no > followUps.size()) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("followUpNo", "없는 꼬리 질문이에요."));
        }
        return followUps.get(no - 1);
    }

    private StoredFeedback followUpParent(long userId, long questionId, long parentId) {
        return mapper.findAnswer(parentId)
                .filter(p -> p.getUserId() == userId && p.getQuestionId() == questionId)
                .filter(InterviewAnswer::isOriginal)
                .filter(p -> p.getStatus() == InterviewAnswerStatus.DONE && p.getFeedback() != null)
                .map(InterviewAnswer::getFeedback)
                .filter(f -> f.followUp() != null && !f.followUp().isBlank())
                .orElseThrow(
                        () ->
                                new BusinessException(
                                        ErrorCode.COMMON_400,
                                        Map.of(
                                                "followUpOf",
                                                "꼬리 질문이 있는 이 질문의 내 답에만 이어서 답할 수 있어요.")));
    }

    /** FAILED 답을 같은 답으로 다시 만든다 (AC10). 잠금 뒤 판정이 최신 커밋을 보게 READ COMMITTED ({@link #submit}). */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InterviewAnswerResponse retry(long userId, long answerId) {
        AnswerTarget target =
                mapper.findAnswerTarget(answerId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.INTERVIEW_404));
        User user = userService.lockActiveMember(userId);
        lockAndCheck(userId, target);
        if (mapper.countPendingAnswersOfQuestion(target.questionId()) > 0
                || !mapper.findAnswer(answerId)
                        .map(a -> a.getStatus() == InterviewAnswerStatus.FAILED)
                        .orElse(false)) {
            throw new BusinessException(ErrorCode.INTERVIEW_001);
        }
        aiUsageService.checkAvailable(user, AiLimitKind.INTERVIEW_FEEDBACK);
        LocalDateTime now = now();
        if (mapper.resetAnswerFailed(answerId, now) != 1) {
            throw new BusinessException(ErrorCode.INTERVIEW_001);
        }
        mapper.recordFeedbackUsage(userId, answerId, now);
        events.publishEvent(new InterviewFeedbackRequestedEvent(answerId));
        return response(mapper.findAnswer(answerId).orElseThrow(), Map.of());
    }

    /** 내 답 하나 (AC9). 화면은 PENDING이면 3초마다 다시 부른다. */
    @Transactional(readOnly = true)
    public InterviewAnswerResponse get(long userId, long answerId) {
        AnswerTarget target =
                mapper.findAnswerTarget(answerId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.INTERVIEW_404));
        return response(
                mapper.findAnswer(answerId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.INTERVIEW_404)),
                visibleConcepts(target.analysisId()));
    }

    /**
     * 면접의 질문 id → 그 질문의 답(최신순) (AC9, {@link InterviewService} 조회).
     *
     * @param visible 지금 숨김이 아닌 카드 id → 이름 (면접 조회가 질문의 관련 카드에 쓴 것을 그대로 받는다)
     */
    @Transactional(readOnly = true)
    public Map<Long, List<InterviewAnswerResponse>> answersByQuestion(
            long interviewId, Map<Long, String> visible) {
        return answersByQuestion(interviewId, visible, false);
    }

    /** archived면 보관한 묶음 질문의 답 (#460). */
    public Map<Long, List<InterviewAnswerResponse>> answersByQuestion(
            long interviewId, Map<Long, String> visible, boolean archived) {
        return mapper.findAnswersOfInterview(interviewId, archived).stream()
                .collect(
                        Collectors.groupingBy(
                                InterviewAnswer::getQuestionId,
                                LinkedHashMap::new,
                                Collectors.mapping(
                                        a -> response(a, visible), Collectors.toList())));
    }

    /**
     * 분석 잠금 → 면접이 다시 만드는 중(PENDING)이 아니고(#473부터 FAILED도 받는다) 질문이 지금 묶음에 있는지 (AC7). 잠금은 다시
     * 만들기(I-1a)와 같은 행이라 둘이 차례로 판정된다.
     */
    private void lockAndCheck(long userId, AnswerTarget target) {
        analysisService
                .lockOwnedDetail(userId, target.analysisId())
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERVIEW_404));
        Optional<AnalysisInterview> interview = mapper.findById(target.interviewId());
        if (interview.isEmpty()) {
            throw new BusinessException(ErrorCode.INTERVIEW_404);
        }
        // #460: 보관한 묶음 질문에는 답하지 않는다 (지금 묶음만)
        InterviewQuestionRow question =
                mapper.findQuestion(target.questionId())
                        .filter(q -> q.getArchivedAt() == null)
                        .orElseThrow(() -> new BusinessException(ErrorCode.INTERVIEW_404));
        // #473: FAILED여도 지금 묶음에는 답할 수 있다 (다시 만드는 중 PENDING만 막는다).
        // UX-8a AC18: 흐름 질문은 다시 만들기가 바꾸지 않으므로 PENDING이어도 답할 수 있다
        // FR-1f: 자소서 질문도 다시 만들기가 바꾸지 않으므로 PENDING이어도 답할 수 있다
        if (interview.get().getStatus() == InterviewStatus.PENDING
                && question.getFlowUnitId() == null
                && question.getCoverLetterId() == null) {
            throw new BusinessException(ErrorCode.INTERVIEW_001);
        }
    }

    /** FR-1e AC61: 전달력은 음성 답에만, 값은 범위 안이어야 한다. */
    private static void validateDelivery(AnswerSource source, AnswerDelivery delivery) {
        if (delivery == null) {
            return;
        }
        if (source != AnswerSource.VOICE) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("delivery", "전달력은 음성 답에만 보낼 수 있어요."));
        }
        if (!delivery.valid()) {
            throw new BusinessException(
                    ErrorCode.COMMON_400,
                    Map.of(
                            "delivery",
                            "말 속도는 0~%d, 침묵 수는 0~%d, 군말 수는 0~%d여야 해요."
                                    .formatted(
                                            AnswerDelivery.MAX_SYLLABLES_PER_MINUTE,
                                            AnswerDelivery.MAX_LONG_PAUSES,
                                            AnswerDelivery.MAX_FILLERS)));
        }
    }

    private String validate(String raw) {
        String answer = raw == null ? "" : raw.strip();
        if (answer.length() < properties.answerMinChars()
                || answer.length() > properties.answerMaxChars()) {
            throw new BusinessException(
                    ErrorCode.COMMON_400,
                    Map.of(
                            "answer",
                            "답은 %d자 이상 %d자 이하로 써 주세요."
                                    .formatted(
                                            properties.answerMinChars(),
                                            properties.answerMaxChars())));
        }
        return answer;
    }

    private Map<Long, String> visibleConcepts(long analysisId) {
        return conceptService.findForQuiz(analysisId).stream()
                .collect(
                        Collectors.toMap(
                                LinkedConcept::conceptId, LinkedConcept::name, (a, b) -> a));
    }

    /**
     * @param visible 지금 숨김이 아닌 카드 id → 이름. 개념 이름은 이 안의 카드만 채운다 (AC9)
     */
    static InterviewAnswerResponse response(InterviewAnswer a, Map<Long, String> visible) {
        boolean done = a.getStatus() == InterviewAnswerStatus.DONE && a.getFeedback() != null;
        boolean failed = a.getStatus() == InterviewAnswerStatus.FAILED;
        String errorCode = failed ? a.getErrorCode() : null;
        return new InterviewAnswerResponse(
                a.getId(),
                a.getQuestionId(),
                a.getStatus(),
                a.getAnswer(),
                errorCode,
                failed ? errorMessage(errorCode) : null,
                offset(a.getCreatedAt()),
                done ? offset(a.getFeedbackAt()) : null,
                done ? feedback(a.getGrade(), a.getFeedback(), visible) : null,
                a.getVersion(),
                a.getFollowUpOf(),
                a.getFollowUpQuestion(),
                // 옛 꼬리 답(#460 전, 원래 질문 포인트로 채점)은 null이라 화면이 원래 포인트를 쓴다
                a.isOriginal() || a.getFollowUpKeyPoints() == null
                        ? null
                        : List.of(a.getFollowUpKeyPoints()),
                a.getElapsedSeconds(),
                a.getFollowUpNo(),
                a.getSource(),
                a.getDelivery(),
                done && a.getClaims() != null ? List.of(a.getClaims()) : null,
                done ? a.getRubric() : null);
    }

    private static InterviewAnswerResponse.Feedback feedback(
            FeedbackGrade grade, StoredFeedback f, Map<Long, String> visible) {
        return new InterviewAnswerResponse.Feedback(
                grade,
                nonNull(f.coveredPoints()),
                nonNull(f.missedPoints()),
                nonNull(f.conceptErrors()).stream()
                        .map(
                                e ->
                                        new InterviewAnswerResponse.ConceptError(
                                                e.quote(),
                                                e.correction(),
                                                e.conceptId() != null
                                                                && visible.containsKey(
                                                                        e.conceptId())
                                                        ? new InterviewResponse.ConceptRef(
                                                                e.conceptId(),
                                                                visible.get(e.conceptId()))
                                                        : null))
                        .toList(),
                f.advice(),
                nonNull(f.review()).stream()
                        .map(
                                r ->
                                        new InterviewAnswerResponse.Review(
                                                r.conceptId(),
                                                visible.get(r.conceptId()),
                                                r.action(),
                                                r.planDate()))
                        .toList(),
                f.hint(),
                f.followUp(),
                f.elements() == null
                        ? null
                        : new InterviewAnswerResponse.Elements(
                                f.elements().evidence(),
                                f.elements().alternative(),
                                f.elements().result()),
                f.conclusionFirst(),
                f.elementTips() == null
                        ? null
                        : new InterviewAnswerResponse.ElementTips(
                                f.elementTips().evidence(),
                                f.elementTips().alternative(),
                                f.elementTips().result()),
                f.followUpEvidence());
    }

    static String errorMessage(String errorCode) {
        if (errorCode == null) {
            return null;
        }
        if (errorCode.equals(ErrorCode.LLM_502.name())) {
            return INVALID_RESPONSE_MESSAGE;
        }
        if (errorCode.equals(ErrorCode.ANALYSIS_500.name())) {
            return INTERRUPTED_MESSAGE;
        }
        try {
            return ErrorCode.valueOf(errorCode).message();
        } catch (IllegalArgumentException e) {
            return INTERRUPTED_MESSAGE;
        }
    }

    private static <T> List<T> nonNull(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static OffsetDateTime offset(LocalDateTime time) {
        return time == null ? null : time.atZone(ClockConfig.ZONE).toOffsetDateTime();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
