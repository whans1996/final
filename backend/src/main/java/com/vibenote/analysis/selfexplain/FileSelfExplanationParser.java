package com.vibenote.analysis.selfexplain;

import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * 파일 단위 첨삭 응답 검증·정리 (AX-1 AC35). 판정은 네 가지 중 하나만, 구절은 내 글에 그대로 있을 때만, 근거 줄은 파일 안의 범위만 남긴다. 예외 메시지에
 * 응답·내 글을 넣지 않는다.
 */
public final class FileSelfExplanationParser {

    static final int MAX_ITEMS = 8;
    static final int MAX_CHARS = 200;
    private static final Set<String> VERDICTS = Set.of("CORRECT", "PARTIAL", "MISSING", "WRONG");

    private FileSelfExplanationParser() {}

    public static FileSelfExplanationResult parse(JsonNode root, String text, int lineCount) {
        if (root == null || !root.isObject()) {
            throw new InvalidResponseException("객체가 아님");
        }
        JsonNode itemsNode = root.get("items");
        if (itemsNode == null || !itemsNode.isArray()) {
            throw new InvalidResponseException("items가 배열이 아님");
        }
        List<FileSelfExplanationResult.Item> items = new ArrayList<>();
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
            Integer start = integer(node, "startLine");
            Integer end = integer(node, "endLine");
            if (start == null || end == null || start < 1 || end < start || end > lineCount) {
                start = null;
                end = null;
            }
            items.add(
                    new FileSelfExplanationResult.Item(
                            verdict, quote, LlmJsonCall.cut(comment, MAX_CHARS), start, end));
        }
        String feedback = string(root, "feedback");
        if (feedback == null) {
            throw new InvalidResponseException("feedback이 비었음");
        }
        if (items.isEmpty()) {
            throw new InvalidResponseException("남은 항목이 없음");
        }
        return new FileSelfExplanationResult(
                List.copyOf(items), LlmJsonCall.cut(feedback, MAX_CHARS));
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
