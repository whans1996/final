package com.vibenote.analysis.flow;

import com.vibenote.analysis.EvidenceGrade;
import java.util.ArrayList;
import java.util.List;

/**
 * 흐름 단계의 근거를 코드로만 판정한다 (WP-5 AC1·AC2, 1.2절 결정 2). LLM 출력은 바꾸지 않는다.
 *
 * <ul>
 *   <li>단계의 fileId·symbol로 선언 줄 범위를 찾으면 {@code startLine}·{@code endLine}을 붙인다
 *   <li>범위가 있고 1단계이거나 앞 단계 파일과 같은 파일·구조 간선(방향 무관)으로 이어지면 {@link EvidenceGrade#CODE}, 그 밖은 {@link
 *       EvidenceGrade#AI}
 *   <li>구조를 모르면(계산 실패·작업 예산 초과) 이어짐을 확인할 수 없어 2단계부터는 AI다. 1단계는 이어짐을 보지 않으므로 그대로 판정한다
 * </ul>
 */
public final class FlowEvidenceGrader {

    /** (fileId, symbol) → 줄 범위. 못 찾으면 null. */
    @FunctionalInterface
    public interface Ranges {
        SymbolRange find(long fileId, String symbol);
    }

    private FlowEvidenceGrader() {}

    /**
     * @param steps 저장된 단계 (null이면 null)
     * @param links 구조 간선. 모르면 null
     * @return 근거를 붙인 사본 (같은 순서)
     */
    public static List<FlowStep> grade(List<FlowStep> steps, Ranges ranges, FileLinks links) {
        if (steps == null) {
            return null;
        }
        List<FlowStep> out = new ArrayList<>(steps.size());
        FlowStep previous = null;
        for (FlowStep step : steps) {
            SymbolRange range =
                    step.fileId() == null || step.symbol() == null
                            ? null
                            : ranges.find(step.fileId(), step.symbol());
            boolean code = range != null && (previous == null || linked(previous, step, links));
            out.add(step.withEvidence(range, code ? EvidenceGrade.CODE : EvidenceGrade.AI));
            previous = step;
        }
        return out;
    }

    private static boolean linked(FlowStep previous, FlowStep step, FileLinks links) {
        return links != null
                && previous.fileId() != null
                && links.connected(previous.fileId(), step.fileId());
    }
}
