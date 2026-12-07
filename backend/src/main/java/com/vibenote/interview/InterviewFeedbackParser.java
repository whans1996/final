package com.vibenote.interview;

import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import tools.jackson.databind.JsonNode;

/**
 * 면접 답변 피드백 응답 검증·정리 (I-1b AC3·AC4, 5.3절). {@code advice}가 없거나 비면 형식 오류({@link
 * InvalidResponseException})로 보고 호출부가 1회 다시 묻는다. 나머지 필드는 없거나 틀린 항목을 버린다.
 */
public final class InterviewFeedbackParser {

    static final int MAX_CONCEPT_ERRORS = 3;
    static final int MAX_QUOTE = 200;
    static final int MAX_CORRECTION = 300;
    static final int MAX_ADVICE = 600;
    static final int MAX_HINT = 150;
    static final int MAX_FOLLOW_UP = 200;

    private InterviewFeedbackParser() {}

    /** 검증을 거친 피드백. 복습 추가(AC5) 전이라 {@code review}가 없다. */
    public record Parsed(
            List<Integer> coveredPoints,
            List<Integer> missedPoints,
            List<StoredFeedback.ConceptError> conceptErrors,
            List<Long> missedConceptIds,
            String advice,
            FeedbackGrade grade,
            String hint,
            String followUp) {

        /** 복습에 넣을 개념: 빠진 개념 ∪ 개념 오류의 카드 (id 오름차순). */
        public Set<Long> reviewConceptIds() {
            Set<Long> ids = new TreeSet<>(missedConceptIds);
            conceptErrors.stream()
                    .map(StoredFeedback.ConceptError::conceptId)
                    .filter(id -> id != null)
                    .forEach(ids::add);
            return ids;
        }
    }

    public static Parsed parse(JsonNode root, InterviewFeedbackPrompts.Input input) {
        if (root == null || !root.isObject()) {
            throw new InvalidResponseException("객체가 아님");
        }
        String advice = LlmJsonCall.text(root, "advice").strip();
        if (advice.isEmpty()) {
            throw new InvalidResponseException("advice가 비었음");
        }

        int points = input.keyPointCount();
        Set<Integer> covered = new TreeSet<>();
        for (JsonNode n : array(root, "coveredPoints")) {
            if (n.isIntegralNumber() && n.asInt() >= 1 && n.asInt() <= points) {
                covered.add(n.asInt());
            }
        }
        List<Integer> missed = new ArrayList<>();
        for (int i = 1; i <= points; i++) {
            if (!covered.contains(i)) {
                missed.add(i);
            }
        }

        List<StoredFeedback.ConceptError> errors = new ArrayList<>();
        for (JsonNode n : array(root, "conceptErrors")) {
            if (errors.size() >= MAX_CONCEPT_ERRORS) {
                break;
            }
            if (!n.isObject()) {
                continue;
            }
            String correction = string(n, "correction");
            if (correction.isEmpty()) {
                continue;
            }
            JsonNode id = n.get("conceptId");
            Long conceptId =
                    id != null && id.isIntegralNumber() && input.conceptIds().contains(id.asLong())
                            ? id.asLong()
                            : null;
            errors.add(
                    new StoredFeedback.ConceptError(
                            LlmJsonCall.cut(string(n, "quote"), MAX_QUOTE),
                            LlmJsonCall.cut(correction, MAX_CORRECTION),
                            conceptId));
        }

        Set<Long> missedConcepts = new LinkedHashSet<>();
        for (JsonNode n : array(root, "missedConceptIds")) {
            if (n.isIntegralNumber() && input.conceptIds().contains(n.asLong())) {
                missedConcepts.add(n.asLong());
            }
        }

        return new Parsed(
                List.copyOf(covered),
                List.copyOf(missed),
                List.copyOf(errors),
                List.copyOf(missedConcepts),
                LlmJsonCall.cut(advice, MAX_ADVICE),
                grade(covered.size(), points, errors.size()),
                optional(root, "hint", MAX_HINT),
                optional(root, "followUp", MAX_FOLLOW_UP));
    }

    /**
     * 힌트·꼬리 질문 (WP-9 AC34). 없거나 비었거나 {@code max}자를 넘으면 그 칸만 {@code null}이고 형식 오류로 보지 않는다 (자르면 질문이
     * 중간에 끊긴다).
     */
    private static String optional(JsonNode root, String field, int max) {
        String value = string(root, field);
        if (value.isEmpty() || value.codePointCount(0, value.length()) > max) {
            return null;
        }
        return value;
    }

    /** 모든 포인트를 짚고 개념 오류가 없으면 GOOD, 짚은 포인트가 있으면 PARTIAL, 없으면 WEAK (AC3). */
    static FeedbackGrade grade(int covered, int points, int errors) {
        if (covered == points && errors == 0) {
            return FeedbackGrade.GOOD;
        }
        return covered > 0 ? FeedbackGrade.PARTIAL : FeedbackGrade.WEAK;
    }

    private static Iterable<JsonNode> array(JsonNode root, String field) {
        JsonNode value = root.get(field);
        return value != null && value.isArray() ? value : List.of();
    }

    private static String string(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isString() ? value.asString().strip() : "";
    }
}
