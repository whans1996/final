package com.vibenote.interview;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmBudget;
import com.vibenote.team.TeamOwnershipReader;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 면접 질문 요청 접수·조회 (I-1a AC5~AC9). LLM 호출은 {@link InterviewGenerator}가 트랜잭션 밖에서 한다. */
@Service
public class InterviewService {

    /** 서버 재시작·큐 거부·예기치 못한 오류를 구분해 저장하지 않으므로 공통 문구를 쓴다 (AC10, F-07 AC11과 같음). */
    static final String INTERRUPTED_MESSAGE = "면접 질문 생성이 중단되었습니다. 다시 요청해 주세요.";

    /** 공통 LLM_502 문구("설명을 만들지 못했습니다") 대신 면접 탭에 보이는 문구 (AC4, 결정로그 11-28). */
    static final String INVALID_RESPONSE_MESSAGE =
            "AI 응답 형식이 올바르지 않아 면접 질문을 만들지 못했습니다. 다시 요청해 주세요.";

    private final InterviewMapper mapper;
    private final AnalysisService analysisService;
    private final AnalysisConceptService conceptService;
    private final InterviewProperties properties;
    private final InterviewAnswerService answerService;
    private final ApplicationEventPublisher events;
    private final LlmBudget llmBudget;
    private final TeamOwnershipReader ownershipReader;
    private final Clock clock;

    public InterviewService(
            InterviewMapper mapper,
            AnalysisService analysisService,
            AnalysisConceptService conceptService,
            InterviewProperties properties,
            InterviewAnswerService answerService,
            ApplicationEventPublisher events,
            LlmBudget llmBudget,
            TeamOwnershipReader ownershipReader,
            Clock clock) {
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.conceptService = conceptService;
        this.properties = properties;
        this.answerService = answerService;
        this.events = events;
        this.llmBudget = llmBudget;
        this.ownershipReader = ownershipReader;
        this.clock = clock;
    }

    /**
     * 처음 만들기(행 없음) / 다시 시도(FAILED, 횟수 안 씀) / 다시 만들기(DONE, 횟수 1 차감)를 접수한다. 분석 행을 잠근 채 판단하고, 커밋된 뒤
     * 생성이 시작된다 ({@link InterviewLauncher}).
     */
    @Transactional
    public InterviewResponse request(long userId, long analysisId) {
        AnalysisDetail analysis =
                analysisService
                        .lockOwnedDetail(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.INTERVIEW_409);
        }
        LocalDateTime now = now();
        Optional<AnalysisInterview> existing = mapper.findByAnalysis(analysisId);
        long interviewId;
        if (existing.isEmpty()) {
            AnalysisInterview created = AnalysisInterview.pending(analysisId, now);
            mapper.insert(created);
            interviewId = created.getId();
        } else {
            AnalysisInterview interview = existing.get();
            interviewId = interview.getId();
            // I-1b AC8: 피드백을 만드는 중인 답이 있으면 질문을 바꾸지 않는다 (같은 분석 잠금 안이라 답 접수와 차례로 판정된다)
            if (mapper.countPendingAnswersOfInterview(interviewId) > 0) {
                throw new BusinessException(ErrorCode.INTERVIEW_409);
            }
            switch (interview.getStatus()) {
                case FAILED -> {
                    // WP-2b (#383): 비상 스위치·하루 상한이면 다시 시도를 접수하지 않는다 (행·횟수 그대로)
                    if (!llmBudget.available()) {
                        throw new BusinessException(ErrorCode.LLM_001);
                    }
                    // WP-2 AC23: FAILED 다시 시도 상한
                    if (mapper.resetFailed(interviewId, properties.maxRetries(), now) != 1) {
                        throw new BusinessException(
                                ErrorCode.INTERVIEW_003,
                                ErrorCode.INTERVIEW_003
                                        .message()
                                        .replace(
                                                "{limit}", String.valueOf(properties.maxRetries())),
                                null);
                    }
                }
                case DONE -> {
                    if (mapper.startRegeneration(interviewId, properties.maxRegenerations(), now)
                            != 1) {
                        int limit = properties.maxRegenerations();
                        throw new BusinessException(
                                ErrorCode.INTERVIEW_429,
                                ErrorCode.INTERVIEW_429
                                        .message()
                                        .replace("{limit}", String.valueOf(limit)),
                                null);
                    }
                }
                case NONE -> {
                    // UX-8a AC18: 흐름 질문만 있으면 "질문 없음"이라 처음 만들기와 같다
                    if (mapper.startFirst(interviewId, now) != 1) {
                        throw new BusinessException(ErrorCode.INTERVIEW_409);
                    }
                }
                default -> throw new BusinessException(ErrorCode.INTERVIEW_409);
            }
        }
        events.publishEvent(new InterviewRequestedEvent(interviewId));
        return response(analysisId);
    }

    /** 내 미삭제 분석의 면접 질문 (AC9). 분석이 진행 중이어도 조회는 된다. */
    @Transactional(readOnly = true)
    public InterviewResponse get(long userId, long analysisId) {
        analysisService.checkOwned(userId, analysisId);
        return response(analysisId);
    }

    private InterviewResponse response(long analysisId) {
        Optional<AnalysisInterview> found = mapper.findByAnalysis(analysisId);
        if (found.isEmpty()) {
            return new InterviewResponse(
                    analysisId,
                    InterviewStatus.NONE,
                    null,
                    null,
                    properties.maxRegenerations(),
                    null,
                    null,
                    ownershipReader.isTeamProject(analysisId),
                    0,
                    null,
                    0);
        }
        AnalysisInterview interview = found.get();
        boolean done = interview.getStatus() == InterviewStatus.DONE;
        boolean failed = interview.getStatus() == InterviewStatus.FAILED;
        // #473: 다시 만들기가 실패해 DONE으로 돌아온 면접도 실패 사유를 준다 (DONE이 되면 성공 저장이 error_code를 지운다)
        String errorCode = failed || done ? interview.getErrorCode() : null;
        // #460 I-4: 다시 만들기 중(PENDING)·실패(FAILED)여도 이전 묶음이 남아 있으면 그 질문·답을 그대로 보인다
        List<InterviewQuestionRow> current = mapper.findQuestions(interview.getId());
        // UX-8a AC18: 흐름 질문만 있으면(NONE) 상태는 "질문 없음" 그대로 두고 흐름 질문만 보인다
        boolean shown = done || !current.isEmpty();
        Map<Long, String> visible = shown ? visibleConcepts(interview.getAnalysisId()) : Map.of();
        Map<Long, List<InterviewAnswerResponse>> answers =
                shown ? answerService.answersByQuestion(interview.getId(), visible) : Map.of();
        return new InterviewResponse(
                analysisId,
                interview.getStatus(),
                errorCode,
                errorCode != null ? errorMessage(errorCode) : null,
                Math.max(0, properties.maxRegenerations() - interview.getRegenerations()),
                done && interview.getGeneratedAt() != null
                        ? interview.getGeneratedAt().atZone(ClockConfig.ZONE).toOffsetDateTime()
                        : null,
                done && interview.getOwnedPaths() != null
                        ? List.of(interview.getOwnedPaths())
                        : null,
                ownershipReader.isTeamProject(analysisId),
                answers.size(),
                shown ? questions(current, visible, answers) : null,
                mapper.countArchivedSets(interview.getId()));
    }

    /** 보관한 질문 묶음 (#460 I-4, D20). 최근 묶음 먼저. 내 미삭제 분석만. */
    @Transactional(readOnly = true)
    public List<InterviewResponse.ArchivedSet> archives(long userId, long analysisId) {
        analysisService.checkOwned(userId, analysisId);
        Optional<AnalysisInterview> found = mapper.findByAnalysis(analysisId);
        if (found.isEmpty()) {
            return List.of();
        }
        long interviewId = found.get().getId();
        Map<Long, String> visible = visibleConcepts(analysisId);
        Map<Long, List<InterviewAnswerResponse>> answers =
                answerService.answersByQuestion(interviewId, visible, true);
        Map<Integer, List<InterviewQuestionRow>> byGeneration =
                mapper.findArchivedQuestions(interviewId).stream()
                        .collect(
                                Collectors.groupingBy(
                                        InterviewQuestionRow::getGeneration,
                                        java.util.LinkedHashMap::new,
                                        Collectors.toList()));
        return byGeneration.entrySet().stream()
                .map(
                        e ->
                                new InterviewResponse.ArchivedSet(
                                        e.getKey(),
                                        e.getValue()
                                                .getFirst()
                                                .getArchivedAt()
                                                .atZone(ClockConfig.ZONE)
                                                .toOffsetDateTime(),
                                        questions(e.getValue(), visible, answers)))
                .toList();
    }

    /** 분석에 연결된 카드 중 지금 숨김이 아닌 것 (id → 이름). 질문의 관련 카드와 답 피드백의 카드 이름이 함께 쓴다. */
    private Map<Long, String> visibleConcepts(long analysisId) {
        return conceptService.findForQuiz(analysisId).stream()
                .collect(
                        Collectors.toMap(
                                LinkedConcept::conceptId, LinkedConcept::name, (a, b) -> a));
    }

    private static List<InterviewResponse.Question> questions(
            List<InterviewQuestionRow> rows,
            Map<Long, String> visible,
            Map<Long, List<InterviewAnswerResponse>> answers) {
        return rows.stream()
                .map(
                        q ->
                                new InterviewResponse.Question(
                                        q.getId(),
                                        q.getNo(),
                                        q.getCategory(),
                                        q.getQuestion(),
                                        List.of(q.getKeyPoints()),
                                        List.of(q.getEvidence()),
                                        Arrays.stream(q.getConceptIds())
                                                .filter(Objects::nonNull)
                                                .filter(visible::containsKey)
                                                .map(
                                                        id ->
                                                                new InterviewResponse.ConceptRef(
                                                                        id, visible.get(id)))
                                                .toList(),
                                        answers.getOrDefault(q.getId(), List.of()),
                                        q.shownType(),
                                        q.followUpList(),
                                        q.getFlowUnitId(),
                                        q.getCoverLetterId(),
                                        q.getCoverLetterSentenceNo()))
                .toList();
    }

    /**
     * 흐름 면접 질문을 붙인다 (UX-8a AC17). 면접 행이 없으면 질문 만들기 전(NONE) 행을 만든다. 다시 만들기·보관은 흐름 질문을 옮기지 않는다
     * (AC18). 흐름 단원 저장 트랜잭션 안에서 부른다.
     */
    @Transactional
    public void attachFlowQuestions(long analysisId, List<FlowInterviewQuestion> questions) {
        if (questions.isEmpty()) {
            return;
        }
        // FR-1f 리뷰: 자소서 질문 붙이기와 번호·면접 행이 겹치지 않게 분석 행을 먼저 잠근다
        mapper.lockAnalysis(analysisId);
        long interviewId =
                mapper.findByAnalysis(analysisId)
                        .map(AnalysisInterview::getId)
                        .orElseGet(
                                () -> {
                                    AnalysisInterview created =
                                            AnalysisInterview.none(analysisId, now());
                                    mapper.insert(created);
                                    return created.getId();
                                });
        int no = mapper.nextFlowNo(interviewId);
        List<FlowInterviewQuestion> numbered = new java.util.ArrayList<>();
        for (FlowInterviewQuestion q : questions) {
            numbered.add(q.withNo(no++));
        }
        mapper.insertFlowQuestions(interviewId, numbered);
    }

    /**
     * 자소서 면접 질문을 붙인다 (FR-1f AC67). 흐름 면접 질문처럼 면접 행이 없으면 질문 만들기 전(NONE) 행을 만들고, 다시 만들기·보관은 이 질문을 옮기지
     * 않는다. 자소서 질문 저장 트랜잭션 안에서 부른다.
     */
    @Transactional
    public void attachCoverLetterQuestions(
            long analysisId, List<CoverLetterInterviewQuestion> questions) {
        if (questions.isEmpty()) {
            return;
        }
        long interviewId = interviewIdOrCreate(analysisId);
        int no = mapper.nextFlowNo(interviewId);
        List<CoverLetterInterviewQuestion> numbered = new java.util.ArrayList<>();
        for (CoverLetterInterviewQuestion q : questions) {
            numbered.add(q.withNo(no++));
        }
        mapper.insertCoverLetterQuestions(interviewId, numbered);
    }

    private long interviewIdOrCreate(long analysisId) {
        // 흐름 질문 붙이기·묶음 만들기와 번호·면접 행이 겹치지 않게 분석 행을 먼저 잠근다 (FR-1f 리뷰)
        mapper.lockAnalysis(analysisId);
        return mapper.findByAnalysis(analysisId)
                .map(AnalysisInterview::getId)
                .orElseGet(
                        () -> {
                            AnalysisInterview created = AnalysisInterview.none(analysisId, now());
                            mapper.insert(created);
                            return created.getId();
                        });
    }

    static String errorMessage(String errorCode) {
        if (errorCode == null) {
            return null;
        }
        if (errorCode.equals(ErrorCode.ANALYSIS_500.name())) {
            return INTERRUPTED_MESSAGE;
        }
        if (errorCode.equals(ErrorCode.LLM_502.name())) {
            return INVALID_RESPONSE_MESSAGE;
        }
        try {
            return ErrorCode.valueOf(errorCode).message();
        } catch (IllegalArgumentException e) {
            return INTERRUPTED_MESSAGE;
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
