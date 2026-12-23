package com.vibenote.quiz;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.challenge.ChallengeGoalType;
import com.vibenote.challenge.ChallengeProgressService;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import com.vibenote.learning.LearningDayService;
import com.vibenote.quiz.QuizMapper.AnswerRow;
import com.vibenote.quiz.domain.QuestionType;
import com.vibenote.quiz.domain.Quiz;
import com.vibenote.quiz.domain.QuizAttempt;
import com.vibenote.quiz.domain.QuizQuestion;
import com.vibenote.quiz.dto.HiddenQuestionResponse;
import com.vibenote.quiz.dto.LastAttemptResponse;
import com.vibenote.quiz.dto.QuizAnswerRequest;
import com.vibenote.quiz.dto.QuizAttemptDetailResponse;
import com.vibenote.quiz.dto.QuizAttemptRequest;
import com.vibenote.quiz.dto.QuizAttemptResponse;
import com.vibenote.quiz.dto.QuizAttemptSummaryResponse;
import com.vibenote.quiz.dto.QuizEvidenceResponse;
import com.vibenote.quiz.dto.QuizQuestionResponse;
import com.vibenote.quiz.dto.QuizResponse;
import com.vibenote.quiz.dto.QuizResultItem;
import com.vibenote.quiz.dto.ReviewAddedItem;
import com.vibenote.quiz.dto.ReviewOutcome;
import com.vibenote.reviewplan.AutoPlanOutcome;
import com.vibenote.reviewplan.ReviewAction;
import com.vibenote.reviewplan.ReviewGrade;
import com.vibenote.reviewplan.ReviewPlanService;
import com.vibenote.reviewplan.ReviewPlanService.QuizCompletion;
import com.vibenote.reviewplan.ReviewPlanService.WrongResult;
import com.vibenote.team.TeamAnalysisAccess;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 퀴즈 조회(F-14 AC5)와 풀이 채점·오답 복습 추가(AC6~AC8), 지난 풀이 조회(L-1b AC1~AC4), 문항별 복습 처리·정답이면 복습 완료(L-1c
 * AC3~AC7). LLM을 부르지 않는다.
 */
@Service
public class QuizService {

    /** 풀이 기록은 최근 이만큼만 준다 (L-1b AC1, 페이지 넘기기는 범위 밖). */
    static final int ATTEMPT_HISTORY_LIMIT = 20;

    static final String LAST_VISIBLE_MESSAGE = "보이는 문항이 하나뿐이라 숨길 수 없어요.";

    private final QuizMapper mapper;
    private final AnalysisService analysisService;
    private final ConceptQueryService conceptQueryService;
    private final ReviewPlanService reviewPlanService;
    private final TeamAnalysisAccess teamAnalysisAccess;
    private final ChallengeProgressService challengeProgressService;
    private final LearningDayService learningDayService;
    private final EvidenceLocator evidenceLocator;
    private final Clock clock;

    public QuizService(
            QuizMapper mapper,
            AnalysisService analysisService,
            ConceptQueryService conceptQueryService,
            ReviewPlanService reviewPlanService,
            TeamAnalysisAccess teamAnalysisAccess,
            ChallengeProgressService challengeProgressService,
            LearningDayService learningDayService,
            EvidenceLocator evidenceLocator,
            Clock clock) {
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.conceptQueryService = conceptQueryService;
        this.reviewPlanService = reviewPlanService;
        this.teamAnalysisAccess = teamAnalysisAccess;
        this.challengeProgressService = challengeProgressService;
        this.learningDayService = learningDayService;
        this.evidenceLocator = evidenceLocator;
        this.clock = clock;
    }

    /**
     * 내 미삭제 분석이거나 내가 멤버인 팀에 공유된 미삭제 분석(F-20b AC5)의 퀴즈 (정답·해설·개념 없음). 둘 다 아니면 ANALYSIS_404, 퀴즈가 없으면
     * QUIZ_404. {@code lastAttempt}는 요청자 자신의 최근 풀이다.
     */
    /**
     * 이 분석의 퀴즈를 풀 수 있는지 ({@link #getQuiz}와 같은 규칙: 내 분석이거나 내가 멤버인 팀에 공유된 분석). 서랍 묻기 코치(FR-1c AC33)가
     * 남의 공개 분석의 문항을 프롬프트에 넣지 않게 쓴다.
     */
    @Transactional(readOnly = true)
    public boolean canSolve(long userId, long analysisId) {
        return analysisService.isOwned(userId, analysisId)
                || teamAnalysisAccess.isSharedWith(userId, analysisId);
    }

    @Transactional(readOnly = true)
    public QuizResponse getQuiz(long userId, long analysisId) {
        boolean owner = analysisService.isOwned(userId, analysisId);
        if (!owner && !teamAnalysisAccess.isSharedWith(userId, analysisId)) {
            throw new BusinessException(ErrorCode.ANALYSIS_404);
        }
        Quiz quiz =
                mapper.findByAnalysis(analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.QUIZ_404));
        return quizResponse(userId, analysisId, quiz, owner);
    }

    private QuizResponse quizResponse(long userId, long analysisId, Quiz quiz, boolean owner) {
        List<QuizQuestion> questions = visibleTo(owner, mapper.findQuestions(quiz.getId()));
        // AU-1 AC33: 풀기 전에도 "이 코드 보기"로 근거 줄을 볼 수 있게 채점 결과와 같은 근거 위치를 준다
        List<QuizEvidenceResponse> evidence = locateEvidence(userId, analysisId, questions);
        List<QuizQuestionResponse> items = new ArrayList<>(questions.size());
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion q = questions.get(i);
            items.add(
                    new QuizQuestionResponse(
                            q.id(),
                            i + 1,
                            q.question(),
                            List.of(q.choices()),
                            type(q),
                            q.code(),
                            q.origin() == null ? "PIPELINE" : q.origin(),
                            evidence.get(i),
                            q.flowUnitId(),
                            q.stepOrder()));
        }
        return new QuizResponse(
                quiz.getId(),
                analysisId,
                items,
                mapper.findLastAttempt(quiz.getId(), userId)
                        .map(LastAttemptResponse::from)
                        .orElse(null),
                owner,
                owner ? hiddenQuestions(quiz.getId()) : List.of());
    }

    /** 숨긴 문항과 신고 인정(무효) 여부 (WP-7 AC19, UC-2 AC12). */
    private List<HiddenQuestionResponse> hiddenQuestions(long quizId) {
        List<QuizQuestion> hidden = mapper.findHiddenQuestions(quizId);
        if (hidden.isEmpty()) {
            return List.of();
        }
        Set<Long> invalidated = new HashSet<>(mapper.findInvalidatedQuestionIds(quizId));
        return hidden.stream()
                .map(
                        q ->
                                new HiddenQuestionResponse(
                                        q.id(), q.question(), invalidated.contains(q.id())))
                .toList();
    }

    /**
     * 내 분석 퀴즈 문항을 숨기거나 다시 보인다 (WP-7 AC19). 숨긴 문항은 모든 사람의 퀴즈 조회·채점·오답 노트·학습함 판정에서 빠지고, 지난 풀이 기록에는
     * 남는다. 퀴즈 행을 잠가 보이는 문항이 0개가 되지 않게 한다.
     *
     * @throws BusinessException ANALYSIS_404 주인이 아님, QUIZ_404 퀴즈·문항 없음, QUIZ_409 보이는 마지막 문항,
     *     QUIZ_004 신고 인정으로 무효가 된 문항을 다시 보이게 함 (UC-2 AC12)
     */
    @Transactional(isolation = Isolation.READ_COMMITTED) // 퀴즈 행 잠금 뒤 읽기가 먼저 커밋된 숨김을 보게
    public QuizResponse setQuestionHidden(
            long userId, long analysisId, long questionId, boolean hidden) {
        analysisService.checkOwned(userId, analysisId);
        Quiz quiz =
                mapper.findByAnalysis(analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.QUIZ_404));
        mapper.lockQuiz(quiz.getId());
        if (!mapper.existsQuestion(quiz.getId(), questionId)) {
            throw new BusinessException(ErrorCode.QUIZ_404);
        }
        if (!hidden && mapper.isInvalidated(quiz.getId(), questionId)) {
            throw new BusinessException(ErrorCode.QUIZ_004);
        }
        if (hidden) {
            List<QuizQuestion> visible = mapper.findQuestions(quiz.getId());
            if (visible.size() <= 1 && visible.stream().anyMatch(q -> q.id() == questionId)) {
                throw new BusinessException(
                        ErrorCode.QUIZ_409, Map.of("hidden", LAST_VISIBLE_MESSAGE));
            }
        }
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        if (mapper.updateHidden(quiz.getId(), questionId, hidden ? now : null) == 0 && !hidden) {
            throw new BusinessException(ErrorCode.QUIZ_004);
        }
        return quizResponse(userId, analysisId, quiz, true);
    }

    /**
     * 채점해 풀이·답을 저장하고, 틀린 문항의 공개·검수 중 개념을 내일부터 빈 날짜의 복습 계획에 넣고, 이번 풀이로 학습함이 된 개념의 TODO를 완료한다. 문항마다
     * 복습 처리를 {@code review}로 알린다 (L-1c). 모두 한 트랜잭션이다. 문항마다 정확히 한 번씩 답하지 않으면 아무것도 저장하지 않고 QUIZ_400.
     * 분석 주인이거나 그 분석을 공유받은 팀 멤버(F-20b AC5)만 낼 수 있고, 아니면 QUIZ_404다. 풀이·복습 계획은 요청자의 것이다.
     *
     * <p>READ_COMMITTED: 챌린지 집계가 참여 행 잠금을 기다리는 동안 커밋된 같은 회원의 다른 풀이도 센다 (F-25, #104).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public QuizAttemptResponse submit(long userId, long quizId, QuizAttemptRequest request) {
        Quiz quiz = openQuiz(userId, quizId);
        List<QuizQuestion> all =
                visibleTo(quiz.getOwnerId() == userId, mapper.findQuestions(quiz.getId()));
        Map<Long, Integer> selected = selections(request.answers(), all, request.isPartial());
        // WP-7 AC16: partial이면 답한 문항만 채점한다 (문항 순서는 퀴즈 순서 그대로)
        List<QuizQuestion> questions =
                all.stream().filter(q -> selected.containsKey(q.id())).toList();
        Set<Long> confidentIds =
                request.answers().stream()
                        .filter(QuizAnswerRequest::isConfident)
                        .map(QuizAnswerRequest::questionId)
                        .collect(Collectors.toSet());

        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        List<AnswerRow> answers =
                questions.stream()
                        .map(
                                q ->
                                        new AnswerRow(
                                                q.id(),
                                                selected.get(q.id()),
                                                selected.get(q.id()) == q.answerIndex(),
                                                confidentIds.contains(q.id())))
                        .toList();
        int score = (int) answers.stream().filter(AnswerRow::correct).count();
        QuizAttempt attempt = QuizAttempt.of(quiz.getId(), userId, score, questions.size(), now);
        attempt.setPartial(questions.size() < all.size()); // WP-7 AC16: 지난 풀이·팀 이해도에서 뺀다
        mapper.insertAttempt(attempt);
        mapper.insertAnswers(attempt.getId(), answers);
        challengeProgressService.refresh(userId, ChallengeGoalType.QUIZ_COUNT, now.toLocalDate());

        // TR-1 AC6: 틀린 흐름 문항만 단계 파일의 카드로 잇는다. 맞힌 답은 카드의 학습함·복습을 바꾸지 않는다
        Map<Long, FlowStepConcept> flowConcepts =
                flowConcepts(
                        quiz.getAnalysisId(),
                        questions,
                        answers.stream()
                                .filter(a -> !a.correct())
                                .map(AnswerRow::questionId)
                                .collect(Collectors.toSet()));
        Map<Long, ConceptSummaryResponse> published = publishedConcepts(questions, flowConcepts);
        Set<Long> drafts = new HashSet<>(mapper.findDraftConceptIds(quiz.getId()));
        drafts.addAll(FlowStepConcept.drafts(flowConcepts));
        Set<Long> wrongConcepts = new TreeSet<>();
        Set<Long> correctConcepts = new HashSet<>();
        Set<Long> missedConcepts = new HashSet<>();
        Set<Long> confidentWrong = new TreeSet<>();
        Set<Long> unsureCorrect = new HashSet<>();
        for (int i = 0; i < questions.size(); i++) {
            Long conceptId = FlowStepConcept.conceptOf(questions.get(i), flowConcepts);
            if (conceptId == null) {
                continue;
            }
            if (answers.get(i).correct()) {
                correctConcepts.add(conceptId);
                if (!answers.get(i).confident()) {
                    unsureCorrect.add(conceptId);
                }
            } else {
                missedConcepts.add(conceptId);
                if (answers.get(i).confident()) {
                    confidentWrong.add(conceptId);
                }
                if (published.containsKey(conceptId) || drafts.contains(conceptId)) {
                    wrongConcepts.add(conceptId);
                }
            }
        }
        // 이번에 틀린 문항이 있는 개념은 학습함이 될 수 없다
        correctConcepts.removeAll(missedConcepts);
        // 오답은 복습에 넣고(L-1c AC4~AC6), 학습함이 된 개념은 할 일 계획을 완료한다(AC3). 풀이를 넣은 뒤라 이번 답까지 보고 판정한다
        Set<Long> touched = new TreeSet<>(correctConcepts);
        touched.addAll(wrongConcepts);
        reviewPlanService.lockForQuiz(userId, touched); // 개념 id 순서로 먼저 잠근다 (교착 방지)
        // WP-7 AC5: 확신하고 틀린 개념의 TODO는 "다시"(내일·단계 0)로 당기고, TODO가 없으면 지금처럼 넣는다
        confidentWrong.retainAll(wrongConcepts);
        Map<Long, LocalDate> reset =
                reviewPlanService.resetForConfidentWrong(
                        userId, confidentWrong, now.toLocalDate().plusDays(1));
        Set<Long> toAdd = new TreeSet<>(wrongConcepts);
        toAdd.removeAll(reset.keySet());
        Map<Long, WrongResult> wrongResults =
                reviewPlanService
                        .addWrongAnswers(userId, toAdd, now.toLocalDate().plusDays(1))
                        .stream()
                        .collect(Collectors.toMap(WrongResult::conceptId, Function.identity()));
        // 확신하고 맞히면 알았음(GOOD), 확신 없는 정답이 하나라도 있으면 어려움(HARD)
        Map<Long, ReviewGrade> grades = new HashMap<>();
        correctConcepts.forEach(
                id ->
                        grades.put(
                                id,
                                unsureCorrect.contains(id) ? ReviewGrade.HARD : ReviewGrade.GOOD));
        // #464 AC7: 같은 날 이미 틀린 개념은 학습함이 돼도 TODO를 끝내지 않고 내일 다시 확인한다 (해설 직후 재시도)
        LocalDateTime today = now.toLocalDate().atStartOfDay();
        Set<Long> recheck = new HashSet<>();
        if (!correctConcepts.isEmpty()) {
            recheck.addAll(
                    mapper.findConceptsAnsweredWrong(
                            userId, correctConcepts, today, today.plusDays(1)));
            recheck.addAll(flowConceptsMissed(userId, today));
            recheck.retainAll(correctConcepts);
        }
        Map<Long, QuizCompletion> completed =
                reviewPlanService.completeByQuiz(userId, correctConcepts, now, grades, recheck);
        // WP-7 AC22: learning_days 행은 복습 계획 행 잠금 뒤에 잠근다 (평가·되돌리기와 같은 순서, 교착 방지)
        // #464 AC1: 그날 이미 답한 문항(다시 풀기)은 다시 세지 않는다. 그날 행을 잠근 뒤 세서 동시 제출이 같은 문항을 두 번 세지 않게 한다
        long attemptId = attempt.getId();
        learningDayService.recordFirstQuizAnswers(
                userId,
                now.toLocalDate(),
                () -> mapper.countFirstAnswersOfDay(userId, attemptId, today, today.plusDays(1)));

        List<QuizEvidenceResponse> evidence =
                locateEvidence(userId, quiz.getAnalysisId(), questions);
        List<QuizResultItem> results = new ArrayList<>(questions.size());
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion q = questions.get(i);
            AnswerRow answer = answers.get(i);
            Long conceptId = FlowStepConcept.conceptOf(q, flowConcepts);
            ConceptSummaryResponse concept = conceptId == null ? null : published.get(conceptId);
            results.add(
                    new QuizResultItem(
                            q.id(),
                            i + 1,
                            q.question(),
                            List.of(q.choices()),
                            answer.selectedIndex(),
                            q.answerIndex(),
                            answer.correct(),
                            q.explanation(),
                            concept,
                            review(
                                    conceptId,
                                    answer.correct(),
                                    concept != null,
                                    wrongResults,
                                    reset,
                                    completed),
                            type(q),
                            q.code(),
                            evidence.get(i),
                            q.flowUnitId(),
                            q.stepOrder()));
        }
        List<ReviewAddedItem> reviewAdded =
                wrongResults.values().stream()
                        .filter(r -> r.added() && published.containsKey(r.conceptId()))
                        .sorted(Comparator.comparingLong(WrongResult::conceptId))
                        .map(r -> new ReviewAddedItem(r.conceptId(), r.planDate()))
                        .toList();
        return new QuizAttemptResponse(
                attempt.getId(),
                score,
                questions.size(),
                now.atZone(ClockConfig.ZONE).toOffsetDateTime(),
                results,
                reviewAdded);
    }

    /** 문항 하나의 복습 처리 (L-1c AC3~AC7). 처리가 없으면 null. */
    private static ReviewOutcome review(
            Long conceptId,
            boolean correct,
            boolean published,
            Map<Long, WrongResult> wrongResults,
            Map<Long, LocalDate> reset,
            Map<Long, QuizCompletion> completed) {
        if (correct) {
            QuizCompletion done = conceptId == null ? null : completed.get(conceptId);
            if (done != null && done.recheck()) {
                return new ReviewOutcome(ReviewAction.RECHECK, done.planDate(), null, null);
            }
            return done == null
                    ? null
                    : new ReviewOutcome(
                            ReviewAction.COMPLETED,
                            done.planDate(),
                            done.grade(),
                            done.nextPlanDate());
        }
        if (conceptId != null && reset.containsKey(conceptId)) {
            return new ReviewOutcome(ReviewAction.RESET, reset.get(conceptId), null, null);
        }
        return ReviewOutcome.from(
                AutoPlanOutcome.forWrong(
                        conceptId == null ? null : wrongResults.get(conceptId), published));
    }

    /**
     * 그 퀴즈의 내 풀이 최신순 최대 {@value #ATTEMPT_HISTORY_LIMIT}개 (L-1b AC1). 퀴즈를 열 수 없으면 QUIZ_404 (AC2).
     */
    @Transactional(readOnly = true)
    public List<QuizAttemptSummaryResponse> getAttempts(long userId, long quizId) {
        openQuiz(userId, quizId);
        return mapper.findAttempts(quizId, userId, ATTEMPT_HISTORY_LIMIT).stream()
                .map(QuizAttemptSummaryResponse::from)
                .toList();
    }

    /**
     * 내 지난 풀이 하나의 문항별 결과 (L-1b AC3). 선택지·위치는 저장된 순서이고 개념은 공개 카드만 준다. 퀴즈를 열 수 없으면 QUIZ_404, 풀이가 내 것이
     * 아니거나 이 퀴즈의 것이 아니면 QUIZ_001 (AC4).
     */
    @Transactional(readOnly = true)
    public QuizAttemptDetailResponse getAttempt(long userId, long quizId, long attemptId) {
        Quiz quiz = openQuiz(userId, quizId);
        QuizAttempt attempt =
                mapper.findAttempt(quizId, userId, attemptId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.QUIZ_001));
        Map<Long, AnswerRow> answers =
                mapper.findAnswers(attemptId).stream()
                        .collect(Collectors.toMap(AnswerRow::questionId, Function.identity()));
        // 지난 풀이는 그때 문항 그대로 보인다 (뒤에 숨긴 문항 포함, WP-7 AC19)
        List<QuizQuestion> questions =
                visibleTo(quiz.getOwnerId() == userId, mapper.findAllQuestions(quizId));
        Map<Long, FlowStepConcept> flowConcepts =
                flowConcepts(
                        quiz.getAnalysisId(),
                        questions,
                        answers.values().stream()
                                .filter(a -> !a.correct())
                                .map(AnswerRow::questionId)
                                .collect(Collectors.toSet()));
        Map<Long, ConceptSummaryResponse> published = publishedConcepts(questions, flowConcepts);
        List<QuizQuestion> answered =
                questions.stream().filter(q -> answers.containsKey(q.id())).toList();
        Map<Long, QuizEvidenceResponse> evidence = new HashMap<>();
        List<QuizEvidenceResponse> located = locateEvidence(userId, quiz.getAnalysisId(), answered);
        for (int i = 0; i < answered.size(); i++) {
            evidence.put(answered.get(i).id(), located.get(i));
        }
        List<QuizResultItem> results = new ArrayList<>(questions.size());
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion q = questions.get(i);
            AnswerRow answer = answers.get(q.id());
            if (answer == null) {
                continue;
            }
            Long conceptId = FlowStepConcept.conceptOf(q, flowConcepts);
            results.add(
                    new QuizResultItem(
                            q.id(),
                            i + 1,
                            q.question(),
                            List.of(q.choices()),
                            answer.selectedIndex(),
                            q.answerIndex(),
                            answer.correct(),
                            q.explanation(),
                            conceptId == null ? null : published.get(conceptId),
                            null,
                            type(q),
                            q.code(),
                            evidence.get(q.id()),
                            q.flowUnitId(),
                            q.stepOrder()));
        }
        return new QuizAttemptDetailResponse(
                attempt.getId(),
                attempt.getScore(),
                attempt.getTotal(),
                attempt.getCreatedAt().atZone(ClockConfig.ZONE).toOffsetDateTime(),
                results);
    }

    /** 미삭제 분석의 퀴즈이고 내가 분석 주인이거나 공유받은 팀 멤버(F-20b AC5)면 그 퀴즈, 아니면 QUIZ_404. */
    private Quiz openQuiz(long userId, long quizId) {
        return mapper.findActive(quizId)
                .filter(
                        q ->
                                q.getOwnerId() == userId
                                        || teamAnalysisAccess.isSharedWith(
                                                userId, q.getAnalysisId()))
                .orElseThrow(() -> new BusinessException(ErrorCode.QUIZ_404));
    }

    /**
     * 비주인에게는 흐름 문항(FLOW)과 전체 실행이 덧붙인 문항(EXPANDED)을 뺀다. 둘은 선별 밖 파일의 코드·경로를 담을 수 있다 (UX-8a AC11, AX-1
     * AC21).
     */
    private static List<QuizQuestion> visibleTo(boolean owner, List<QuizQuestion> questions) {
        return owner
                ? questions
                : questions.stream()
                        .filter(q -> !"FLOW".equals(q.origin()) && !"EXPANDED".equals(q.origin()))
                        .toList();
    }

    /** 문항 순서대로 근거의 내 코드 위치 (NU-3 AC1). 원문은 (분석, 경로)마다 한 번에 읽는다. */
    private List<QuizEvidenceResponse> locateEvidence(
            long userId, long analysisId, List<QuizQuestion> questions) {
        return evidenceLocator.locate(
                userId,
                questions.stream()
                        .map(q -> new EvidenceLocator.Target(analysisId, q.evidence()))
                        .toList());
    }

    /** TR-1 AC6: 틀린 흐름 문항 id → 그 단계 파일에 연결된 카드 하나. 연결된 카드가 없으면 빠진다. */
    private Map<Long, FlowStepConcept> flowConcepts(
            long analysisId, List<QuizQuestion> questions, Set<Long> wrongIds) {
        List<Long> ids =
                questions.stream()
                        .filter(q -> q.flowUnitId() != null && q.conceptId() == null)
                        .map(QuizQuestion::id)
                        .filter(wrongIds::contains)
                        .toList();
        return ids.isEmpty()
                ? Map.of()
                : FlowStepConcept.pick(mapper.findFlowStepConcepts(analysisId, ids));
    }

    /** 그날 틀린 흐름 문항의 단계 카드. 흐름 문항에는 개념이 저장돼 있지 않아 따로 찾는다 (#464 AC7을 흐름 문항에도). */
    private Set<Long> flowConceptsMissed(long userId, LocalDateTime day) {
        Map<Long, List<Long>> byAnalysis =
                mapper.findFlowQuestionsAnsweredWrong(userId, day, day.plusDays(1)).stream()
                        .collect(
                                Collectors.groupingBy(
                                        QuizMapper.WrongFlowQuestion::analysisId,
                                        Collectors.mapping(
                                                QuizMapper.WrongFlowQuestion::questionId,
                                                Collectors.toList())));
        Set<Long> concepts = new HashSet<>();
        byAnalysis.forEach(
                (analysisId, ids) ->
                        FlowStepConcept.pick(mapper.findFlowStepConcepts(analysisId, ids))
                                .values()
                                .forEach(c -> concepts.add(c.conceptId())));
        return concepts;
    }

    /** 문항들의 공개 개념 카드 (개념 id → 요약). */
    private Map<Long, ConceptSummaryResponse> publishedConcepts(
            List<QuizQuestion> questions, Map<Long, FlowStepConcept> flowConcepts) {
        return conceptQueryService
                .findPublishedSummaries(
                        questions.stream()
                                .map(q -> FlowStepConcept.conceptOf(q, flowConcepts))
                                .filter(Objects::nonNull)
                                .distinct()
                                .toList())
                .stream()
                .collect(Collectors.toMap(ConceptSummaryResponse::id, Function.identity()));
    }

    /**
     * 문항 id → 고른 선택지. 같은 문항 두 번, 그 퀴즈에 없는(숨긴) 문항, 선지 수 밖의 위치는 QUIZ_400이고, {@code partial}이 아니면 모든
     * 문항에 답해야 한다 (WP-7 AC16·AC18·AC19).
     */
    private static Map<Long, Integer> selections(
            List<QuizAnswerRequest> answers, List<QuizQuestion> questions, boolean partial) {
        Map<Long, Integer> selected = new HashMap<>();
        for (QuizAnswerRequest a : answers) {
            if (selected.put(a.questionId(), a.selectedIndex()) != null) {
                throw new BusinessException(ErrorCode.QUIZ_400);
            }
        }
        Map<Long, Integer> sizes =
                questions.stream()
                        .collect(Collectors.toMap(QuizQuestion::id, q -> q.choices().length));
        if (!sizes.keySet().containsAll(selected.keySet())
                || (!partial && selected.size() != questions.size())
                // WP-7 AC18: 고른 위치는 그 문항 선지 수 안이어야 한다 (OX는 0·1)
                || selected.entrySet().stream()
                        .anyMatch(e -> e.getValue() >= sizes.get(e.getKey()))) {
            throw new BusinessException(ErrorCode.QUIZ_400);
        }
        return selected;
    }

    /** 옛 행(type NULL은 없지만 방어)은 MCQ. */
    private static QuestionType type(QuizQuestion q) {
        return q.type() == null ? QuestionType.MCQ : q.type();
    }
}
