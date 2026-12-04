package com.vibenote.analysis.level;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.flow.AnalysisFlow;
import com.vibenote.analysis.flow.FlowStep;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 한 수준의 개요·파일·흐름 설명 (WP-6 AC6). 원래 수준이면 기존 컬럼을, 아니면 {@code analysis_level_explanations}를 같은 모양으로
 * 준다. 남·비회원·링크 열람자에게는 선별 파일만 준다 (WP-1 V2).
 */
@Service
public class LevelExplanationService {

    static final String ORIGINAL = "ORIGINAL";
    static final String NONE = "NONE";

    private final LevelMapper levelMapper;
    private final AnalysisService analysisService;

    LevelExplanationService(LevelMapper levelMapper, AnalysisService analysisService) {
        this.levelMapper = levelMapper;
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
        List<AnalysisFile> files =
                levelMapper.findExplainedFileTexts(analysisId).stream()
                        .filter(f -> owner || f.isSelected())
                        .toList();
        List<AnalysisFlow> flows = levelMapper.findDoneFlows(analysisId);
        if (level == analysis.getLevel()) {
            return original(analysis, files, flows);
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
                        file(f, c.role(), c.summary(), c.whyThisWay(), c.commonMisconception()));
            }
        }
        List<FlowExplanationItem> flowItems = new ArrayList<>();
        for (AnalysisFlow flow : flows) {
            LevelContent c = made.get(ExplanationTarget.FLOW).get(flow.getId());
            if (c != null && c.steps() != null && c.steps().size() == stepCount(flow)) {
                flowItems.add(flow(flow, c.summary(), c.steps()));
            }
        }
        return new ExplanationsResponse(
                level,
                status,
                overview == null
                        ? null
                        : new OverviewExplanation(
                                ExplanationParagraph.of(overview.summary()),
                                Objects.requireNonNullElse(overview.layers(), List.of()),
                                Objects.requireNonNullElse(overview.readingOrder(), List.of())),
                fileItems,
                flowItems);
    }

    private static ExplanationsResponse original(
            AnalysisDetail analysis, List<AnalysisFile> files, List<AnalysisFlow> flows) {
        AnalysisOverview overview = analysis.getOverview();
        return new ExplanationsResponse(
                analysis.getLevel(),
                ORIGINAL,
                overview == null
                        ? null
                        : new OverviewExplanation(
                                ExplanationParagraph.of(overview.summary()),
                                Objects.requireNonNullElse(overview.layers(), List.of()),
                                Objects.requireNonNullElse(overview.readingOrder(), List.of())),
                files.stream()
                        .map(
                                f ->
                                        file(
                                                f,
                                                f.getRole(),
                                                f.getSummary(),
                                                f.getWhyThisWay(),
                                                f.getCommonMisconception()))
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
                                                        .toList()))
                        .toList());
    }

    private static FileExplanationItem file(
            AnalysisFile f,
            String role,
            String summary,
            String whyThisWay,
            String commonMisconception) {
        return new FileExplanationItem(
                f.getId(),
                f.getPath(),
                f.getLayer(),
                role,
                ExplanationParagraph.of(summary),
                ExplanationParagraph.of(whyThisWay),
                ExplanationParagraph.of(commonMisconception));
    }

    /** 원래 단계의 layer·path·symbol에 그 수준의 글을 붙인다 (AC4). 호출자가 단계 수가 같음을 확인한다. */
    private static FlowExplanationItem flow(
            AnalysisFlow flow, String summary, List<StepText> texts) {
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
                            ExplanationParagraph.of(t.description())));
        }
        return new FlowExplanationItem(
                flow.getId(), flow.getEndpoint(), ExplanationParagraph.of(summary), items);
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
}
