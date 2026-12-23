package com.vibenote.analysis.level;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.flow.AnalysisFlow;
import com.vibenote.analysis.flow.FlowStep;
import com.vibenote.analysis.flow.FlowStepScope;
import com.vibenote.analysis.level.LevelContent.StepText;
import com.vibenote.analysis.level.dto.ExplanationParagraph;
import com.vibenote.analysis.level.dto.ExplanationsResponse;
import com.vibenote.analysis.level.dto.ExplanationsResponse.FileExplanationItem;
import com.vibenote.analysis.level.dto.ExplanationsResponse.FlowExplanationItem;
import com.vibenote.analysis.level.dto.ExplanationsResponse.FlowStepExplanation;
import com.vibenote.analysis.level.dto.ExplanationsResponse.OverviewExplanation;
import com.vibenote.common.Level;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 한 수준의 개요·파일·흐름 설명 (WP-6 AC6). 원래 수준이면 기존 컬럼을, 아니면 {@code analysis_level_explanations}를 같은 모양으로
 * 준다. 남·비회원·링크 열람자에게는 선별 파일만 준다 (WP-1 V2). 문단마다 주인이 고친 글·메모(I3)와 내 신고(C5)를 붙인다 (PR②).
 */
@Service
public class LevelExplanationService {

    static final String ORIGINAL = "ORIGINAL";
    static final String NONE = "NONE";

    private final LevelMapper levelMapper;
    private final ExplanationFeedbackMapper feedbackMapper;
    private final AnalysisService analysisService;

    LevelExplanationService(
            LevelMapper levelMapper,
            ExplanationFeedbackMapper feedbackMapper,
            AnalysisService analysisService) {
        this.levelMapper = levelMapper;
        this.feedbackMapper = feedbackMapper;
        this.analysisService = analysisService;
    }

    /**
     * @param levelText null이면 원래 수준
     */
    @Transactional(readOnly = true)
    public ExplanationsResponse explanations(
            AnalysisViewer viewer, long analysisId, String levelText) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        Level level =
                levelText == null ? analysis.getLevel() : LevelRunService.parseLevel(levelText);
        boolean owner = viewer.isOwnerOf(analysis.getUserId());
        Paragraphs paragraphs =
                new Paragraphs(
                        level,
                        feedbackMapper.findNotes(analysisId, level),
                        viewer.userId() == null
                                ? List.of()
                                : feedbackMapper.findReports(viewer.userId(), analysisId, level),
                        owner);
        return build(analysis, level, owner, paragraphs);
    }

    /**
     * 이 사람에게 보이는 그 수준의 문단이면 AI 원문 (고치기·신고 대상 확인, AC19·AC23). 만들지 않은 단위·남에게 안 보이는 선정 밖 파일·없는 단계면
     * empty.
     */
    @Transactional(readOnly = true)
    public Optional<String> aiText(AnalysisViewer viewer, long analysisId, ParagraphKey key) {
        AnalysisDetail analysis = analysisService.checkViewableDetail(viewer, analysisId);
        Paragraphs paragraphs = new Paragraphs(key.level(), List.of(), List.of(), false);
        build(analysis, key.level(), viewer.isOwnerOf(analysis.getUserId()), paragraphs);
        return Optional.ofNullable(paragraphs.aiTexts.get(key));
    }

    /** 고친 글·메모·내 신고를 붙인 문단 하나 (PUT 응답). */
    static ExplanationParagraph paragraph(
            ParagraphKey key, String aiText, ExplanationNote note, ReportReason myReport) {
        Paragraphs paragraphs =
                new Paragraphs(
                        key.level(),
                        note == null ? List.of() : List.of(note),
                        myReport == null
                                ? List.of()
                                : List.of(
                                        new ExplanationReport(
                                                key.targetType(),
                                                key.targetId(),
                                                key.field(),
                                                myReport)),
                        true);
        return paragraphs.of(key.targetType(), key.targetId(), key.field(), aiText);
    }

    private ExplanationsResponse build(
            AnalysisDetail analysis, Level level, boolean owner, Paragraphs paragraphs) {
        long analysisId = analysis.getId();
        List<AnalysisFile> files =
                levelMapper.findExplainedFileTexts(analysisId).stream()
                        .filter(f -> owner || f.isSelected())
                        .toList();
        List<AnalysisFlow> flows = levelMapper.findDoneFlows(analysisId);
        scopeSteps(analysisId, flows, owner);
        if (level == analysis.getLevel()) {
            return original(analysis, files, flows, paragraphs);
        }
        String status =
                levelMapper.findRun(analysisId, level).map(r -> r.getStatus().name()).orElse(NONE);
        Map<ExplanationTarget, Map<Long, LevelContent>> made =
                byTarget(levelMapper.findExplanations(analysisId, level));

        LevelContent overview = made.get(ExplanationTarget.OVERVIEW).get(analysisId);
        List<FileExplanationItem> fileItems = new ArrayList<>();
        for (AnalysisFile f : files) {
            LevelContent c = made.get(ExplanationTarget.FILE).get(f.getId());
            if (c != null) {
                fileItems.add(
                        file(
                                f,
                                c.role(),
                                c.summary(),
                                c.whyThisWay(),
                                c.commonMisconception(),
                                paragraphs));
            }
        }
        List<FlowExplanationItem> flowItems = new ArrayList<>();
        for (AnalysisFlow flow : flows) {
            LevelContent c = made.get(ExplanationTarget.FLOW).get(flow.getId());
            if (c != null && c.steps() != null && c.steps().size() == stepCount(flow)) {
                flowItems.add(flow(flow, c.summary(), c.steps(), paragraphs));
            }
        }
        return new ExplanationsResponse(
                level,
                status,
                overview == null
                        ? null
                        : overview(
                                analysisId,
                                overview.summary(),
                                overview.layers(),
                                overview.readingOrder(),
                                overview.metaphor(),
                                paragraphs),
                fileItems,
                flowItems);
    }

    private static ExplanationsResponse original(
            AnalysisDetail analysis,
            List<AnalysisFile> files,
            List<AnalysisFlow> flows,
            Paragraphs paragraphs) {
        AnalysisOverview overview = analysis.getOverview();
        return new ExplanationsResponse(
                analysis.getLevel(),
                ORIGINAL,
                overview == null
                        ? null
                        : overview(
                                analysis.getId(),
                                overview.summary(),
                                overview.layers(),
                                overview.readingOrder(),
                                overview.metaphor(),
                                paragraphs),
                files.stream()
                        .map(
                                f ->
                                        file(
                                                f,
                                                f.getRole(),
                                                f.getSummary(),
                                                f.getWhyThisWay(),
                                                f.getCommonMisconception(),
                                                paragraphs))
                        .toList(),
                flows.stream()
                        .map(
                                flow ->
                                        flow(
                                                flow,
                                                flow.getSummary(),
                                                flowSteps(flow).stream()
                                                        .map(
                                                                s ->
                                                                        new StepText(
                                                                                s.title(),
                                                                                s.description()))
                                                        .toList(),
                                                paragraphs))
                        .toList());
    }

    private static OverviewExplanation overview(
            long analysisId,
            String summary,
            List<AnalysisOverview.LayerRole> layers,
            List<AnalysisOverview.ReadingStep> readingOrder,
            AnalysisOverview.Metaphor metaphor,
            Paragraphs paragraphs) {
        return new OverviewExplanation(
                paragraphs.of(ExplanationTarget.OVERVIEW, analysisId, "summary", summary),
                Objects.requireNonNullElse(layers, List.of()),
                Objects.requireNonNullElse(readingOrder, List.of()),
                metaphor);
    }

    private static FileExplanationItem file(
            AnalysisFile f,
            String role,
            String summary,
            String whyThisWay,
            String commonMisconception,
            Paragraphs paragraphs) {
        return new FileExplanationItem(
                f.getId(),
                f.getPath(),
                f.getLayer(),
                role,
                paragraphs.of(ExplanationTarget.FILE, f.getId(), "summary", summary),
                paragraphs.of(ExplanationTarget.FILE, f.getId(), "whyThisWay", whyThisWay),
                paragraphs.of(
                        ExplanationTarget.FILE,
                        f.getId(),
                        "commonMisconception",
                        commonMisconception));
    }

    /** 원래 단계의 layer·path·symbol에 그 수준의 글을 붙인다 (AC4). 호출자가 단계 수가 같음을 확인한다. */
    private static FlowExplanationItem flow(
            AnalysisFlow flow, String summary, List<StepText> texts, Paragraphs paragraphs) {
        List<FlowStep> steps = flowSteps(flow);
        List<FlowStepExplanation> items = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            FlowStep s = steps.get(i);
            StepText t = texts.get(i);
            items.add(
                    new FlowStepExplanation(
                            i + 1,
                            s.layer(),
                            s.fileId(),
                            s.path(),
                            s.symbol(),
                            t.title(),
                            paragraphs.of(
                                    ExplanationTarget.FLOW,
                                    flow.getId(),
                                    ParagraphKey.stepField(i),
                                    t.description())));
        }
        return new FlowExplanationItem(
                flow.getId(),
                flow.getEndpoint(),
                paragraphs.of(ExplanationTarget.FLOW, flow.getId(), "summary", summary),
                items);
    }

    /** 흐름 단계의 파일 정보를 보는 사람에 맞춘다 (#468, {@link FlowStepScope}). 읽어 온 사본만 바꾼다. */
    private void scopeSteps(long analysisId, List<AnalysisFlow> flows, boolean owner) {
        if (flows.stream().allMatch(f -> flowSteps(f).isEmpty())) {
            return;
        }
        List<AnalysisFile> refs = analysisService.findFileRefs(analysisId);
        for (AnalysisFlow flow : flows) {
            flow.setSteps(
                    FlowStepScope.apply(flowSteps(flow), owner, refs).toArray(FlowStep[]::new));
        }
    }

    private static List<FlowStep> flowSteps(AnalysisFlow flow) {
        return flow.getSteps() == null ? List.of() : List.of(flow.getSteps());
    }

    private static int stepCount(AnalysisFlow flow) {
        return flowSteps(flow).size();
    }

    private static Map<ExplanationTarget, Map<Long, LevelContent>> byTarget(
            List<LevelExplanation> rows) {
        Map<ExplanationTarget, Map<Long, LevelContent>> result =
                new EnumMap<>(ExplanationTarget.class);
        for (ExplanationTarget t : ExplanationTarget.values()) {
            result.put(t, new HashMap<>());
        }
        rows.forEach(r -> result.get(r.targetType()).put(r.targetId(), r.content()));
        return result;
    }

    /**
     * 한 수준의 문단을 만든다. 주인이 고친 글은 누구에게나(AC21), 메모는 주인에게만(AC22), 신고는 요청한 회원 것만(AC18) 붙인다. 만든 문단의 AI 원문을
     * {@code aiTexts}에 남겨 고치기·신고 대상 확인에 쓴다.
     */
    private static final class Paragraphs {

        private final Level level;
        private final Map<ParagraphKey, ExplanationNote> notes = new HashMap<>();
        private final Map<ParagraphKey, ReportReason> reports = new HashMap<>();
        private final boolean owner;
        private final Map<ParagraphKey, String> aiTexts = new HashMap<>();

        Paragraphs(
                Level level,
                List<ExplanationNote> notes,
                List<ExplanationReport> reports,
                boolean owner) {
            this.level = level;
            this.owner = owner;
            notes.forEach(n -> this.notes.put(key(n.targetType(), n.targetId(), n.field()), n));
            reports.forEach(
                    r ->
                            this.reports.put(
                                    key(r.targetType(), r.targetId(), r.field()), r.reason()));
        }

        private ParagraphKey key(ExplanationTarget type, long id, String field) {
            return new ParagraphKey(level, type, id, field);
        }

        ExplanationParagraph of(ExplanationTarget type, long id, String field, String aiText) {
            if (aiText == null || aiText.isBlank()) {
                return null;
            }
            ParagraphKey key = key(type, id, field);
            aiTexts.put(key, aiText);
            ExplanationNote note = notes.get(key);
            ReportReason report = reports.get(key);
            boolean edited = note != null && note.editedText() != null;
            return new ExplanationParagraph(
                    edited ? note.editedText() : aiText,
                    edited,
                    edited ? aiText : null,
                    owner && note != null ? note.memo() : null,
                    report == null ? null : report.name());
        }
    }
}
