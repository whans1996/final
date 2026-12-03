package com.vibenote.prompteval;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * 지표 D 수준 구분도 (E-1 AC7). 같은 key(개요, 파일 경로, 흐름 {@code METHOD path})의 세 수준 출력을 seed로 섞어 판정 LLM에 어느
 * 수준인지 묻고, 맞힌 출력 수 / 판정한 출력 수를 낸다 (우연 33%). 판정 응답이 형식에 맞지 않으면 한 번 더 묻고, 또 틀리면 그 묶음을 빼고 뺀 수를 센다.
 * 실패마다 key와 응답 앞부분·오류는 {@code details.levelFailures}에만 남긴다 (key가 eval 파일 경로일 수 있어 콘솔에는 쓰지 않는다,
 * #312·E-2 AC10).
 *
 * <p>E-3: 정답 수준 → 판정 수준 혼동 행렬({@code confusion})과 단계별 정확도({@code byStage})를 더하고, 출력별 판정은 {@code
 * details.levelGuesses}에만 남긴다 (AC1). 파일 텍스트는 F-27b AC11대로 {@code role}+{@code explanation}만 쓰고, v2
 * 새 필드를 넣으면 텍스트가 달라지는 파일 묶음만 한 번 더 판정해 별도 지표 {@code full}로 낸다 (AC2·AC3).
 */
final class LevelJudge {

    static final List<String> LEVELS = EvalTexts.LEVELS;
    static final List<String> STAGES = List.of("overview", "file", "flow");
    private static final ObjectMapper JSON = JsonMapper.builder().build();

    /** 판정 묶음 하나: 단계 이름({@link #STAGES}), 수준 → 판정에 보여 줄 설명. */
    private record Group(LlmStage stage, String stageName, String key, Map<String, String> texts) {}

    private final LlmClient client;
    private final long seed;
    private final String template = EvalGrader.resource("judge/level.md");
    private String model;

    LevelJudge(LlmClient client, long seed) {
        this.client = client;
        this.seed = seed;
    }

    Map<String, Object> judge(JsonNode report, Map<String, Object> details) {
        model = null;
        JsonNode results = report.path("results");
        List<Map<String, String>> failures = new ArrayList<>();
        Random random = new Random(seed);
        List<Group> groups = groups(results);
        List<Map<String, String>> answers = new ArrayList<>();
        for (Group group : groups) {
            answers.add(ask(group, random, failures));
        }
        details.put("levelFailures", failures);
        details.put("levelGuesses", guesses(groups, answers));

        // AC2: 새 필드를 넣어 텍스트가 달라지는 파일 묶음만 다시 판정하고 나머지는 위 판정을 그대로 쓴다.
        // 새 필드 묶음은 위 묶음에서 만들어 순서·key가 같다 (기존 텍스트가 비어 빠진 파일은 새 필드가 있어도 빠진다)
        List<Group> fullGroups = withNewFields(results, groups);
        List<Map<String, String>> fullFailures = new ArrayList<>();
        List<Map<String, String>> fullAnswers = new ArrayList<>(answers);
        List<Group> rejudged = new ArrayList<>();
        List<Map<String, String>> rejudgedAnswers = new ArrayList<>();
        Random fullRandom = new Random(seed);
        for (int i = 0; i < fullGroups.size(); i++) {
            Group group = fullGroups.get(i);
            if (!group.texts().equals(groups.get(i).texts())) {
                Map<String, String> answer = ask(group, fullRandom, fullFailures);
                fullAnswers.set(i, answer);
                rejudged.add(group);
                rejudgedAnswers.add(answer);
            }
        }
        details.put("levelFailuresFull", fullFailures);
        details.put("levelGuessesFull", guesses(rejudged, rejudgedAnswers));

        Tally base = Tally.of(groups, answers);
        Tally full = Tally.of(fullGroups, fullAnswers);
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("accuracy", EvalGrader.ratio(base.correct, base.judged));
        d.put("judged", base.judged);
        d.put("excluded", base.excluded);
        d.put("groups", groups.size());
        d.put("judge", model);
        d.put("confusion", base.confusion);
        d.put("byStage", base.byStage());
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("accuracy", EvalGrader.ratio(full.correct, full.judged));
        f.put("judged", full.judged);
        f.put("excluded", full.excluded);
        f.put("calls", rejudged.size());
        d.put("full", f);
        return d;
    }

    /** 묶음 하나를 seed로 섞어 묻는다. 형식이 틀리거나 호출이 실패하면 한 번 더 묻고, 또 실패하면 null. 결과는 정답 수준 → 판정 수준. */
    private Map<String, String> ask(
            Group group, Random random, List<Map<String, String>> failures) {
        List<String> order = new ArrayList<>(LEVELS);
        Collections.shuffle(order, random);
        Map<String, String> ids = new LinkedHashMap<>();
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < order.size(); i++) {
            String id = String.valueOf((char) ('a' + i));
            ids.put(id, order.get(i));
            items.append("### ")
                    .append(id)
                    .append('\n')
                    .append(group.texts().get(order.get(i)).strip())
                    .append("\n\n");
        }
        String prompt = template.replace("{{items}}", items.toString().strip());
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                LlmResponse response = client.complete(new LlmRequest(group.stage(), null, prompt));
                model = model == null ? response.model() : model;
                Map<String, String> answer = parse(response.content(), ids.keySet());
                if (answer != null) {
                    Map<String, String> byLevel = new LinkedHashMap<>();
                    ids.forEach((id, level) -> byLevel.put(level, answer.get(id)));
                    return byLevel;
                }
                failures.add(RubricJudge.failure(group.key(), response.content(), null));
            } catch (RuntimeException e) {
                // 한도 초과·타임아웃도 형식 오류처럼 한 번 더 묻고, 또 실패하면 이 묶음만 뺀다
                failures.add(RubricJudge.failure(group.key(), null, e.getMessage()));
            }
        }
        return null;
    }

    /** 출력별 판정 {@code {key, stage, level, guess}} (판정에서 뺀 묶음 제외). details에만 남긴다. */
    private static List<Map<String, String>> guesses(
            List<Group> groups, List<Map<String, String>> answers) {
        List<Map<String, String>> guesses = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            Map<String, String> answer = answers.get(i);
            if (answer == null) {
                continue;
            }
            for (String level : LEVELS) {
                Map<String, String> guess = new LinkedHashMap<>();
                guess.put("key", groups.get(i).key());
                guess.put("stage", groups.get(i).stageName());
                guess.put("level", level);
                guess.put("guess", answer.get(level));
                guesses.add(guess);
            }
        }
        return guesses;
    }

    /** 판정 결과 집계: 맞힌 수·판정 수·뺀 묶음 수, 혼동 행렬, 단계별 [판정 수, 맞힌 수]. */
    private record Tally(
            int judged,
            int correct,
            int excluded,
            Map<String, Map<String, Integer>> confusion,
            Map<String, int[]> stages) {

        static Tally of(List<Group> groups, List<Map<String, String>> answers) {
            int judged = 0;
            int correct = 0;
            int excluded = 0;
            Map<String, Map<String, Integer>> confusion = new LinkedHashMap<>();
            for (String level : LEVELS) {
                Map<String, Integer> row = new LinkedHashMap<>();
                LEVELS.forEach(guess -> row.put(guess, 0));
                confusion.put(level, row);
            }
            Map<String, int[]> stages = new LinkedHashMap<>();
            STAGES.forEach(stage -> stages.put(stage, new int[2]));
            for (int i = 0; i < groups.size(); i++) {
                Map<String, String> answer = answers.get(i);
                if (answer == null) {
                    excluded++;
                    continue;
                }
                int[] stage = stages.get(groups.get(i).stageName());
                for (String level : LEVELS) {
                    boolean ok = level.equals(answer.get(level));
                    judged++;
                    correct += ok ? 1 : 0;
                    confusion.get(level).merge(answer.get(level), 1, Integer::sum);
                    stage[0]++;
                    stage[1] += ok ? 1 : 0;
                }
            }
            return new Tally(judged, correct, excluded, confusion, stages);
        }

        Map<String, Map<String, Object>> byStage() {
            Map<String, Map<String, Object>> byStage = new LinkedHashMap<>();
            stages.forEach(
                    (stage, counts) -> {
                        Map<String, Object> s = new LinkedHashMap<>();
                        s.put("judged", counts[0]);
                        s.put("correct", counts[1]);
                        s.put("accuracy", EvalGrader.ratio(counts[1], counts[0]));
                        byStage.put(stage, s);
                    });
            return byStage;
        }
    }

    /** 판정 호출 수 (형식 오류로 더 묻는 호출 제외, E-2 AC9). */
    static int calls(JsonNode report) {
        return groups(report.path("results")).size();
    }

    /** 새 필드로 다시 판정할 파일 묶음 수 (E-3 AC7 예상 호출 `수준 판정(새 필드)`). */
    static int fullCalls(JsonNode report) {
        JsonNode results = report.path("results");
        List<Group> groups = groups(results);
        List<Group> fullGroups = withNewFields(results, groups);
        int calls = 0;
        for (int i = 0; i < groups.size(); i++) {
            calls += groups.get(i).texts().equals(fullGroups.get(i).texts()) ? 0 : 1;
        }
        return calls;
    }

    /**
     * 묶음마다 파일 텍스트를 새 필드 포함({@link EvalTexts#fileTextFull})으로 바꾼 묶음 (E-3 AC2). 개요·흐름은 그대로다. {@code
     * groups}에서 만들므로 순서·key가 같다. {@code fileTextFull}은 {@code fileText}가 있으면 비지 않는다.
     */
    private static List<Group> withNewFields(JsonNode results, List<Group> groups) {
        List<Group> full = new ArrayList<>();
        for (Group group : groups) {
            if (group.stage() != LlmStage.FILE) {
                full.add(group);
                continue;
            }
            Map<String, String> texts = new LinkedHashMap<>();
            for (String level : LEVELS) {
                texts.put(
                        level,
                        EvalTexts.fileTextFull(
                                EvalTexts.find(
                                        results.path(level).path("files"), "path", group.key())));
            }
            full.add(new Group(group.stage(), group.stageName(), group.key(), texts));
        }
        return full;
    }

    /** 세 수준이 모두 있는 key만 묶는다. 순서는 개요 → 파일(입문 수준 목록 순) → 흐름. 파일 텍스트는 {@link EvalTexts#fileText}. */
    private static List<Group> groups(JsonNode results) {
        List<Group> groups = new ArrayList<>();
        if (!LEVELS.stream().allMatch(results::has)) {
            return groups;
        }
        add(
                groups,
                LlmStage.OVERVIEW,
                "overview",
                results,
                r -> EvalTexts.overviewText(r.path("overview")));
        for (JsonNode file : results.path("beginner").path("files")) {
            String path = file.path("path").asString();
            add(
                    groups,
                    LlmStage.FILE,
                    path,
                    results,
                    r -> EvalTexts.fileText(EvalTexts.find(r.path("files"), "path", path)));
        }
        for (JsonNode flow : results.path("beginner").path("flows")) {
            String endpoint = flow.path("endpoint").asString();
            add(
                    groups,
                    LlmStage.FLOW,
                    endpoint,
                    results,
                    r -> EvalTexts.flowText(EvalTexts.find(r.path("flows"), "endpoint", endpoint)));
        }
        return groups;
    }

    private static void add(
            List<Group> groups,
            LlmStage stage,
            String key,
            JsonNode results,
            Function<JsonNode, String> text) {
        Map<String, String> texts = new LinkedHashMap<>();
        for (String level : LEVELS) {
            String t = text.apply(results.path(level));
            if (t == null || t.isBlank()) {
                return;
            }
            texts.put(level, t);
        }
        String stageName =
                switch (stage) {
                    case OVERVIEW -> "overview";
                    case FILE -> "file";
                    default -> "flow";
                };
        groups.add(new Group(stage, stageName, key, texts));
    }

    /** 응답 {@code {"items":[{"id","level"}]}}(또는 항목 배열만)이 id마다 한 번, 수준마다 한 번이면 id → 수준. 아니면 null. */
    private static Map<String, String> parse(String content, Set<String> ids) {
        JsonNode root;
        try {
            root = JSON.readTree(stripFence(content));
        } catch (JacksonException e) {
            return null;
        }
        Map<String, String> answer = new LinkedHashMap<>();
        Set<String> levels = new HashSet<>();
        for (JsonNode item : RubricJudge.items(root, "items")) {
            String id = item.path("id").asString("");
            String level = item.path("level").asString("");
            if (!ids.contains(id)
                    || !LEVELS.contains(level)
                    || answer.put(id, level) != null
                    || !levels.add(level)) {
                return null;
            }
        }
        return answer.size() == ids.size() ? answer : null;
    }

    /** 판정 모델이 붙이는 코드 펜스(```json)를 뗀다. */
    static String stripFence(String content) {
        String text = content == null ? "" : content.strip();
        if (text.startsWith("```")) {
            text = text.replaceFirst("^```[a-zA-Z]*\\s*", "").replaceFirst("\\s*```$", "");
        }
        return text;
    }
}
