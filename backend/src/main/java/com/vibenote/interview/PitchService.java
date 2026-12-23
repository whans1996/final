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
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 소개 자료 요청 접수·조회 (I-2 AC5~AC9). LLM 호출은 {@link PitchGenerator}가 트랜잭션 밖에서 한다. */
@Service
public class PitchService {

    /** 서버 재시작·큐 거부·예기치 못한 오류를 구분해 저장하지 않으므로 공통 문구를 쓴다 (AC10). */
    static final String INTERRUPTED_MESSAGE = "소개 자료 생성이 중단되었습니다. 다시 요청해 주세요.";

    /** 공통 LLM_502 문구("설명을 만들지 못했습니다") 대신 소개 탭에 보이는 문구 (AC4). */
    static final String INVALID_RESPONSE_MESSAGE =
            "AI 응답 형식이 올바르지 않아 소개 자료를 만들지 못했습니다. 다시 요청해 주세요.";

    private final PitchMapper mapper;
    private final InterviewMapper interviewMapper;
    private final AnalysisService analysisService;
    private final AnalysisConceptService conceptService;
    private final PitchProperties properties;
    private final ApplicationEventPublisher events;
    private final LlmBudget llmBudget;
    private final Clock clock;

    public PitchService(
            PitchMapper mapper,
            InterviewMapper interviewMapper,
            AnalysisService analysisService,
            AnalysisConceptService conceptService,
            PitchProperties properties,
            ApplicationEventPublisher events,
            LlmBudget llmBudget,
            Clock clock) {
        this.mapper = mapper;
        this.interviewMapper = interviewMapper;
        this.analysisService = analysisService;
        this.conceptService = conceptService;
        this.properties = properties;
        this.events = events;
        this.llmBudget = llmBudget;
        this.clock = clock;
    }

    /**
     * 처음 만들기(행 없음) / 다시 시도(FAILED, 횟수 안 씀) / 다시 만들기(DONE, 횟수 1 차감)를 접수한다. 분석 행을 잠근 채 판단하고, 커밋된 뒤
     * 생성이 시작된다 ({@link PitchLauncher}).
     */
    @Transactional
    public PitchResponse request(long userId, long analysisId) {
        AnalysisDetail analysis =
                analysisService
                        .lockOwnedDetail(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.PITCH_409);
        }
        LocalDateTime now = now();
        Optional<AnalysisPitch> existing = mapper.findByAnalysis(analysisId);
        long pitchId;
        if (existing.isEmpty()) {
            AnalysisPitch created = AnalysisPitch.pending(analysisId, now);
            mapper.insert(created);
            pitchId = created.getId();
        } else {
            AnalysisPitch pitch = existing.get();
            pitchId = pitch.getId();
            switch (pitch.getStatus()) {
                case FAILED -> {
                    // WP-2b (#383): 비상 스위치·하루 상한이면 다시 시도를 접수하지 않는다 (행·횟수 그대로)
                    if (!llmBudget.available()) {
                        throw new BusinessException(ErrorCode.LLM_001);
                    }
                    // WP-2 AC23: FAILED 다시 시도 상한
                    if (mapper.resetFailed(pitchId, properties.maxRetries(), now) != 1) {
                        throw new BusinessException(
                                ErrorCode.PITCH_002,
                                ErrorCode.PITCH_002
                                        .message()
                                        .replace(
                                                "{limit}", String.valueOf(properties.maxRetries())),
                                null);
                    }
                }
                case DONE -> {
                    if (mapper.startRegeneration(pitchId, properties.maxRegenerations(), now)
                            != 1) {
                        throw new BusinessException(
                                ErrorCode.PITCH_429,
                                ErrorCode.PITCH_429
                                        .message()
                                        .replace(
                                                "{limit}",
                                                String.valueOf(properties.maxRegenerations())),
                                null);
                    }
                }
                default -> throw new BusinessException(ErrorCode.PITCH_409);
            }
        }
        events.publishEvent(new PitchRequestedEvent(pitchId));
        return response(analysisId);
    }

    /** 내 미삭제 분석의 소개 자료 (AC9). 분석이 진행 중이어도 조회는 된다. */
    @Transactional(readOnly = true)
    public PitchResponse get(long userId, long analysisId) {
        analysisService.checkOwned(userId, analysisId);
        return response(analysisId);
    }

    /** 내려받을 포트폴리오 Markdown과 파일 이름 (AC12·AC13). */
    public record Portfolio(String filename, String markdown) {}

    /**
     * 내 미삭제 분석의 포트폴리오 Markdown (AC12·AC13). 소개 자료가 DONE이 아니면 PITCH_001. 면접 질문은 DONE일 때만 넣는다. LLM을
     * 부르지 않는다.
     */
    @Transactional(readOnly = true)
    public Portfolio portfolio(long userId, long analysisId) {
        analysisService.checkOwned(userId, analysisId);
        AnalysisPitch pitch =
                mapper.findByAnalysis(analysisId)
                        .filter(
                                p ->
                                        p.getStatus() == InterviewStatus.DONE
                                                && p.getContent() != null)
                        .orElseThrow(() -> new BusinessException(ErrorCode.PITCH_001));
        AnalysisDetail analysis = analysisService.checkViewableDetail(userId, analysisId);
        List<InterviewQuestionRow> questions =
                interviewMapper
                        .findByAnalysis(analysisId)
                        .filter(i -> i.getStatus() == InterviewStatus.DONE)
                        .map(i -> interviewMapper.findQuestions(i.getId()))
                        .orElse(List.of());
        String name =
                analysis.getProjectRefName() != null
                        ? analysis.getProjectRefName()
                        : analysis.getProjectName();
        String markdown =
                PortfolioMarkdown.render(
                        new PortfolioMarkdown.Input(
                                name,
                                analysis.getOverview(),
                                analysis.getVersionNumber(),
                                analysis.getVersionCommitSha(),
                                analysis.getVersionCommittedAt(),
                                analysis.getSourceType(),
                                analysis.getSourceUrl(),
                                analysis.getLevel(),
                                pitch.getGeneratedAt(),
                                withEditedScript(pitch),
                                questions));
        return new Portfolio(
                PortfolioMarkdown.filename(name, analysis.getVersionNumber()), markdown);
    }

    /** 고친 글이 있으면 30초·2분 소개만 그 글로 바꾼다 (AC33). 기술 선택 이유는 AI 원본 그대로. */
    private static PitchContent withEditedScript(AnalysisPitch pitch) {
        PitchContent content = pitch.getContent();
        if (pitch.getEditedAt() == null) {
            return content;
        }
        return new PitchContent(
                pitch.getEditedShortScript(), pitch.getEditedLongScript(), content.techChoices());
    }

    private PitchResponse response(long analysisId) {
        Optional<AnalysisPitch> found = mapper.findByAnalysis(analysisId);
        if (found.isEmpty()) {
            return new PitchResponse(
                    analysisId,
                    InterviewStatus.NONE,
                    null,
                    null,
                    properties.maxRegenerations(),
                    null,
                    null,
                    null,
                    false);
        }
        AnalysisPitch pitch = found.get();
        boolean done = pitch.getStatus() == InterviewStatus.DONE && pitch.getContent() != null;
        boolean failed = pitch.getStatus() == InterviewStatus.FAILED;
        // 다시 만들기가 실패해 DONE으로 돌아온 자료도 사유를 준다 (성공 저장이 error_code를 지운다)
        String errorCode = failed || done ? pitch.getErrorCode() : null;
        return new PitchResponse(
                analysisId,
                pitch.getStatus(),
                errorCode,
                errorMessage(errorCode),
                Math.max(0, properties.maxRegenerations() - pitch.getRegenerations()),
                done && pitch.getGeneratedAt() != null
                        ? pitch.getGeneratedAt().atZone(ClockConfig.ZONE).toOffsetDateTime()
                        : null,
                done ? content(pitch.getContent(), visibleConcepts(analysisId)) : null,
                edited(pitch),
                done
                        && pitch.getEditedAt() != null
                        && pitch.getGeneratedAt() != null
                        && pitch.getGeneratedAt().isAfter(pitch.getEditedAt()));
    }

    private static PitchResponse.EditedScript edited(AnalysisPitch pitch) {
        if (pitch.getEditedAt() == null) {
            return null;
        }
        return new PitchResponse.EditedScript(
                pitch.getEditedShortScript(),
                pitch.getEditedLongScript(),
                pitch.getEditedAt().atZone(ClockConfig.ZONE).toOffsetDateTime());
    }

    static final int SHORT_SCRIPT_MAX = 600;
    static final int LONG_SCRIPT_MAX = 3000;

    /**
     * 내가 고친 30초·2분 소개를 저장한다 (WP-9 AC32, I7). AI 원본은 그대로 두고 따로 남긴다. 판단 순서: 404(분석) → 400(길이) →
     * 409(소개 자료가 DONE이 아님, PITCH_001).
     */
    @Transactional
    public PitchResponse saveScript(long userId, long analysisId, PitchScriptRequest request) {
        analysisService.checkOwned(userId, analysisId);
        Map<String, String> details = new LinkedHashMap<>();
        String shortScript =
                script(request.shortScript(), SHORT_SCRIPT_MAX, "shortScript", details);
        String longScript = script(request.longScript(), LONG_SCRIPT_MAX, "longScript", details);
        if (!details.isEmpty()) {
            throw new BusinessException(ErrorCode.COMMON_400, details);
        }
        if (mapper.saveScript(analysisId, shortScript, longScript, now()) != 1) {
            throw new BusinessException(ErrorCode.PITCH_001);
        }
        return response(analysisId);
    }

    /** 고친 글을 지워 AI 원본으로 되돌린다 (AC32). 소개 자료가 DONE이 아니면 409 PITCH_001. */
    @Transactional
    public void resetScript(long userId, long analysisId) {
        analysisService.checkOwned(userId, analysisId);
        boolean done =
                mapper.findByAnalysis(analysisId)
                        .map(p -> p.getStatus() == InterviewStatus.DONE)
                        .orElse(false);
        if (!done) {
            throw new BusinessException(ErrorCode.PITCH_001);
        }
        mapper.clearScript(analysisId);
    }

    private static String script(String raw, int max, String field, Map<String, String> details) {
        String value = raw == null ? "" : raw.strip();
        int length = value.codePointCount(0, value.length());
        if (length < 1 || length > max) {
            details.put(field, "1~" + max + "자로 써 주세요.");
        }
        return value;
    }

    private static PitchResponse.Content content(PitchContent content, Map<Long, String> visible) {
        return new PitchResponse.Content(
                content.shortScript(),
                content.longScript(),
                content.techChoices().stream()
                        .map(
                                c ->
                                        new PitchResponse.Choice(
                                                c.name(),
                                                c.role(),
                                                c.alternatives() == null
                                                        ? List.of()
                                                        : c.alternatives(),
                                                c.tradeoff(),
                                                c.evidence() == null ? List.of() : c.evidence(),
                                                c.conceptIds() == null
                                                        ? List.of()
                                                        : c.conceptIds().stream()
                                                                .filter(Objects::nonNull)
                                                                .filter(visible::containsKey)
                                                                .map(
                                                                        id ->
                                                                                new InterviewResponse
                                                                                        .ConceptRef(
                                                                                        id,
                                                                                        visible.get(
                                                                                                id)))
                                                                .toList()))
                        .toList());
    }

    /** 분석에 연결된 카드 중 지금 숨김이 아닌 것 (id → 이름, 면접 질문과 같다). */
    private Map<Long, String> visibleConcepts(long analysisId) {
        return conceptService.findForQuiz(analysisId).stream()
                .collect(
                        Collectors.toMap(
                                LinkedConcept::conceptId, LinkedConcept::name, (a, b) -> a));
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
