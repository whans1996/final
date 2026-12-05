package com.vibenote.analysis.level;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.AnalysisOverview.LayerRole;
import com.vibenote.analysis.explain.AnalysisOverview.ReadingStep;
import java.util.List;

/**
 * {@code analysis_level_explanations.content} JSON (WP-6 4절). 단위 종류마다 쓰는 필드만 채우고 나머지는 저장하지 않는다:
 * OVERVIEW {summary, layers, readingOrder, metaphor(입문만, WP-6 F2)} · FILE {role, summary,
 * whyThisWay, commonMisconception} · FLOW {summary, steps}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LevelContent(
        String summary,
        List<LayerRole> layers,
        List<ReadingStep> readingOrder,
        String role,
        String whyThisWay,
        String commonMisconception,
        List<StepText> steps,
        AnalysisOverview.Metaphor metaphor) {

    /** 흐름 단계 하나의 수준별 글. 단계의 layer·path·symbol은 원래 흐름 것을 쓴다 (AC4). */
    public record StepText(String title, String description) {}

    static LevelContent overview(
            String summary,
            List<LayerRole> layers,
            List<ReadingStep> readingOrder,
            AnalysisOverview.Metaphor metaphor) {
        return new LevelContent(summary, layers, readingOrder, null, null, null, null, metaphor);
    }

    static LevelContent file(
            String role, String summary, String whyThisWay, String commonMisconception) {
        return new LevelContent(
                summary, null, null, role, whyThisWay, commonMisconception, null, null);
    }

    static LevelContent flow(String summary, List<StepText> steps) {
        return new LevelContent(summary, null, null, null, null, null, steps, null);
    }
}
