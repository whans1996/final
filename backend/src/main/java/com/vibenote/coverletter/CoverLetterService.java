package com.vibenote.coverletter;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.coverletter.CoverLetterResponse.ConceptRef;
import com.vibenote.coverletter.CoverLetterResponse.MaterialView;
import com.vibenote.coverletter.CoverLetterResponse.SentenceView;
import com.vibenote.coverletter.CoverLetterResponse.StarView;
import com.vibenote.coverletter.CoverLetterResponse.StrengthView;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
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

    static final String INTERRUPTED_MESSAGE = "자소서 확인이 중단되었어요. 다시 보내 주세요.";
    static final String INVALID_RESPONSE_MESSAGE = "AI 응답 형식이 올바르지 않아 자소서를 확인하지 못했어요. 다시 보내 주세요.";

    private final CoverLetterMapper mapper;
    private final AnalysisService analysisService;
    private final AnalysisConceptService conceptService;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public CoverLetterService(
            CoverLetterMapper mapper,
            AnalysisService analysisService,
            AnalysisConceptService conceptService,
            UserService userService,
            AiUsageService aiUsageService,
            ApplicationEventPublisher events,
            Clock clock) {
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.conceptService = conceptService;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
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
                c.getRequestedAt());
    }

    @Transactional(readOnly = true)
    public CoverLetterResponse get(long userId, long checkId) {
        return response(owned(userId, checkId));
    }

    @Transactional
    public void delete(long userId, long checkId) {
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

    /** 분석 삭제·회원 탈퇴(분석을 모두 지움) 때 그 분석의 검증을 hard delete한다 (AC18). 삭제 트랜잭션 안에서 함께 처리된다. */
    @EventListener
    public void onAnalysisDeleted(AnalysisDeletedEvent event) {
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
                c.getOriginalText(),
                c.getOwnedPaths() == null || !done ? List.of() : List.of(c.getOwnedPaths()),
                sentences,
                result.questions(),
                strengths,
                null,
                materials,
                result.blanks(),
                star,
                c.getRequestedAt(),
                c.getCompletedAt());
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
}
