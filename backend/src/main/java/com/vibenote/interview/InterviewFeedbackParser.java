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
    static final int MAX_FOLLOW_UP_KEY_POINTS = 3;
    static final int MAX_FOLLOW_UP_KEY_POINT_CHARS = 200;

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
            String followUp,
            List<String> followUpKeyPoints,
            StoredFeedback.Elements elements,
            Boolean conclusionFirst,
            StoredFeedback.ElementTips elementTips) {

        public Parsed(
                List<Integer> coveredPoints,
                List<Integer> missedPoints,
                List<StoredFeedback.ConceptError> conceptErrors,
                List<Long> missedConceptIds,
                String advice,
                FeedbackGrade grade,
                String hint,
                String followUp,
                List<String> followUpKeyPoints) {
            this(
                    coveredPoints,
                    missedPoints,
                    conceptErrors,
                    missedConceptIds,
                    advice,
                    grade,
                    hint,
                    followUp,
                    followUpKeyPoints,
                    null,
                    null,
                    null);
        }

        public Parsed(
                List<Integer> coveredPoints,
                List<Integer> missedPoints,
                List<StoredFeedback.ConceptError> conceptErrors,
                List<Long> missedConceptIds,
                String advice,
                FeedbackGrade grade,
                String hint,
                String followUp) {
            this(
                    coveredPoints,
                    missedPoints,
                    conceptErrors,
                    missedConceptIds,
                    advice,
                    grade,
                    hint,
                    followUp,
                    List.of(),
                    null,
                    null,
                    null);
        }

        /** 복습에 넣을 개념: 빠진 개념 ∪ 개념 오류의 카드 (id 오름차순). */
        public Set<Long> reviewConceptIds() {
            Set<Long> ids = new TreeSet<>(missedConceptIds);
            conceptErrors.stream()
                    .map(StoredFeedback.ConceptError::conceptId)
                    .filter(id -> id != null)
                    .forEach(ids::add);
            return ids;
        }

        /** 코드에 대해 말한 것이 없는 답이라 꼬리 질문을 하지 않는다 (UX-17 AC19). */
        boolean saidNothing() {
            return InterviewFeedbackParser.saidNothing(
                    coveredPoints.size(),
                    coveredPoints.size() + missedPoints.size(),
                    conceptErrors.size(),
                    elements);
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
        String answer = normalize(input.answerText());
        for (JsonNode n : array(root, "conceptErrors")) {
            if (errors.size() >= MAX_CONCEPT_ERRORS) {
                break;
            }
            // UX-17: 맞는 말에 덧붙인 설명(INCOMPLETE·STYLE)은 틀린 부분으로 보이지 않게 버린다. kind가 없는 이전 형식은 그대로 둔다
            if (!n.isObject() || !"WRONG".equals(n.path("kind").asString("WRONG"))) {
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
            // #460 I-2: 답에 없는 인용은 사용자 말처럼 보이지 않게 버리고 바로잡기만 남긴다
            String quote = string(n, "quote");
            String normalized = normalize(quote);
            boolean inAnswer = !normalized.isEmpty() && answer.contains(normalized);
            errors.add(
                    new StoredFeedback.ConceptError(
                            inAnswer ? LlmJsonCall.cut(quote, MAX_QUOTE) : null,
                            LlmJsonCall.cut(correction, MAX_CORRECTION),
                            conceptId));
        }

        Set<Long> missedConcepts = new LinkedHashSet<>();
        for (JsonNode n : array(root, "missedConceptIds")) {
            if (n.isIntegralNumber() && input.conceptIds().contains(n.asLong())) {
                missedConcepts.add(n.asLong());
            }
        }

        StoredFeedback.Elements elements = elements(root);
        String followUp =
                saidNothing(covered.size(), points, errors.size(), elements)
                        ? null
                        : optional(root, "followUp", MAX_FOLLOW_UP);
        return new Parsed(
                List.copyOf(covered),
                List.copyOf(missed),
                List.copyOf(errors),
                List.copyOf(missedConcepts),
                LlmJsonCall.cut(advice, MAX_ADVICE),
                grade(covered.size(), points, errors.size()),
                optional(root, "hint", MAX_HINT),
                followUp,
                followUp == null ? List.of() : followUpKeyPoints(root),
                elements,
                conclusionFirst(root),
                elementTips(root, elements));
    }

    /**
     * 코드에 대해 말한 것이 없는 답인가 (UX-17 AC19): 짚은 포인트·오류·근거가 모두 없다. 파고들 말이 없으므로 꼬리 질문을 하지 않는다. 채점할 포인트가
     * 없거나 3요소를 못 받았으면 판단하지 않는다(false).
     */
    private static boolean saidNothing(
            int covered, int points, int errors, StoredFeedback.Elements elements) {
        return points > 0
                && covered == 0
                && errors == 0
                && elements != null
                && !elements.evidence();
    }

    /**
     * 결론부터 말했는지 (AU-1 AC44). 첫 문장의 종류를 받아 코드가 정한다 (UX-17): 틀린 내용이라도 물은 것에 바로 답했으면 결론부터 말한 것이다. 종류가
     * 없는 응답(이전 형식)은 true/false 값을 그대로 쓴다.
     */
    private static Boolean conclusionFirst(JsonNode root) {
        return switch (root.path("opening").asString("")) {
            case "ANSWER", "WRONG_ANSWER" -> true;
            case "BACKGROUND" -> false;
            default -> bool(root, "conclusionFirst");
        };
    }

    static final int MAX_ELEMENT_TIP = 150;

    /** 3요소 (AU-1 AC44). 세 값이 모두 true/false로 와야 남고, 아니면 null(형식 오류로 보지 않는다). */
    static StoredFeedback.Elements elements(JsonNode root) {
        JsonNode e = root.get("elements");
        if (e == null || !e.isObject()) {
            return null;
        }
        Boolean evidence = bool(e, "evidence");
        Boolean alternative = bool(e, "alternative");
        Boolean result = bool(e, "result");
        if (evidence == null || alternative == null || result == null) {
            return null;
        }
        return new StoredFeedback.Elements(evidence, alternative, result);
    }

    /** 빠진 요소의 보충 예시만 남긴다. 3요소가 없거나 빠진 요소가 없으면 null. */
    static StoredFeedback.ElementTips elementTips(JsonNode root, StoredFeedback.Elements elements) {
        JsonNode t = root.get("elementTips");
        if (elements == null || t == null || !t.isObject()) {
            return null;
        }
        String evidence = elements.evidence() ? null : optional(t, "evidence", MAX_ELEMENT_TIP);
        String alternative =
                elements.alternative() ? null : optional(t, "alternative", MAX_ELEMENT_TIP);
        String result = elements.result() ? null : optional(t, "result", MAX_ELEMENT_TIP);
        if (evidence == null && alternative == null && result == null) {
            return null;
        }
        return new StoredFeedback.ElementTips(evidence, alternative, result);
    }

    private static Boolean bool(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isBoolean() ? value.asBoolean() : null;
    }

    /**
     * 꼬리 질문의 핵심 포인트 (#460 I-1). 문자열만 {@value #MAX_FOLLOW_UP_KEY_POINTS}개까지, 길면 자른다. 없어도 형식 오류가 아니다.
     */
    private static List<String> followUpKeyPoints(JsonNode root) {
        List<String> points = new ArrayList<>();
        for (JsonNode n : array(root, "followUpKeyPoints")) {
            if (points.size() >= MAX_FOLLOW_UP_KEY_POINTS) {
                break;
            }
            if (n.isString() && !n.asString().isBlank()) {
                points.add(LlmJsonCall.cut(n.asString().strip(), MAX_FOLLOW_UP_KEY_POINT_CHARS));
            }
        }
        return List.copyOf(points);
    }

    /** 공백(줄바꿈 포함)을 한 칸으로 줄이고 앞뒤를 뗀다. 인용 비교용. */
    static String normalize(String text) {
        return text == null ? "" : text.replaceAll("\\s+", " ").strip();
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

    /**
     * 모든 포인트를 짚고 개념 오류가 없으면 GOOD, 짚은 포인트가 있으면 PARTIAL, 없으면 WEAK (AC3). 포인트가 없는 꼬리 답(#460 이전에 만든 꼬리
     * 질문)은 개념 오류가 없으면 GOOD, 있으면 PARTIAL이다.
     */
    static FeedbackGrade grade(int covered, int points, int errors) {
        if (covered == points && errors == 0) {
            return FeedbackGrade.GOOD;
        }
        if (points == 0) {
            return FeedbackGrade.PARTIAL;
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
