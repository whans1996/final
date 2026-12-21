package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.analysis.full.RouteStep;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * 흐름 단위 첨삭 응답 검증·정리 (UX-8a AC15). 판정은 네 가지 중 하나만, 구절은 내 글에 그대로 있을 때만, 단계는 흐름에 있는 것만, 근거 줄은 그 단계 코드
 * 범위 안만 남긴다. 예외 메시지에 응답·내 글을 넣지 않는다.
 */
public final class FlowSelfExplanationParser {

    static final int MAX_ITEMS = 8;
    static final int MAX_CHARS = 200;
    private static final Set<String> VERDICTS = Set.of("CORRECT", "PARTIAL", "MISSING", "WRONG");

    private FlowSelfExplanationParser() {}

    /**
     * @param ranges 단계 order → 프롬프트에 보인 줄 범위 [시작, 끝]
     */
    public static FlowSelfExplanationResult parse(
            JsonNode root, String text, Map<Integer, int[]> ranges) {
        if (root == null || !root.isObject()) {
            throw new InvalidResponseException("객체가 아님");
        }
        JsonNode itemsNode = root.get("items");
        if (itemsNode == null || !itemsNode.isArray()) {
            throw new InvalidResponseException("items가 배열이 아님");
        }
        List<FlowSelfExplanationResult.Item> items = new ArrayList<>();
        for (JsonNode node : itemsNode) {
            if (items.size() == MAX_ITEMS) {
                break;
            }
            String verdict = string(node, "verdict");
            String comment = string(node, "comment");
            if (verdict == null
                    || !VERDICTS.contains(verdict.toUpperCase(Locale.ROOT))
                    || comment == null) {
                continue;
            }
            verdict = verdict.toUpperCase(Locale.ROOT);
            String quote = string(node, "quote");
            if ("MISSING".equals(verdict) || quote == null || !text.contains(quote)) {
                quote = null;
            }
            Integer order = integer(node, "stepOrder");
            int[] range = order == null ? null : ranges.get(order);
            if (range == null) {
                order = null;
            }
            Integer start = integer(node, "startLine");
            Integer end = integer(node, "endLine");
            if (range == null
                    || start == null
                    || end == null
                    || start < range[0]
                    || end < start
                    || end > range[1]) {
                start = null;
                end = null;
            }
            items.add(
                    new FlowSelfExplanationResult.Item(
                            verdict,
                            quote,
                            LlmJsonCall.cut(comment, MAX_CHARS),
                            order,
                            start,
                            end));
        }
        String feedback = string(root, "feedback");
        if (feedback == null) {
            throw new InvalidResponseException("feedback이 비었음");
        }
        if (items.isEmpty()) {
            throw new InvalidResponseException("남은 항목이 없음");
        }
        return new FlowSelfExplanationResult(
                List.copyOf(items), LlmJsonCall.cut(feedback, MAX_CHARS));
    }

    /** 단계마다 프롬프트에 보인 줄 범위 (원문 줄 수로 자름). 줄 범위가 없으면 원문 전체. */
    static int[] range(RouteStep s, String content) {
        int lines = content == null ? 0 : content.split("\n", -1).length;
        int start = s.startLine() == null ? 1 : Math.max(1, s.startLine());
        int end = s.endLine() == null ? lines : Math.min(lines, s.endLine());
        return new int[] {start, end};
    }

    private static String string(JsonNode node, String field) {
        JsonNode v = node == null ? null : node.get(field);
        if (v == null || !v.isString() || v.asString().isBlank()) {
            return null;
        }
        return v.asString().strip();
    }

    private static Integer integer(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return v != null && v.isIntegralNumber() ? v.asInt() : null;
    }
}
