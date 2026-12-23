package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.flow.unit.dto.FlowSelfExplanationAcceptedResponse;
import com.vibenote.analysis.flow.unit.dto.FlowSelfExplanationListResponse;
import com.vibenote.analysis.flow.unit.dto.FlowSelfExplanationResponse;
import com.vibenote.analysis.flow.unit.dto.FlowUnitDetailResponse;
import com.vibenote.analysis.flow.unit.dto.FlowUnitListResponse;
import com.vibenote.analysis.flow.unit.dto.FlowUnitProgress;
import com.vibenote.analysis.full.FullRunPhase;
import com.vibenote.analysis.full.FullRunService;
import com.vibenote.analysis.sample.SampleFlowFiles;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 흐름 단원 목록·상세·만들기·따라 읽음·흐름 내 말로 설명 (UX-8a AC9~AC16). 볼 수 있는 사람은 누구나 목록·상세의 읽기 단계를 보고, 문항·질문·설명은 주인만
 * 본다. 비주인은 단계 파일이 모두 선별 파일인 흐름만 본다 (AX-1 AC21과 같은 규칙).
 */
@Service
public class FlowUnitService {

    static final int MIN_CHARS = 30;
    static final int MAX_CHARS = 1000;
    static final int LIST_LIMIT = 5;

    private final FlowUnitMapper mapper;
    private final FlowSelfExplanationMapper explanations;
    private final AnalysisService analysisService;
    private final FullRunService fullRunService;
    private final SampleFlowFiles sampleFlowFiles;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final FlowUnitProperties properties;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    FlowUnitService(
            FlowUnitMapper mapper,
            FlowSelfExplanationMapper explanations,
            AnalysisService analysisService,
            FullRunService fullRunService,
            SampleFlowFiles sampleFlowFiles,
            UserService userService,
            AiUsageService aiUsageService,
            FlowUnitProperties properties,
            ApplicationEventPublisher events,
            Clock clock) {
        this.mapper = mapper;
        this.explanations = explanations;
        this.analysisService = analysisService;
        this.fullRunService = fullRunService;
        this.sampleFlowFiles = sampleFlowFiles;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.properties = properties;
        this.events = events;
        this.clock = clock;
    }

    // ── 목록 (AC9·AC13·AC21) ──

    @Transactional(readOnly = true)
    public FlowUnitListResponse list(AnalysisViewer viewer, long analysisId) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        String ui = properties.ui() ? "FLOW_UNITS" : "CLASSIC";
        if (!analysis.isFullAnalysis()) {
            return new FlowUnitListResponse(
                    ui, "OFF", new FlowUnitListResponse.Summary(0, 0), List.of());
        }
        // FR-1d: 만들다 실패한 선택 단원은 목록에서 뺀다 (상세는 주인에게 FAILED로 보인다)
        List<FlowUnitRow> units =
                visible(viewer, analysis, mapper.findUnits(analysisId)).stream()
                        .filter(u -> !FlowUnitRow.FAILED.equals(status(u)))
                        .toList();
        Map<Long, FlowUnitProgress> progress = progress(viewer, analysisId, units);
        List<FlowUnitListResponse.Unit> items = new ArrayList<>();
        int total = 0;
        int explained = 0;
        for (FlowUnitRow u : units) {
            FlowUnitProgress p = progress.getOrDefault(u.id(), FlowUnitProgress.NONE);
            // FR-1d AC48: 다 만든 단원이면 출처와 상관없이 n/5에 센다
            if (u.done()) {
                total++;
                if (p.explained()) {
                    explained++;
                }
            }
            items.add(item(u, p));
        }
        boolean hasRouteUnits = units.stream().anyMatch(u -> FlowUnitRow.ROUTE.equals(u.source()));
        boolean hasCustomUnits =
                units.stream().anyMatch(u -> FlowUnitRow.CUSTOM.equals(u.source()));
        return new FlowUnitListResponse(
                ui,
                status(analysis, hasRouteUnits, hasCustomUnits),
                new FlowUnitListResponse.Summary(total, explained),
                items);
    }

    /** 다 만든 흐름 단원 하나가 지나는 파일과 보는 회원의 설명 통과 여부 (FR-1f AC70 공고 스킬 대조). */
    public record DoneUnitFiles(long id, String title, boolean explained, Set<Long> fileIds) {}

    /**
     * 볼 수 있는 다 만든 흐름 단원(번호순)마다 단계가 지나는 파일과 보는 회원의 설명 통과 여부를 한 번에 준다 (FR-1f AC70). 단원마다 상세를 읽지 않는다.
     */
    @Transactional(readOnly = true)
    public List<DoneUnitFiles> doneUnitFiles(AnalysisViewer viewer, long analysisId) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        if (!analysis.isFullAnalysis()) {
            return List.of();
        }
        List<FlowUnitRow> units =
                visible(viewer, analysis, mapper.findUnits(analysisId)).stream()
                        .filter(FlowUnitRow::done)
                        .toList();
        Map<Long, FlowUnitProgress> progress = progress(viewer, analysisId, units);
        List<DoneUnitFiles> out = new ArrayList<>();
        for (FlowUnitRow u : units) {
            Set<Long> fileIds = new HashSet<>();
            for (FlowUnitStep step : u.stepList()) {
                if (step.fileId() != null) {
                    fileIds.add(step.fileId());
                }
            }
            out.add(
                    new DoneUnitFiles(
                            u.id(),
                            u.title(),
                            progress.getOrDefault(u.id(), FlowUnitProgress.NONE).explained(),
                            Set.copyOf(fileIds)));
        }
        return out;
    }

    private FlowUnitListResponse.Unit item(FlowUnitRow u, FlowUnitProgress p) {
        return new FlowUnitListResponse.Unit(
                u.id(),
                u.no(),
                u.title(),
                u.oneLine(),
                u.method(),
                u.path(),
                u.stepList().size(),
                u.grounded(),
                p,
                p.nextStage(),
                u.source(),
                status(u));
    }

    /**
     * 선택 단원의 생성 상태 (FR-1d AC46). {@link FlowUnitCustomService#STALE}보다 오래 PENDING이면 실행기가 멈췄거나 서버가
     * 재시작된 것이라 FAILED로 보인다 (DB는 다음 만들기 요청 때 FAILED로 바뀐다).
     */
    String status(FlowUnitRow u) {
        if (FlowUnitRow.PENDING.equals(u.status())
                && u.createdAt() != null
                && u.createdAt().isBefore(now().minus(FlowUnitCustomService.STALE))) {
            return FlowUnitRow.FAILED;
        }
        return u.status() == null ? FlowUnitRow.DONE : u.status();
    }

    /** 학습 길 다음 할 일 (UX-8a AC20): 화면 스위치가 켜져 있고 주인이면 번호순으로 처음 안 끝난 흐름. 흐름이 없거나 모두 끝났으면 empty. */
    @Transactional(readOnly = true)
    public Optional<FlowUnitListResponse.Unit> firstOpenUnit(
            AnalysisViewer viewer, AnalysisDetail analysis) {
        if (!properties.ui()
                || !analysis.isFullAnalysis()
                || !viewer.isOwnerOf(analysis.getUserId())) {
            return Optional.empty();
        }
        List<FlowUnitRow> units = mapper.findUnits(analysis.getId());
        Map<Long, FlowUnitProgress> progress = progress(viewer, analysis.getId(), units);
        for (FlowUnitRow u : units) {
            FlowUnitProgress p = progress.getOrDefault(u.id(), FlowUnitProgress.NONE);
            if (u.done() && !p.nextStage().equals("DONE")) {
                return Optional.of(item(u, p));
            }
        }
        return Optional.empty();
    }

    /**
     * FLOWS 단계 상태를 목록 상태로 바꾼다 (AC9). 실행이 없으면 분석이 끝났으면 OFF(전체 실행을 쓰지 않음), 아니면 PENDING. 실행은 끝났는데
     * FLOWS가 돌지 않았으면(UX-8 전 실행·중간 실패) 흐름이 있으면 PARTIAL, 없으면 NONE이다. 선택 단원(FR-1d)은 FLOWS와 따로라
     * hasUnits는 ROUTE 단원만 본다. 자동 흐름이 없어도 선택 단원이 있으면 그 목록을 보여 주게 DONE이다 (AC48, PR #592 Codex).
     */
    private String status(Analysis analysis, boolean hasUnits, boolean hasCustom) {
        Optional<FullRunService.Snapshot> run = fullRunService.snapshot(analysis.getId());
        if (run.isEmpty()) {
            return analysis.getStatus() == AnalysisStatus.DONE ? "OFF" : "PENDING";
        }
        return switch (run.get().phase(FullRunPhase.FLOWS)) {
            case "DONE" -> "DONE";
            case "PARTIAL" -> "PARTIAL";
            case "RUNNING" -> "RUNNING";
            case "SKIPPED" -> hasUnits ? "PARTIAL" : hasCustom ? "DONE" : "NONE";
            default ->
                    run.get().inProgress()
                            ? "PENDING"
                            : hasUnits ? "PARTIAL" : hasCustom ? "DONE" : "NONE";
        };
    }

    // ── 만들기 (AC10) ──

    /**
     * @throws BusinessException ANALYSIS_404 남의·없는 분석, ANALYSIS_033 DONE 아님, ANALYSIS_036 ROUTE 전,
     *     ANALYSIS_035 이미 DONE, ANALYSIS_034 실행 중, LLM_001 서비스 전체 한도
     */
    public void start(long userId, long analysisId) {
        Analysis analysis =
                analysisService
                        .findOwned(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_033);
        }
        FullRunService.Snapshot run =
                fullRunService
                        .snapshot(analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_036));
        String route = run.phase(FullRunPhase.ROUTE);
        if (!route.equals("DONE") && !route.equals("PARTIAL")) {
            throw new BusinessException(
                    run.inProgress() ? ErrorCode.ANALYSIS_034 : ErrorCode.ANALYSIS_036);
        }
        if (run.phase(FullRunPhase.FLOWS).equals("DONE")) {
            throw new BusinessException(ErrorCode.ANALYSIS_035);
        }
        if (run.inProgress()) {
            throw new BusinessException(ErrorCode.ANALYSIS_034);
        }
        fullRunService.restartFlows(analysisId);
    }

    // ── 상세 (AC11·AC13) ──

    @Transactional(readOnly = true)
    public FlowUnitDetailResponse detail(AnalysisViewer viewer, long analysisId, long unitId) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        FlowUnitRow unit = visibleUnit(viewer, analysis, unitId);
        boolean owner = viewer.isOwnerOf(analysis.getUserId());
        FlowUnitProgress progress =
                progress(viewer, analysisId, List.of(unit))
                        .getOrDefault(unit.id(), FlowUnitProgress.NONE);
        FlowUnitDetailResponse.Checks checks;
        FlowUnitDetailResponse.Interview interview;
        FlowUnitDetailResponse.SelfExplanation self;
        if (owner) {
            List<FlowCheckRow> rows = mapper.findChecks(analysisId, unitId, viewer.userId());
            checks =
                    new FlowUnitDetailResponse.Checks(
                            true,
                            rows.isEmpty() ? null : rows.get(0).quizId(),
                            rows.stream().map(FlowUnitService::question).toList());
            interview =
                    new FlowUnitDetailResponse.Interview(
                            true,
                            mapper.findInterview(analysisId, unitId, viewer.userId()).stream()
                                    .map(
                                            q ->
                                                    new FlowUnitDetailResponse.InterviewQuestion(
                                                            q.id(),
                                                            q.question(),
                                                            FlowUnitJson.ints(q.stepOrders()),
                                                            q.lastGrade()))
                                    .toList());
            FlowUnitDetailResponse.Last last =
                    explanations.findByUnit(unitId, viewer.userId(), 1).stream()
                            .findFirst()
                            .map(
                                    e ->
                                            new FlowUnitDetailResponse.Last(
                                                    e.getId(),
                                                    e.getStatus().name(),
                                                    FlowSelfExplanationResponse.from(e).passed()))
                            .orElse(null);
            self = new FlowUnitDetailResponse.SelfExplanation(true, last);
        } else {
            checks = new FlowUnitDetailResponse.Checks(false, null, List.of());
            interview = new FlowUnitDetailResponse.Interview(false, List.of());
            self = new FlowUnitDetailResponse.SelfExplanation(false, null);
        }
        return new FlowUnitDetailResponse(
                unit.id(),
                unit.no(),
                unit.title(),
                unit.oneLine(),
                unit.method(),
                unit.path(),
                unit.grounded(),
                unit.stepList(),
                checks,
                interview,
                self,
                progress,
                progress.nextStage(),
                unit.source(),
                status(unit));
    }

    private static FlowUnitDetailResponse.Question question(FlowCheckRow r) {
        return new FlowUnitDetailResponse.Question(
                r.id(),
                r.type(),
                r.question(),
                r.code(),
                r.choices() == null ? List.of() : List.of(r.choices()),
                r.stepOrder(),
                r.lastCorrect() == null ? null : r.lastCorrect() ? "CORRECT" : "WRONG");
    }

    // ── 따라 읽음 (AC12) ──

    @Transactional
    public boolean markRead(AnalysisViewer viewer, long analysisId, long unitId, boolean read) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        // FR-1d: 만드는 중·실패한 선택 단원은 읽을 단계가 없다 (requestExplanation과 같이 다 만든 단원만)
        if (!visibleUnit(viewer, analysis, unitId).done()) {
            throw new BusinessException(ErrorCode.ANALYSIS_037);
        }
        if (read) {
            mapper.markRead(viewer.userId(), unitId, now());
        } else {
            mapper.unmarkRead(viewer.userId(), unitId);
        }
        return read;
    }

    // ── 흐름 내 말로 설명 (AC15·AC16) ──

    /**
     * @throws BusinessException COMMON_400 글 길이, ANALYSIS_404 남의·없는 분석, ANALYSIS_033 DONE 아님,
     *     ANALYSIS_037 없는 흐름, LLM_001 서비스 전체 한도, 하루 한도(카드·파일·흐름 합산)
     */
    @Transactional
    public FlowSelfExplanationAcceptedResponse requestExplanation(
            long userId, long analysisId, long unitId, String raw) {
        String text = validText(raw);
        // 회원 잠금을 첫 조회로 둔다 (카드·파일 단위와 같은 이유: 한도 셈이 앞 요청의 행을 보게)
        User user = userService.lockActiveMember(userId);
        explainable(userId, analysisId, unitId);
        aiUsageService.checkAvailable(user, AiLimitKind.SELF_EXPLANATION);
        FlowSelfExplanation e =
                FlowSelfExplanation.pending(
                        userId, analysisId, unitId, user.getLevel(), text, now());
        explanations.insert(e);
        events.publishEvent(new FlowSelfExplanationRequestedEvent(e.getId()));
        return new FlowSelfExplanationAcceptedResponse(e.getId(), e.getStatus().name());
    }

    /**
     * 내 말로 설명할 수 있는 흐름의 파일 경로 (UX-17 AC32 받아쓰기 도움 이름).
     *
     * @throws BusinessException {@link #requestExplanation}과 같은 순서: ANALYSIS_404, ANALYSIS_033,
     *     ANALYSIS_037
     */
    @Transactional(readOnly = true)
    public List<String> explainablePaths(long userId, long analysisId, long unitId) {
        return explainable(userId, analysisId, unitId).stepList().stream()
                .map(FlowUnitStep::path)
                .distinct()
                .toList();
    }

    private FlowUnitRow explainable(long userId, long analysisId, long unitId) {
        Analysis analysis =
                analysisService
                        .findOwned(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_033);
        }
        // FR-1d: 만드는 중·실패한 선택 단원은 설명할 단계가 없다
        return mapper.findUnit(analysisId, unitId)
                .filter(FlowUnitRow::done)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_037));
    }

    /** 그 흐름의 내 설명, 지운 것 빼고 최근 순 5개. 주인이 아니면 ANALYSIS_404, 없는 흐름은 ANALYSIS_037. */
    @Transactional(readOnly = true)
    public FlowSelfExplanationListResponse explanations(long userId, long analysisId, long unitId) {
        analysisService
                .findOwned(userId, analysisId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        mapper.findUnit(analysisId, unitId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_037));
        return new FlowSelfExplanationListResponse(
                explanations.findByUnit(unitId, userId, LIST_LIMIT).stream()
                        .map(FlowSelfExplanationResponse::from)
                        .toList());
    }

    // ── 진행 계산 (AC13) ──

    /** 흐름마다 내 진행. 비회원이면 비어 있다(모두 false·0). */
    Map<Long, FlowUnitProgress> progress(
            AnalysisViewer viewer, long analysisId, List<FlowUnitRow> units) {
        Map<Long, FlowUnitProgress> out = new HashMap<>();
        if (viewer.userId() == null || units.isEmpty()) {
            return out;
        }
        long userId = viewer.userId();
        Long only = units.size() == 1 ? units.get(0).id() : null;
        Set<Long> read = new HashSet<>(mapper.findReadUnitIds(analysisId, userId));
        Set<Long> explained = new HashSet<>(mapper.findExplainedUnitIds(analysisId, userId));
        Map<Long, Boolean> checked = new HashMap<>();
        for (FlowCheckRow r : mapper.findChecks(analysisId, only, userId)) {
            checked.merge(
                    r.flowUnitId(), Boolean.TRUE.equals(r.lastCorrect()), Boolean::logicalAnd);
        }
        Map<Long, Integer> answered = new HashMap<>();
        for (FlowInterviewRow r : mapper.findInterview(analysisId, only, userId)) {
            answered.merge(r.flowUnitId(), r.answered(), Integer::sum);
        }
        for (FlowUnitRow u : units) {
            out.put(
                    u.id(),
                    new FlowUnitProgress(
                            read.contains(u.id()),
                            checked.getOrDefault(u.id(), true),
                            explained.contains(u.id()),
                            answered.getOrDefault(u.id(), 0)));
        }
        return out;
    }

    // ── 보이는 흐름 ──

    private List<FlowUnitRow> visible(
            AnalysisViewer viewer, AnalysisDetail analysis, List<FlowUnitRow> units) {
        if (viewer.isOwnerOf(analysis.getUserId())) {
            return units;
        }
        // 비주인에게는 다 만든 단원만 (FR-1d 선택 단원의 만드는 중·실패는 주인만)
        List<FlowUnitRow> done = units.stream().filter(FlowUnitRow::done).toList();
        if (done.isEmpty()) {
            return done;
        }
        Set<Long> selected = fullRunService.selectedFileIds(analysis.getId());
        // UX-17 AC42: 공식 샘플의 대표 흐름은 선별 밖 파일을 지나도 보인다. 주인이 고른 단원은 같은 파일을 지나도 전처럼 가린다
        Set<Long> withOpen = new HashSet<>(selected);
        withOpen.addAll(sampleFlowFiles.openFileIds(analysis.getId()));
        return done.stream()
                .map(u -> visibleTo(u, FlowUnitRow.ROUTE.equals(u.source()) ? withOpen : selected))
                .flatMap(Optional::stream)
                .toList();
    }

    private static Optional<FlowUnitRow> visibleTo(FlowUnitRow unit, Set<Long> shown) {
        FlowUnitRow u = unit.withoutHiddenTail(shown);
        return u.stepList().stream().allMatch(s -> shown.contains(s.fileId()))
                ? Optional.of(u)
                : Optional.empty();
    }

    private FlowUnitRow visibleUnit(AnalysisViewer viewer, AnalysisDetail analysis, long unitId) {
        return mapper.findUnit(analysis.getId(), unitId)
                .flatMap(u -> visible(viewer, analysis, List.of(u)).stream().findFirst())
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_037));
    }

    private static String validText(String raw) {
        String text = raw == null ? "" : raw.strip();
        int length = text.codePointCount(0, text.length());
        if (length < MIN_CHARS) {
            throw invalid("설명은 " + MIN_CHARS + "자 이상 써 주세요.");
        }
        if (length > MAX_CHARS) {
            throw invalid("설명은 " + MAX_CHARS + "자까지 쓸 수 있어요.");
        }
        return text;
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.COMMON_400, Map.of("text", message));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
