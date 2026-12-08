package com.vibenote.concept.selfexplain;

import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.reviewplan.ReviewGrade;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import tools.jackson.databind.JsonNode;

/**
 * 설명 피드백 응답 검증·정리 (WP-7 AC32, spec 6절 스키마). 세 목록은 배열이어야 하고 빈 항목은 버리며 5개·200자까지 남긴다. 등급은 네 가지 중 하나,
 * 피드백은 비어 있지 않아야 한다. 예외 메시지에 응답·내 글을 넣지 않는다 ({@link LlmJsonCall}이 로그에 남긴다).
 */
public final class SelfExplanationParser {

    static final int MAX_ITEMS = 5;
    static final int MAX_ITEM_CHARS = 200;
    static final int MAX_FEEDBACK_CHARS = 200;

    private SelfExplanationParser() {}

    public static SelfExplanationResult parse(JsonNode root) {
        if (root == null || !root.isObject()) {
            throw new InvalidResponseException("객체가 아님");
        }
        List<String> covered = items(root, "covered");
        List<String> missing = items(root, "missing");
        List<String> incorrect = items(root, "incorrect");
        ReviewGrade grade = grade(root.get("suggestedGrade"));
        JsonNode feedbackNode = root.get("feedback");
        String feedback =
                feedbackNode != null && feedbackNode.isString()
                        ? feedbackNode.asString().strip()
                        : "";
        if (feedback.isEmpty()) {
            throw new InvalidResponseException("feedback이 비었음");
        }
        return new SelfExplanationResult(
                covered, missing, incorrect, grade, LlmJsonCall.cut(feedback, MAX_FEEDBACK_CHARS));
    }

    private static List<String> items(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isArray()) {
            throw new InvalidResponseException(field + "가 배열이 아님");
        }
        List<String> out = new ArrayList<>();
        for (JsonNode item : node) {
            if (out.size() == MAX_ITEMS) {
                break;
            }
            if (!item.isString() || item.asString().isBlank()) {
                continue;
            }
            out.add(LlmJsonCall.cut(item.asString().strip(), MAX_ITEM_CHARS));
        }
        return List.copyOf(out);
    }

    private static ReviewGrade grade(JsonNode node) {
        if (node == null || !node.isString()) {
            throw new InvalidResponseException("suggestedGrade가 없음");
        }
        try {
            return ReviewGrade.valueOf(node.asString().strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new InvalidResponseException("suggestedGrade가 네 가지 밖");
        }
    }
}
