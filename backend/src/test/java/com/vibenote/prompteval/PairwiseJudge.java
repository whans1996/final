package com.vibenote.prompteval;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * v1(기준선)·v2 블라인드 쌍 비교 (E-2 AC4~AC6). 비교 단위는 (단계 key, 수준)이고 퀴즈는 수준마다 세트 하나다. key마다(퀴즈는 수준마다) 한 호출에
 * 그 key의 수준별 쌍을 seed로 정한 A/B 순서로 묻고, 두 번째 호출은 모든 쌍의 순서를 뒤집어 묻는다. 두 번 모두 같은 버전이면 그 버전 승, 한 번이라도
 * tie거나 엇갈리면 무승부다. 판정 프롬프트에는 버전·모델·보고서 이름이 들어가지 않는다 (AC6).
 */
final class PairwiseJudge {

    static final String NO_BASELINE = "기준선 없음";
    static final List<String> STAGES = List.of("overview", "file", "flow", "quiz");
    private static final ObjectMapper JSON = JsonMapper.builder().build();
    private static final Set<String> WINNERS = Set.of("A", "B", "tie");

    /** 쌍 하나: 수준, 두 버전 텍스트. */
    private record Pair(String level, String v2, String v1) {}

    /** 한 호출에 묻는 묶음: 단계, 앱 단계, 단위 설명, details key, 쌍 목록. */
    private record Call(
            String stage, LlmStage llmStage, String unit, String key, List<Pair> pairs) {}

    private final LlmClient client;
    private final long seed;
    private final List<Map<String, String>> failures = new ArrayList<>();
    private final String template = EvalGrader.resource("judge/pairwise.md");

    PairwiseJudge(LlmClient client, long seed) {
        this.client = client;
        this.seed = seed;
    }

    /**
     * v2 보고서와 같은 {@code fixture}·{@code provider}·{@code stage}의 v1 보고서. 여럿이면 돌린 수준이 가장 많은 것, 같으면
     * 목록(파일 이름순)에서 마지막 것 (요약의 중복 제거 규칙과 같다). 단계가 다르면(예: 개요만 다시 돌린 보고서) 단위가 거의 맞지 않아 고르지 않는다 (12-02
     * 리뷰). 없으면 null.
     */
    static JsonNode baseline(JsonNode report, List<JsonNode> candidates) {
        JsonNode picked = null;
        for (JsonNode c : candidates) {
            boolean same =
                    List.of("fixture", "provider", "stage").stream()
                            .allMatch(
                                    f ->
                                            report.path(f)
                                                    .asString("")
                                                    .equals(c.path(f).asString("")));
            if (!same) {
                continue;
            }
            if (picked == null || levels(c) >= levels(picked)) {
                picked = c;
            }
        }
        return picked;
    }

    private static int levels(JsonNode report) {
        return report.path("levels").isArray()
                ? report.path("levels").size()
                : report.path("results").size();
    }

    /** 쌍 비교 호출 수: 비교할 쌍이 있는 묶음 × 2 (형식 오류로 더 묻는 호출 제외, AC9). */
    static int calls(JsonNode v2, JsonNode v1) {
        return 2 * calls(v2, v1, new ArrayList<>()).size();
    }

    /**
     * @return {@code pairwise}: {@code v2Wins}·{@code v1Wins}·{@code ties}·{@code
     *     inconsistent}·{@code judged}·{@code excluded}·{@code unmatched}·{@code winRate}와 단계별
     *     {@code byStage}. 단위별 결과는 {@code details.pairwise}("단계 key" → 수준 →
     *     v2·v1·tie·inconsistent), 한쪽에만 있는 단위는 {@code details.pairwiseUnmatched}에 남긴다
     */
    Map<String, Object> judge(JsonNode v2, JsonNode v1, Map<String, Object> details) {
        List<String> unmatched = new ArrayList<>();
        List<Call> calls = calls(v2, v1, unmatched);
        Random random = new Random(seed);
        Map<String, int[]> byStage = new LinkedHashMap<>();
        STAGES.forEach(s -> byStage.put(s, new int[4]));
        int excluded = 0;
        Map<String, Map<String, String>> perUnit = new LinkedHashMap<>();
        for (Call call : calls) {
            // A가 v2인지: 쌍마다 seed로 정하고 두 번째 호출은 모두 뒤집는다
            List<Boolean> v2First = new ArrayList<>();
            call.pairs().forEach(p -> v2First.add(random.nextBoolean()));
            List<String> first = ask(call, v2First);
            List<String> second =
                    first == null ? null : ask(call, v2First.stream().map(b -> !b).toList());
            if (second == null) {
                excluded += call.pairs().size();
                continue;
            }
            int[] counts = byStage.get(call.stage());
            Map<String, String> outcomes = new LinkedHashMap<>();
            for (int i = 0; i < call.pairs().size(); i++) {
                String a = version(first.get(i), v2First.get(i));
                String b = version(second.get(i), !v2First.get(i));
                String outcome;
                if (a.equals("tie") || b.equals("tie")) {
                    outcome = "tie";
                    counts[2]++;
                } else if (!a.equals(b)) {
                    outcome = "inconsistent";
                    counts[2]++;
                    counts[3]++;
                } else {
                    outcome = a;
                    counts[a.equals("v2") ? 0 : 1]++;
                }
                outcomes.put(call.pairs().get(i).level(), outcome);
            }
            perUnit.put(call.key(), outcomes);
        }
        details.put("pairwise", perUnit);
        details.put("pairwiseUnmatched", unmatched);
        details.put("pairwiseFailures", failures);

        int[] total = new int[4];
        Map<String, Object> stages = new LinkedHashMap<>();
        byStage.forEach(
                (stage, c) -> {
                    for (int i = 0; i < 4; i++) {
                        total[i] += c[i];
                    }
                    stages.put(stage, counts(c));
                });
        Map<String, Object> pairwise = counts(total);
        pairwise.put("excluded", excluded);
        pairwise.put("unmatched", unmatched.size());
        // 요약 순서: 개수 → 승률 → 단계별
        Object winRate = pairwise.remove("winRate");
        pairwise.put("winRate", winRate);
        pairwise.put("byStage", stages);
        return pairwise;
    }

    /** {v2 승, v1 승, 무승부, 엇갈림} → 개수·판정 수·승률. */
    private static Map<String, Object> counts(int[] c) {
        Map<String, Object> m = new LinkedHashMap<>();
        int judged = c[0] + c[1] + c[2];
        m.put("v2Wins", c[0]);
        m.put("v1Wins", c[1]);
        m.put("ties", c[2]);
        m.put("inconsistent", c[3]);
        m.put("judged", judged);
        m.put("winRate", judged == 0 ? null : RubricJudge.round((c[0] + 0.5 * c[2]) / judged));
        return m;
    }

    /** 판정(A·B·tie)을 버전(v2·v1·tie)으로. */
    private static String version(String winner, boolean v2First) {
        if (winner.equals("tie")) {
            return "tie";
        }
        return winner.equals("A") == v2First ? "v2" : "v1";
    }

    /** 비교할 묶음. 양쪽 모두 텍스트가 있는 (단위, 수준)만 쌍이 되고, 한쪽에만 있으면 {@code unmatched}에 넣는다. */
    private static List<Call> calls(JsonNode v2, JsonNode v1, List<String> unmatched) {
        JsonNode r2 = v2.path("results");
        JsonNode r1 = v1.path("results");
        Set<EvalTexts.Unit> units = new LinkedHashSet<>(EvalTexts.units(r2));
        units.addAll(EvalTexts.units(r1));
        List<Call> calls = new ArrayList<>();
        for (EvalTexts.Unit unit : units) {
            String key = unit.stage() + " " + unit.key();
            List<Pair> pairs = new ArrayList<>();
            for (String level : EvalTexts.LEVELS) {
                String t2 = r2.has(level) ? EvalTexts.text(r2.path(level), unit) : null;
                String t1 = r1.has(level) ? EvalTexts.text(r1.path(level), unit) : null;
                pair(pairs, unmatched, key, level, t2, t1);
            }
            if (!pairs.isEmpty()) {
                calls.add(
                        new Call(
                                unit.stage(),
                                unit.llmStage(),
                                RubricJudge.describe(unit),
                                key,
                                pairs));
            }
        }
        for (String level : EvalTexts.LEVELS) {
            List<Pair> pairs = new ArrayList<>();
            pair(
                    pairs,
                    unmatched,
                    "quiz",
                    level,
                    EvalTexts.quizText(r2.path(level).path("quiz")),
                    EvalTexts.quizText(r1.path(level).path("quiz")));
            if (!pairs.isEmpty()) {
                calls.add(new Call("quiz", LlmStage.QUIZ, "퀴즈 세트", "quiz " + level, pairs));
            }
        }
        return calls;
    }

    private static void pair(
            List<Pair> pairs,
            List<String> unmatched,
            String key,
            String level,
            String v2,
            String v1) {
        if (v2 != null && v1 != null) {
            pairs.add(new Pair(level, v2, v1));
        } else if (v2 != null || v1 != null) {
            unmatched.add(key + " " + level);
        }
    }

    /** 한 순서로 묻는다. 형식이 틀리거나 호출이 실패하면 한 번 더 묻고, 두 번 다 실패하면 null. */
    private List<String> ask(Call call, List<Boolean> v2First) {
        StringBuilder items = new StringBuilder();
        Set<String> ids = new LinkedHashSet<>();
        for (int i = 0; i < call.pairs().size(); i++) {
            Pair pair = call.pairs().get(i);
            ids.add(pair.level());
            String a = v2First.get(i) ? pair.v2() : pair.v1();
            String b = v2First.get(i) ? pair.v1() : pair.v2();
            items.append("### ")
                    .append(pair.level())
                    .append("\nA:\n")
                    .append(a.strip())
                    .append("\n\nB:\n")
                    .append(b.strip())
                    .append("\n\n");
        }
        String prompt =
                template.replace("{{unit}}", call.unit())
                        .replace("{{pairs}}", items.toString().strip());
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                String content =
                        client.complete(new LlmRequest(call.llmStage(), null, prompt)).content();
                List<String> winners = parse(content, ids);
                if (winners != null) {
                    return winners;
                }
                failures.add(RubricJudge.failure(call.key(), content, null));
            } catch (RuntimeException e) {
                // 응답·key는 details.pairwiseFailures에만 남긴다 (AC10)
                failures.add(RubricJudge.failure(call.key(), null, e.getMessage()));
            }
        }
        return null;
    }

    /**
     * {@code {"pairs":[{"id","winner"}]}}: id마다 한 번, winner A·B·tie. id 순서의 winner 목록. 아니면 null.
     */
    private static List<String> parse(String content, Set<String> ids) {
        JsonNode root;
        try {
            root = JSON.readTree(LevelJudge.stripFence(content));
        } catch (JacksonException e) {
            return null;
        }
        Map<String, String> winners = new LinkedHashMap<>();
        for (JsonNode item : RubricJudge.items(root, "pairs")) {
            String id = item.path("id").asString("");
            String winner = item.path("winner").asString("");
            if (!ids.contains(id) || !WINNERS.contains(winner) || winners.put(id, winner) != null) {
                return null;
            }
        }
        if (winners.size() != ids.size()) {
            return null;
        }
        return ids.stream().map(winners::get).toList();
    }
}
