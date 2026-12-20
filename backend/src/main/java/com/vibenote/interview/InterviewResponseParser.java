package com.vibenote.interview;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.LineRange;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * 면접 질문 응답 검증·정리 (I-1a AC3·AC4, 5.3절). 질문 단위로 걸러 내고(범주 밖·근거 0개·핵심 포인트 0개는 버림), 남은 질문이 하한보다 적으면 형식
 * 오류로 본다 ({@link LlmJsonCall}이 1회 다시 묻는다). "내가 안 만든 부분"({@code NOT_MINE}, T-1b AC4)은 근거를 담당 밖 파일에서만
 * 받고 {@code maxNotMine}개까지만 남긴다. 담당이 없으면 모두 버린다.
 */
public final class InterviewResponseParser {

    static final int MAX_QUESTION_CHARS = 300;
    static final int MAX_KEY_POINT_CHARS = 200;
    static final int MAX_KEY_POINTS = 5;
    static final int MAX_EVIDENCE = 3;
    static final int MAX_CONCEPTS = 3;
    static final int MAX_FOLLOW_UPS = 3;
    static final int MIN_FOLLOW_UPS = 2;
    static final int MAX_FOLLOW_UP_CHARS = 200;
    static final int MAX_FOLLOW_UP_KEY_POINTS = 3;

    /** 1개 이상 있어야 하는 범주 (#460 I-3). */
    static final Set<InterviewCategory> REQUIRED_CATEGORIES =
            EnumSet.of(
                    InterviewCategory.STRUCTURE,
                    InterviewCategory.TECH_CHOICE,
                    InterviewCategory.FLOW,
                    InterviewCategory.LIMITATION);

    private InterviewResponseParser() {}

    /**
     * @throws InvalidResponseException 형식이 틀리거나 남은 질문이 {@code minQuestions}보다 적을 때
     */
    public static List<GeneratedQuestion> parse(
            JsonNode root, InterviewPrompts.Input input, InterviewProperties props) {
        if (root == null || !root.isObject() || !root.path("questions").isArray()) {
            throw new InvalidResponseException("questions 배열이 없음");
        }
        List<GeneratedQuestion> result = new ArrayList<>();
        int notMine = 0;
        // #558: 버린 이유별 수 [범주·질문, 담당 없음 NOT_MINE, 핵심 포인트, 근거]. 형식 오류 로그로 원인을 바로 보게 한다
        int[] drops = new int[4];
        for (JsonNode item : root.path("questions")) {
            if (result.size() >= props.maxQuestions()) {
                break;
            }
            GeneratedQuestion q = question(item, input, result.size() + 1, drops);
            if (q == null) {
                continue;
            }
            if (q.category() == InterviewCategory.NOT_MINE && ++notMine > props.maxNotMine()) {
                continue;
            }
            result.add(q);
        }
        if (result.size() < props.minQuestions()) {
            throw new InvalidResponseException(
                    "유효한 질문 %d개 (최소 %d개, 버림: 범주·질문 %d, 담당 밖 %d, 핵심 포인트 %d, 근거 %d)"
                            .formatted(
                                    result.size(),
                                    props.minQuestions(),
                                    drops[0],
                                    drops[1],
                                    drops[2],
                                    drops[3]));
        }
        // #460 I-3: 구조·기술 선택 이유·핵심 흐름·한계와 개선은 1개 이상 (사다리 L3 "왜"가 빠지지 않게).
        // NOT_MINE은 근거가 팀원 파일이어야 남아 강제하면 묶음 전체가 실패할 수 있어 강제하지 않는다
        Set<InterviewCategory> missing = EnumSet.copyOf(REQUIRED_CATEGORIES);
        result.forEach(q -> missing.remove(q.category()));
        if (!missing.isEmpty()) {
            throw new InvalidResponseException("범주가 빠짐: " + missing);
        }
        return List.copyOf(result);
    }

    /** 버릴 질문이면 null. */
    private static GeneratedQuestion question(
            JsonNode item, InterviewPrompts.Input input, int no, int[] drops) {
        InterviewCategory category = item.isObject() ? category(item.get("category")) : null;
        String question = item.isObject() ? string(item.get("question")) : null;
        if (category == null || question == null) {
            drops[0]++;
            return null;
        }
        if (category == InterviewCategory.NOT_MINE && input.notMineFileNos().isEmpty()) {
            drops[1]++;
            return null;
        }
        List<String> keyPoints = keyPoints(item.get("keyPoints"));
        if (keyPoints.isEmpty()) {
            drops[2]++;
            return null;
        }
        List<InterviewEvidence> evidence =
                evidence(item.get("evidence"), input, category == InterviewCategory.NOT_MINE);
        if (evidence.isEmpty()) {
            drops[3]++;
            return null;
        }
        InterviewQuestionType type = InterviewQuestionType.parse(string(item.get("type")));
        return new GeneratedQuestion(
                no,
                category,
                LlmJsonCall.cut(question, MAX_QUESTION_CHARS),
                keyPoints,
                evidence,
                conceptIds(item.get("conceptIds"), input.conceptIds()),
                type != null ? type : InterviewQuestionType.of(category),
                followUps(item.get("followUps")));
    }

    /**
     * 꼬리 질문 (AU-1 AC41). 질문·방향·포인트 1개 이상이 있는 것만 3개까지, 왜 → 대안 → 검증 → 한계 → 원리 순으로 둔다. 남은 것이 2개보다 적으면
     * 꼬리 없이 저장한다 (대표 질문은 버리지 않는다).
     */
    static List<InterviewFollowUp> followUps(JsonNode node) {
        List<InterviewFollowUp> result = new ArrayList<>();
        if (node == null || !node.isArray()) {
            return List.of();
        }
        for (JsonNode f : node) {
            if (result.size() == MAX_FOLLOW_UPS) {
                break;
            }
            if (!f.isObject()) {
                continue;
            }
            String question = string(f.get("question"));
            InterviewFollowUp.Intent intent = intent(string(f.get("intent")));
            List<String> points = keyPoints(f.get("keyPoints"));
            if (question == null || intent == null || points.isEmpty()) {
                continue;
            }
            result.add(
                    new InterviewFollowUp(
                            LlmJsonCall.cut(question, MAX_FOLLOW_UP_CHARS),
                            intent,
                            List.copyOf(
                                    points.subList(
                                            0,
                                            Math.min(points.size(), MAX_FOLLOW_UP_KEY_POINTS)))));
        }
        if (result.size() < MIN_FOLLOW_UPS) {
            return List.of();
        }
        result.sort(Comparator.comparing(InterviewFollowUp::intent));
        return List.copyOf(result);
    }

    private static InterviewFollowUp.Intent intent(String value) {
        if (value == null) {
            return null;
        }
        try {
            return InterviewFollowUp.Intent.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static InterviewCategory category(JsonNode node) {
        String value = string(node);
        if (value == null) {
            return null;
        }
        try {
            return InterviewCategory.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** 공백을 다듬은 문자열. 문자열이 아니거나 비었으면 null. */
    public static String string(JsonNode node) {
        if (node == null || !node.isString()) {
            return null;
        }
        String value = node.asString().strip();
        return value.isEmpty() ? null : value;
    }

    private static List<String> keyPoints(JsonNode node) {
        List<String> points = new ArrayList<>();
        if (node == null || !node.isArray()) {
            return points;
        }
        for (JsonNode p : node) {
            String value = string(p);
            if (value != null) {
                points.add(LlmJsonCall.cut(value, MAX_KEY_POINT_CHARS));
                if (points.size() == MAX_KEY_POINTS) {
                    break;
                }
            }
        }
        return List.copyOf(points);
    }

    /** {@code notMineOnly}면 담당 밖 파일({@link InterviewPrompts.Input#notMineFileNos()}) 근거만 남긴다. */
    public static List<InterviewEvidence> evidence(
            JsonNode node, InterviewPrompts.Input input, boolean notMineOnly) {
        List<InterviewEvidence> result = new ArrayList<>();
        if (node == null || !node.isArray()) {
            return result;
        }
        for (JsonNode e : node) {
            InterviewEvidence ev = oneEvidence(e, input, notMineOnly);
            if (ev != null) {
                result.add(ev);
                if (result.size() == MAX_EVIDENCE) {
                    break;
                }
            }
        }
        return List.copyOf(result);
    }

    private static InterviewEvidence oneEvidence(
            JsonNode e, InterviewPrompts.Input input, boolean notMineOnly) {
        if (!e.isObject()) {
            return null;
        }
        JsonNode fileNo = e.get("fileNo");
        if (fileNo == null || !fileNo.isIntegralNumber() || !fileNo.canConvertToInt()) {
            return null;
        }
        if (notMineOnly && !input.notMineFileNos().contains(fileNo.asInt())) {
            return null;
        }
        Integer visible = input.codeLines().get(fileNo.asInt());
        String lines = string(e.get("lines"));
        if (visible == null || lines == null) {
            return null;
        }
        LineRange range = LineRange.parse(lines);
        if (range == null || !range.within(visible)) {
            return null;
        }
        AnalysisFile file = input.orderedFiles().get(fileNo.asInt() - 1);
        return new InterviewEvidence(file.getId(), file.getPath(), range.start(), range.end());
    }

    public static List<Long> conceptIds(JsonNode node, Set<Long> allowed) {
        Set<Long> ids = new LinkedHashSet<>();
        if (node == null || !node.isArray()) {
            return List.of();
        }
        for (JsonNode id : node) {
            if (id.isIntegralNumber() && id.canConvertToLong() && allowed.contains(id.asLong())) {
                ids.add(id.asLong());
                if (ids.size() == MAX_CONCEPTS) {
                    break;
                }
            }
        }
        return List.copyOf(ids);
    }
}
