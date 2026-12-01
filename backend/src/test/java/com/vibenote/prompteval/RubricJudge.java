package com.vibenote.prompteval;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * 지표 D·E 기준표 (E-2 AC1~AC3). D는 key(개요, 파일 경로, 흐름 {@code METHOD path})마다 한 번 그 key의 수준별 출력을 의도한
 * 수준(id)과 함께 보내 출력마다 "의도한 수준 기준표에 맞는 정도" 1~5점을 받는다. E는 수준마다 한 번 퀴즈 세트를 보내 문항마다 코드 근거·오답 보기·해설 1~5점을
 * 받는다. 형식이 틀리거나 호출이 실패하면 한 번 더 묻고, 또 실패하면 그 묶음을 빼고 뺀 출력·문항 수를 센다. key·수준별 점수는 {@code details}에만 남긴다
 * (AC10).
 */
final class RubricJudge {

    static final List<String> STAGES = List.of("overview", "file", "flow");
    static final List<String> CRITERIA = List.of("grounding", "distractors", "explanation");
    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private final LlmClient client;
    private final List<Map<String, String>> failures = new ArrayList<>();
    private final String levelTemplate = EvalGrader.resource("judge/rubric-level.md");
    private final String quizTemplate = EvalGrader.resource("judge/rubric-quiz.md");

    RubricJudge(LlmClient client) {
        this.client = client;
    }

    /** D 기준표 호출 수: 텍스트가 하나라도 있는 key 수 (형식 오류로 더 묻는 호출 제외, AC9). */
    static int levelCalls(JsonNode report) {
        JsonNode results = report.path("results");
        return (int)
                EvalTexts.units(results).stream().filter(u -> !texts(results, u).isEmpty()).count();
    }

    /** E 기준표 호출 수: 퀴즈 문항이 있는 수준 수. */
    static int quizCalls(JsonNode report) {
        JsonNode results = report.path("results");
        return (int)
                EvalTexts.LEVELS.stream()
                        .filter(l -> EvalTexts.quizText(results.path(l).path("quiz")) != null)
                        .count();
    }

    /**
     * @return {@code D.rubric}: {@code mean}·{@code byLevel}·{@code byStage}·{@code scored}·{@code
     *     excluded}. 점수는 {@code details.levelRubric}(key → 수준 → 점수)에 남긴다
     */
    Map<String, Object> levels(JsonNode report, Map<String, Object> details) {
        JsonNode results = report.path("results");
        Map<String, List<Integer>> byLevel = new LinkedHashMap<>();
        Map<String, List<Integer>> byStage = new LinkedHashMap<>();
        Map<String, Map<String, Integer>> perKey = new LinkedHashMap<>();
        int excluded = 0;
        for (EvalTexts.Unit unit : EvalTexts.units(results)) {
            Map<String, String> texts = texts(results, unit);
            if (texts.isEmpty()) {
                continue;
            }
            StringBuilder items = new StringBuilder();
            texts.forEach(
                    (level, text) ->
                            items.append("### ")
                                    .append(level)
                                    .append('\n')
                                    .append(text.strip())
                                    .append("\n\n"));
            String prompt =
                    levelTemplate
                            .replace("{{unit}}", describe(unit))
                            .replace("{{items}}", items.toString().strip());
            Map<String, Integer> scores =
                    ask(unit.llmStage(), prompt, c -> parseLevels(c, texts.keySet()), unit.key());
            if (scores == null) {
                excluded += texts.size();
                continue;
            }
            perKey.put(unit.key(), scores);
            scores.forEach(
                    (level, score) -> {
                        byLevel.computeIfAbsent(level, k -> new ArrayList<>()).add(score);
                        byStage.computeIfAbsent(unit.stage(), k -> new ArrayList<>()).add(score);
                    });
        }
        details.put("levelRubric", perKey);
        details.put("rubricFailures", failures);

        List<Integer> all = byLevel.values().stream().flatMap(List::stream).toList();
        Map<String, Object> rubric = new LinkedHashMap<>();
        rubric.put("mean", mean(all));
        Map<String, Object> levels = new LinkedHashMap<>();
        EvalTexts.LEVELS.forEach(l -> levels.put(l, mean(byLevel.get(l))));
        rubric.put("byLevel", levels);
        Map<String, Object> stages = new LinkedHashMap<>();
        STAGES.forEach(s -> stages.put(s, mean(byStage.get(s))));
        rubric.put("byStage", stages);
        rubric.put("scored", all.size());
        rubric.put("excluded", excluded);
        return rubric;
    }

    /**
     * @return {@code E.rubric}: 세 기준 평균·{@code mean}(세 기준 평균의 평균)·{@code questions}·{@code
     *     excluded}. 문항별 점수는 {@code details.quizRubric}(수준 → 문항 목록)에 남긴다
     */
    Map<String, Object> quiz(JsonNode report, Map<String, Object> details) {
        JsonNode results = report.path("results");
        Map<String, List<Integer>> byCriterion = new LinkedHashMap<>();
        CRITERIA.forEach(c -> byCriterion.put(c, new ArrayList<>()));
        Map<String, List<Map<String, Integer>>> perLevel = new LinkedHashMap<>();
        int questions = 0;
        int excluded = 0;
        for (String level : EvalTexts.LEVELS) {
            JsonNode quiz = results.path(level).path("quiz");
            String set = EvalTexts.quizText(quiz);
            if (set == null) {
                continue;
            }
            String prompt = quizTemplate.replace("{{level}}", level).replace("{{quiz}}", set);
            List<Map<String, Integer>> scores =
                    ask(LlmStage.QUIZ, prompt, c -> parseQuiz(c, quiz.size()), "quiz " + level);
            if (scores == null) {
                excluded += quiz.size();
                continue;
            }
            perLevel.put(level, scores);
            questions += scores.size();
            for (Map<String, Integer> q : scores) {
                CRITERIA.forEach(c -> byCriterion.get(c).add(q.get(c)));
            }
        }
        details.put("quizRubric", perLevel);
        details.put("rubricFailures", failures);

        Map<String, Object> rubric = new LinkedHashMap<>();
        List<Double> means = new ArrayList<>();
        for (String c : CRITERIA) {
            Double m = mean(byCriterion.get(c));
            rubric.put(c, m);
            if (m != null) {
                means.add(m);
            }
        }
        rubric.put(
                "mean",
                means.isEmpty()
                        ? null
                        : round(
                                means.stream()
                                        .mapToDouble(Double::doubleValue)
                                        .average()
                                        .orElse(0)));
        rubric.put("questions", questions);
        rubric.put("excluded", excluded);
        return rubric;
    }

    /** 단위의 수준별 텍스트 (비어 있지 않은 것만, 수준 순서). */
    private static Map<String, String> texts(JsonNode results, EvalTexts.Unit unit) {
        Map<String, String> texts = new LinkedHashMap<>();
        for (String level : EvalTexts.LEVELS) {
            if (results.has(level)) {
                String text = EvalTexts.text(results.path(level), unit);
                if (text != null) {
                    texts.put(level, text);
                }
            }
        }
        return texts;
    }

    /** 판정 프롬프트에 쓰는 단위 설명 (쌍 비교와 같다). */
    static String describe(EvalTexts.Unit unit) {
        return switch (unit.stage()) {
            case "overview" -> "프로젝트 개요";
            case "file" -> "파일 " + unit.key();
            default -> "API 흐름 " + unit.key();
        };
    }

    /**
     * 형식이 틀리거나 호출이 실패하면 한 번 더 묻는다. 두 번 다 실패하면 null. 실패마다 응답 앞부분이나 오류를 {@code
     * details.rubricFailures}에 남긴다 (응답에 key가 섞일 수 있어 콘솔에는 쓰지 않는다, AC10).
     */
    private <T> T ask(LlmStage stage, String prompt, Function<String, T> parse, String what) {
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                String content = client.complete(new LlmRequest(stage, null, prompt)).content();
                T parsed = parse.apply(content);
                if (parsed != null) {
                    return parsed;
                }
                failures.add(failure(what, content, null));
            } catch (RuntimeException e) {
                // 한도 초과·타임아웃도 형식 오류처럼 한 번 더 묻고, 또 실패하면 이 묶음만 뺀다
                failures.add(failure(what, null, e.getMessage()));
            }
        }
        return null;
    }

    /** 판정 실패 기록 하나: key, 응답 앞 300자 또는 오류 메시지. */
    static Map<String, String> failure(String key, String response, String error) {
        Map<String, String> failure = new LinkedHashMap<>();
        failure.put("key", key);
        if (response != null) {
            failure.put(
                    "response", response.length() > 300 ? response.substring(0, 300) : response);
        }
        if (error != null) {
            failure.put("error", error);
        }
        return failure;
    }

    /** {@code {"items":[{"id","score"}]}}: id마다 한 번, 점수 1~5 정수. 아니면 null. */
    private static Map<String, Integer> parseLevels(String content, Set<String> ids) {
        JsonNode root = read(content);
        if (root == null) {
            return null;
        }
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (JsonNode item : items(root, "items")) {
            String id = item.path("id").asString("");
            Integer score = score(item.path("score"));
            if (!ids.contains(id) || score == null || scores.put(id, score) != null) {
                return null;
            }
        }
        if (scores.size() != ids.size()) {
            return null;
        }
        // 수준 순서로 남긴다
        Map<String, Integer> ordered = new LinkedHashMap<>();
        ids.forEach(id -> ordered.put(id, scores.get(id)));
        return ordered;
    }

    /**
     * {@code {"items":[{"no","grounding","distractors","explanation"}]}}: 1~{@code count}번 한 번씩, 세
     * 점수 1~5 정수.
     */
    private static List<Map<String, Integer>> parseQuiz(String content, int count) {
        JsonNode root = read(content);
        if (root == null) {
            return null;
        }
        Map<Integer, Map<String, Integer>> byNo = new LinkedHashMap<>();
        for (JsonNode item : items(root, "items")) {
            JsonNode no = item.path("no");
            if (!no.isInt() || no.asInt() < 1 || no.asInt() > count) {
                return null;
            }
            Map<String, Integer> q = new LinkedHashMap<>();
            q.put("no", no.asInt());
            for (String c : CRITERIA) {
                Integer score = score(item.path(c));
                if (score == null) {
                    return null;
                }
                q.put(c, score);
            }
            if (byNo.put(no.asInt(), q) != null) {
                return null;
            }
        }
        if (byNo.size() != count) {
            return null;
        }
        List<Map<String, Integer>> scores = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            scores.add(byNo.get(i));
        }
        return scores;
    }

    /**
     * 응답의 항목 목록: {@code {"<field>":[...]}}의 배열. 판정 모델이 객체 없이 항목 배열만 내도 같은 항목으로 읽는다 (12-02 dev 실호출에서
     * gemini-3.5-flash-lite가 그렇게 답했다). 항목 하나하나의 형식 검사는 그대로다.
     */
    static JsonNode items(JsonNode root, String field) {
        return root.isArray() ? root : root.path(field);
    }

    private static JsonNode read(String content) {
        try {
            return JSON.readTree(LevelJudge.stripFence(content));
        } catch (JacksonException e) {
            return null;
        }
    }

    /** 1~5 정수면 그 값, 아니면 null (4.5·"4"·0·6은 형식 오류). */
    private static Integer score(JsonNode node) {
        return node.isInt() && node.asInt() >= 1 && node.asInt() <= 5 ? node.asInt() : null;
    }

    /** 평균 (소수 넷째 자리). 비었으면 null. */
    static Double mean(List<Integer> scores) {
        if (scores == null || scores.isEmpty()) {
            return null;
        }
        return round(scores.stream().mapToInt(Integer::intValue).average().orElse(0));
    }

    static Double round(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
