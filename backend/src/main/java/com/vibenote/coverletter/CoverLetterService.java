package com.vibenote.coverletter;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.coverletter.CoverLetterResponse.ConceptRef;
import com.vibenote.coverletter.CoverLetterResponse.JobMatch;
import com.vibenote.coverletter.CoverLetterResponse.MaterialView;
import com.vibenote.coverletter.CoverLetterResponse.SentenceView;
import com.vibenote.coverletter.CoverLetterResponse.StarView;
import com.vibenote.coverletter.CoverLetterResponse.StrengthView;
import com.vibenote.interview.InterviewEvidence;
import com.vibenote.job.AnalysisJobFocusService;
import com.vibenote.job.dto.JobFocusConceptResponse;
import com.vibenote.job.dto.JobFocusFileResponse;
import com.vibenote.job.dto.JobFocusResponse;
import com.vibenote.reviewplan.ReviewPlanReason;
import com.vibenote.reviewplan.ReviewPlanService;
import com.vibenote.reviewplan.ReviewPlanService.WrongResult;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 자소서 검증 접수·조회·삭제 (WP-9 AC1~AC10·AC18). 검증은 본인만 본다 (R5): 남의 것은 관리자여도 404다. LLM 호출은 {@link
 * CoverLetterGenerator}가 트랜잭션 밖에서 한다.
 */
@Service
public class CoverLetterService {

    public static final int TEXT_MIN = 50;
    public static final int TEXT_MAX = 3000;
    public static final int MAX_SENTENCES = 40;
    static final int LIST_LIMIT = 20;
    static final int NOT_MENTIONED_LIMIT = 5;

    static final String INTERRUPTED_MESSAGE = "자소서 확인이 중단되었어요. 다시 보내 주세요.";
    static final String INVALID_RESPONSE_MESSAGE = "AI 응답 형식이 올바르지 않아 자소서를 확인하지 못했어요. 다시 보내 주세요.";

    private final CoverLetterMapper mapper;
    private final AnalysisService analysisService;
    private final AnalysisConceptService conceptService;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final ReviewPlanService reviewPlanService;
    private final AnalysisJobFocusService jobFocusService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public CoverLetterService(
            CoverLetterMapper mapper,
            AnalysisService analysisService,
            AnalysisConceptService conceptService,
            UserService userService,
            AiUsageService aiUsageService,
            ReviewPlanService reviewPlanService,
            AnalysisJobFocusService jobFocusService,
            ApplicationEventPublisher events,
            Clock clock) {
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.conceptService = conceptService;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.reviewPlanService = reviewPlanService;
        this.jobFocusService = jobFocusService;
        this.events = events;
        this.clock = clock;
    }

    /**
     * 판단 순서: 404(분석) → 400(값) → 409(DONE 아님·처리 중) → 503·429(비상 스위치·하루 한도). 회원 행 → 분석 행 순서로 잠가 같은
     * 회원의 동시 요청이 한도와 "처리 중" 판정을 함께 통과하지 못하게 한다 (탈퇴 처리와 같은 잠금 순서).
     */
    @Transactional
    public CoverLetterAcceptedResponse request(
            long userId, long analysisId, CoverLetterRequest request) {
        User user = userService.lockActiveMember(userId);
        AnalysisDetail analysis =
                analysisService
                        .lockOwnedDetail(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        Validated v = validate(request);
        if (analysis.getStatus() != AnalysisStatus.DONE
                || mapper.countPending(analysisId, userId) > 0) {
            throw new BusinessException(ErrorCode.COVER_LETTER_409);
        }
        aiUsageService.checkAvailable(user, AiLimitKind.COVER_LETTER);
        CoverLetterCheck check =
                CoverLetterCheck.pending(
                        userId,
                        analysisId,
                        v.mode(),
                        v.saveOriginal(),
                        v.text(),
                        v.sentenceCount(),
                        now());
        mapper.insert(check);
        mapper.insertUsage(check);
        events.publishEvent(new CoverLetterRequestedEvent(check.getId()));
        return new CoverLetterAcceptedResponse(check.getId(), CoverLetterStatus.PENDING);
    }

    private record Validated(
            CoverLetterMode mode, String text, boolean saveOriginal, int sentenceCount) {}

    /** AC6·AC30. 이유는 {@code details}의 {@code mode}·{@code text}·{@code consent} 키로 알린다. */
    static Validated validate(CoverLetterRequest request) {
        Map<String, String> details = new LinkedHashMap<>();
        CoverLetterMode mode = null;
        try {
            mode = request.mode() == null ? null : CoverLetterMode.valueOf(request.mode());
        } catch (IllegalArgumentException e) {
            // 아래에서 알린다
        }
        if (mode == null) {
            details.put("mode", "CHECK 또는 MATERIAL이어야 해요");
        }
        if (!Boolean.TRUE.equals(request.consent())) {
            details.put("consent", "자소서를 AI(외부 LLM)로 보내는 데 동의해야 해요");
        }
        String text = null;
        int sentences = 0;
        if (mode == CoverLetterMode.MATERIAL) {
            if (request.text() != null) {
                details.put("text", "쓸 거리 찾기에는 자소서를 보내지 않아요");
            }
        } else if (mode == CoverLetterMode.CHECK) {
            text = request.text() == null ? "" : request.text().strip();
            int length = text.codePointCount(0, text.length());
            if (length < TEXT_MIN) {
                details.put("text", "자소서는 " + TEXT_MIN + "자 이상이어야 해요");
            } else if (length > TEXT_MAX) {
                details.put("text", "자소서는 " + TEXT_MAX + "자 이하여야 해요");
            } else {
                sentences = CoverLetterSentences.split(text).size();
                if (sentences > MAX_SENTENCES) {
                    details.put("text", "문장이 " + MAX_SENTENCES + "개를 넘어요");
                }
            }
        }
        if (!details.isEmpty()) {
            throw new BusinessException(ErrorCode.COMMON_400, details);
        }
        boolean save = mode == CoverLetterMode.CHECK && Boolean.TRUE.equals(request.saveOriginal());
        return new Validated(mode, text, save, sentences);
    }

    /** 그 분석의 내 확인 기록, 최근 요청 순 최대 20개 (AC9). */
    @Transactional(readOnly = true)
    public List<CoverLetterSummaryResponse> list(long userId, long analysisId) {
        analysisService.checkOwned(userId, analysisId);
        return mapper.findByAnalysis(analysisId, userId, LIST_LIMIT).stream()
                .map(CoverLetterService::summary)
                .toList();
    }

    private static CoverLetterSummaryResponse summary(CoverLetterCheck c) {
        Map<CoverLetterLabel, Integer> counts = new EnumMap<>(CoverLetterLabel.class);
        for (CoverLetterLabel label : CoverLetterLabel.values()) {
            counts.put(label, 0);
        }
        if (c.getStatus() == CoverLetterStatus.DONE && c.getResult() != null) {
            c.getResult().sentences().forEach(s -> counts.merge(s.label(), 1, Integer::sum));
        }
        return new CoverLetterSummaryResponse(
                c.getId(),
                c.getMode(),
                c.getStatus(),
                c.getSentenceCount(),
                counts,
                c.isSaveOriginal(),
                offset(c.getRequestedAt()));
    }

    @Transactional(readOnly = true)
    public CoverLetterResponse get(long userId, long checkId) {
        return response(owned(userId, checkId));
    }

    @Transactional
    public void delete(long userId, long checkId) {
        mapper.deleteFailedUsage(checkId, userId);
        if (mapper.deleteOwned(checkId, userId) != 1) {
            throw new BusinessException(ErrorCode.COVER_LETTER_404);
        }
    }

    /** 원문만 지운다. 이미 없어도 204 (AC3). */
    @Transactional
    public void deleteOriginal(long userId, long checkId) {
        if (mapper.deleteOriginal(checkId, userId) != 1) {
            throw new BusinessException(ErrorCode.COVER_LETTER_404);
        }
    }

    /**
     * DONE CHECK 검증의 {@code CONFIRMED}·{@code PARTIAL} 문장 카드와 빠진 강점 카드를 내일(KST)부터 면접 복습(INTERVIEW)에
     * 넣는다 (L5, AC28). 숨긴 카드는 빼고, 이미 TODO가 있는 카드는 건너뛴다. 면접 피드백의 자동 복습처럼 개념 id 순서로 먼저 잠근다 (교착 방지).
     * REPEATABLE READ면 빈 계획 범위의 gap 잠금끼리 교착이 나므로 {@code InterviewFeedbackSaveService.complete}처럼
     * READ COMMITTED로 연다 (Codex 리뷰).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CoverLetterReviewResponse addReview(long userId, long checkId) {
        CoverLetterCheck c = owned(userId, checkId);
        if (c.getMode() != CoverLetterMode.CHECK
                || c.getStatus() != CoverLetterStatus.DONE
                || c.getResult() == null) {
            throw new BusinessException(ErrorCode.COVER_LETTER_409);
        }
        Set<Long> ids = new LinkedHashSet<>();
        for (CoverLetterResult.Sentence s : c.getResult().sentences()) {
            if (backed(s) && s.conceptIds() != null) {
                s.conceptIds().stream().filter(Objects::nonNull).forEach(ids::add);
            }
        }
        for (CoverLetterResult.Strength s : c.getResult().missingStrengths()) {
            if (s.conceptIds() != null) {
                s.conceptIds().stream().filter(Objects::nonNull).forEach(ids::add);
            }
        }
        Map<Long, String> visible = visibleConcepts(c.getAnalysisId());
        List<Long> plannable = ids.stream().filter(visible::containsKey).toList();
        if (plannable.isEmpty()) {
            return new CoverLetterReviewResponse(0, 0);
        }
        reviewPlanService.lockForQuiz(userId, plannable);
        List<WrongResult> results =
                reviewPlanService.addAutoPlans(
                        userId,
                        plannable,
                        LocalDate.now(clock).plusDays(1),
                        ReviewPlanReason.INTERVIEW);
        int added = (int) results.stream().filter(WrongResult::added).count();
        return new CoverLetterReviewResponse(added, results.size() - added);
    }

    /** 코드 근거가 있는 문장 (L5·L6에서 "자소서에 나온" 것으로 센다). */
    private static boolean backed(CoverLetterResult.Sentence s) {
        return s.label() == CoverLetterLabel.CONFIRMED || s.label() == CoverLetterLabel.PARTIAL;
    }

    /** 분석 삭제·회원 탈퇴(분석을 모두 지움) 때 그 분석의 검증을 hard delete한다 (AC18). 삭제 트랜잭션 안에서 함께 처리된다. */
    @EventListener
    public void onAnalysisDeleted(AnalysisDeletedEvent event) {
        mapper.deleteFailedUsagesByAnalysis(event.analysisId());
        mapper.deleteByAnalysis(event.analysisId());
    }

    private CoverLetterCheck owned(long userId, long checkId) {
        return mapper.findOwned(checkId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COVER_LETTER_404));
    }

    private CoverLetterResponse response(CoverLetterCheck c) {
        boolean done = c.getStatus() == CoverLetterStatus.DONE && c.getResult() != null;
        CoverLetterResult result =
                done ? c.getResult() : new CoverLetterResult(null, null, null, null, null, null);
        Map<Long, String> visible = done ? visibleConcepts(c.getAnalysisId()) : Map.of();
        List<String> texts =
                c.getOriginalText() == null
                        ? List.of()
                        : CoverLetterSentences.split(c.getOriginalText());
        List<SentenceView> sentences =
                result.sentences().stream()
                        .map(
                                s ->
                                        new SentenceView(
                                                s.no(),
                                                s.no() <= texts.size()
                                                        ? texts.get(s.no() - 1)
                                                        : null,
                                                s.claim(),
                                                s.label(),
                                                s.evidence(),
                                                concepts(s.conceptIds(), visible),
                                                s.warning()))
                        .toList();
        List<StrengthView> strengths =
                result.missingStrengths().stream()
                        .map(
                                s ->
                                        new StrengthView(
                                                s.title(),
                                                s.detail(),
                                                s.evidence(),
                                                concepts(s.conceptIds(), visible)))
                        .toList();
        List<MaterialView> materials =
                result.materials().stream()
                        .map(
                                m ->
                                        new MaterialView(
                                                m.no(),
                                                m.title(),
                                                m.detail(),
                                                m.evidence(),
                                                concepts(m.conceptIds(), visible)))
                        .toList();
        List<StarView> star =
                result.star().stream()
                        .map(s -> new StarView(s.materialNo(), s.situation(), s.task(), null, null))
                        .toList();
        return new CoverLetterResponse(
                c.getId(),
                c.getAnalysisId(),
                c.getMode(),
                c.getStatus(),
                c.getStatus() == CoverLetterStatus.FAILED ? errorMessage(c.getErrorCode()) : null,
                c.isSaveOriginal() && c.getOriginalText() != null,
                // 저장하지 않은 원문은 처리 중(PENDING)에도 응답에 싣지 않는다 (폴링마다 원문이 오가지 않게, 리뷰 반영)
                c.isSaveOriginal() ? c.getOriginalText() : null,
                c.getOwnedPaths() == null || !done ? List.of() : List.of(c.getOwnedPaths()),
                sentences,
                result.questions(),
                strengths,
                done && c.getMode() == CoverLetterMode.CHECK ? jobMatch(c, result) : null,
                materials,
                result.blanks(),
                star,
                offset(c.getRequestedAt()),
                offset(c.getCompletedAt()),
                CoverLetterQuestionService.shownStatus(c, now()));
    }

    /**
     * 희망 직무의 강조 파일({@link AnalysisJobFocusService#getFocus} 순서)을 자소서에 나온 것과 안 나온 것으로 나눈다 (L6,
     * AC29). 나온 파일은 {@code CONFIRMED}·{@code PARTIAL} 문장의 근거 파일이거나 그 문장 카드가 쓰인 직무 파일이다. 안 나온 파일은 최대
     * 5개, 그 파일의 직무 카드와 함께 준다. 희망 직무가 없으면(탈퇴 포함) {@code null}.
     */
    private JobMatch jobMatch(CoverLetterCheck c, CoverLetterResult result) {
        JobFocusResponse focus =
                jobFocusService.getFocus(
                        new AnalysisViewer(c.getUserId(), null), c.getAnalysisId(), null);
        if (focus.job() == null) {
            return null;
        }
        Set<Long> focusFiles = new HashSet<>();
        Map<String, Long> fileByPath = new HashMap<>();
        for (JobFocusFileResponse f : focus.files()) {
            focusFiles.add(f.fileId());
            fileByPath.put(f.path(), f.fileId());
        }
        Map<Long, Set<Long>> filesByConcept = new HashMap<>();
        Map<Long, List<ConceptRef>> conceptsByFile = new HashMap<>();
        for (JobFocusConceptResponse fc : focus.concepts()) {
            if (fc.fileId() == null) {
                continue;
            }
            filesByConcept.computeIfAbsent(fc.conceptId(), k -> new HashSet<>()).add(fc.fileId());
            List<ConceptRef> refs =
                    conceptsByFile.computeIfAbsent(fc.fileId(), k -> new ArrayList<>());
            if (refs.stream().noneMatch(r -> r.id() == fc.conceptId())) {
                refs.add(new ConceptRef(fc.conceptId(), fc.name()));
            }
        }
        Map<Long, Set<Integer>> sentencesByFile = new HashMap<>();
        for (CoverLetterResult.Sentence s : result.sentences()) {
            if (!backed(s)) {
                continue;
            }
            Set<Long> files = new HashSet<>();
            if (s.evidence() != null) {
                for (InterviewEvidence e : s.evidence()) {
                    Long fileId =
                            focusFiles.contains(e.fileId()) ? e.fileId() : fileByPath.get(e.path());
                    if (fileId != null) {
                        files.add(fileId);
                    }
                }
            }
            if (s.conceptIds() != null) {
                s.conceptIds().stream()
                        .filter(Objects::nonNull)
                        .forEach(id -> files.addAll(filesByConcept.getOrDefault(id, Set.of())));
            }
            files.forEach(
                    f -> sentencesByFile.computeIfAbsent(f, k -> new TreeSet<>()).add(s.no()));
        }
        List<JobMatch.Mentioned> mentioned = new ArrayList<>();
        List<JobMatch.NotMentioned> notMentioned = new ArrayList<>();
        for (JobFocusFileResponse f : focus.files()) {
            Set<Integer> nos = sentencesByFile.get(f.fileId());
            if (nos != null) {
                mentioned.add(new JobMatch.Mentioned(f.path(), List.copyOf(nos)));
            } else if (notMentioned.size() < NOT_MENTIONED_LIMIT) {
                notMentioned.add(
                        new JobMatch.NotMentioned(
                                f.path(), conceptsByFile.getOrDefault(f.fileId(), List.of())));
            }
        }
        return new JobMatch(
                new JobMatch.Job(focus.job().code().name(), focus.job().name()),
                mentioned,
                notMentioned);
    }

    private Map<Long, String> visibleConcepts(long analysisId) {
        return conceptService.findForQuiz(analysisId).stream()
                .collect(
                        Collectors.toMap(
                                LinkedConcept::conceptId, LinkedConcept::name, (a, b) -> a));
    }

    private static List<ConceptRef> concepts(List<Long> ids, Map<Long, String> visible) {
        if (ids == null) {
            return List.of();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .filter(visible::containsKey)
                .map(id -> new ConceptRef(id, visible.get(id)))
                .toList();
    }

    static String errorMessage(String errorCode) {
        if (errorCode == null || errorCode.equals(ErrorCode.ANALYSIS_500.name())) {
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

    /** 서울 기준으로 저장한 시각에 +09:00을 붙인다 (conventions 1절, 면접 응답과 같은 방식. Codex 리뷰) */
    private static OffsetDateTime offset(LocalDateTime time) {
        return time == null ? null : time.atZone(ClockConfig.ZONE).toOffsetDateTime();
    }
}
