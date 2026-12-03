package com.vibenote.prompteval;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * 지표 B 금지 사실 (E-1 AC6, 11-26 변경). DS-04 {@code forbidden[]}은 "~라고 설명하면 틀림 (근거)" 꼴 문장이라 부분 일치로 셀 수
 * 없다. 수준마다 그 수준 출력 텍스트(경로·메타 제외)와 금지 문장 목록을 판정 모델에 주고 출력이 실제로 한 틀린 주장의 번호를 받는다. 문장마다 따로 부르지 않고 수준마다
 * 한 번 부른다 (호출 수 절약). 형식이 틀리면 한 번 더 묻고, 또 틀리면 그 수준을 빼고 뺀 수를 센다.
 *
 * <p>E-3 AC4·AC5: 출력 텍스트를 단계 절({@code [overview]}, 파일마다 {@code [file]}, 흐름마다 {@code [flow]}, {@code
 * [concept]}, {@code [quiz]}, 나머지 {@code [other]})로 나눠 보내고 주장마다 그 절의 단계를 받는다. 번호만 오면 {@code
 * unknown}으로 센다.
 */
final class ForbiddenJudge {

    /** 판정 응답의 단계 이름. 절 머리와 같다. */
    static final List<String> STAGES =
            List.of("overview", "file", "flow", "concept", "quiz", "other");

    /** {@code B.forbiddenByStage}의 열: 단계 + 번호만 온 주장. */
    static final List<String> BY_STAGE =
            List.of("overview", "file", "flow", "concept", "quiz", "other", "unknown");

    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private final LlmClient client;
    private final String template = EvalGrader.resource("judge/forbidden.md");

    ForbiddenJudge(LlmClient client) {
        this.client = client;
    }

    /**
     * @return {@code forbiddenHits}(주장한 문장 수 합)·{@code forbiddenChecked}(판정한 수준 × 문장 수)·{@code
     *     forbiddenExcluded}(뺀 수준 수). 주장한 문장은 {@code details.forbiddenHits}에만, 판정 실패는 {@code
     *     details.forbiddenFailures}에만 남긴다
     */
    Map<String, Object> judge(JsonNode report, JsonNode label, Map<String, Object> details) {
        List<String> claims = new ArrayList<>();
        label.path("forbidden")
                .forEach(
                        c -> {
                            if (!c.asString("").isBlank()) {
                                claims.add(c.asString().strip());
                            }
                        });
        StringBuilder numbered = new StringBuilder();
        for (int i = 0; i < claims.size(); i++) {
            numbered.append(i + 1).append(". ").append(claims.get(i)).append('\n');
        }

        int hits = 0;
        int checked = 0;
        int excluded = 0;
        Map<String, Integer> byStage = new LinkedHashMap<>();
        BY_STAGE.forEach(stage -> byStage.put(stage, 0));
        List<Map<String, Object>> found = new ArrayList<>();
        List<Map<String, String>> failures = new ArrayList<>();
        if (!claims.isEmpty()) {
            for (Map.Entry<String, JsonNode> level : report.path("results").properties()) {
                List<Section> sections = sections(level.getValue());
                String prompt =
                        template.replace("{{output}}", join(sections).strip())
                                .replace("{{claims}}", numbered.toString().strip());
                Set<String> present = new HashSet<>();
                sections.forEach(section -> present.add(section.stage()));
                Map<Integer, List<String>> made =
                        ask(prompt, claims.size(), present, level.getKey(), failures);
                if (made == null) {
                    excluded++;
                    continue;
                }
                checked += claims.size();
                hits += made.size();
                made.forEach(
                        (no, stages) -> {
                            stages.forEach(stage -> byStage.merge(stage, 1, Integer::sum));
                            Map<String, Object> hit = new LinkedHashMap<>();
                            hit.put("level", level.getKey());
                            hit.put("no", no);
                            hit.put("stages", stages);
                            hit.put("claim", claims.get(no - 1));
                            found.add(hit);
                        });
            }
        }
        details.put("forbiddenHits", found);
        details.put("forbiddenFailures", failures);

        Map<String, Object> b = new LinkedHashMap<>();
        b.put("forbiddenHits", hits);
        b.put("forbiddenChecked", checked);
        b.put("forbiddenExcluded", excluded);
        b.put("forbiddenByStage", byStage);
        return b;
    }

    /**
     * 수준 하나의 출력을 단계 절로 나눈 판정 입력 (E-3 AC4). 절 머리는 단계 이름만 쓰고(경로·endpoint 없음), 절 본문은 {@link
     * EvalGrader#outputText}와 같은 규칙으로 모은다. 그래서 절 머리를 빼면 지금 판정 입력과 같은 문장들이다. 텍스트가 없는 절은 넣지 않는다.
     */
    static String sectionedText(JsonNode levelResult) {
        return join(sections(levelResult));
    }

    /** 판정 입력의 절 하나: 단계 이름과 본문. */
    private record Section(String stage, String text) {}

    private static List<Section> sections(JsonNode levelResult) {
        List<Section> sections = new ArrayList<>();
        for (Map.Entry<String, JsonNode> e : levelResult.properties()) {
            if (EvalGrader.NOT_TEXT.contains(e.getKey())) {
                continue;
            }
            switch (e.getKey()) {
                case "overview" -> section(sections, "overview", e.getValue());
                case "files" -> e.getValue().forEach(file -> section(sections, "file", file));
                case "flows" -> e.getValue().forEach(flow -> section(sections, "flow", flow));
                case "concepts" -> section(sections, "concept", e.getValue());
                case "quiz" -> section(sections, "quiz", e.getValue());
                default -> section(sections, "other", e.getValue());
            }
        }
        return sections;
    }

    private static String join(List<Section> sections) {
        List<String> parts = new ArrayList<>();
        sections.forEach(section -> parts.add("[" + section.stage() + "]\n" + section.text()));
        return String.join("\n", parts);
    }

    private static void section(List<Section> sections, String stage, JsonNode node) {
        String text = EvalGrader.outputText(node);
        if (!text.isBlank()) {
            sections.add(new Section(stage, text));
        }
    }

    /** 판정 호출 수: 금지 문장이 있으면 수준마다 한 번 (형식 오류 재질문 제외, E-2 AC9). */
    static int calls(JsonNode report, JsonNode label) {
        boolean any = false;
        for (JsonNode c : label.path("forbidden")) {
            any |= !c.asString("").isBlank();
        }
        return any ? report.path("results").size() : 0;
    }

    /**
     * 형식이 틀리거나 호출이 실패하면 한 번 더 묻는다. 두 번 다 실패하면 null. 실패마다 수준과 응답 앞부분·오류를 {@code failures}에 남긴다 (콘솔에는
     * 쓰지 않는다, #312).
     */
    private Map<Integer, List<String>> ask(
            String prompt,
            int claims,
            Set<String> present,
            String level,
            List<Map<String, String>> failures) {
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                String content =
                        client.complete(new LlmRequest(LlmStage.OVERVIEW, null, prompt)).content();
                Map<Integer, List<String>> made = parse(content, claims, present);
                if (made != null) {
                    return made;
                }
                failures.add(RubricJudge.failure(level, content, null));
            } catch (RuntimeException e) {
                failures.add(RubricJudge.failure(level, null, e.getMessage()));
            }
        }
        return null;
    }

    /**
     * {@code {"made":[{"no":1,"stages":["file"]}]}}(또는 항목 배열만): 1~{@code claims}의 서로 다른 번호 → 단계 목록.
     * 항목이 번호만이면 단계는 {@code unknown}이다 (E-3 AC5, 이전 형식). 단계가 비었거나 그 수준 판정 입력에 없는 절 이름이거나 번호가 겹치거나 범위
     * 밖이면 null.
     */
    private static Map<Integer, List<String>> parse(
            String content, int claims, Set<String> present) {
        JsonNode root;
        try {
            root = JSON.readTree(LevelJudge.stripFence(content));
        } catch (JacksonException e) {
            return null;
        }
        JsonNode list = RubricJudge.items(root, "made");
        if (!list.isArray()) {
            return null;
        }
        Map<Integer, List<String>> made = new LinkedHashMap<>();
        for (JsonNode item : list) {
            JsonNode no = item.isObject() ? item.path("no") : item;
            List<String> stages =
                    item.isObject() ? stages(item.path("stages"), present) : List.of("unknown");
            if (!no.isInt()
                    || no.asInt() < 1
                    || no.asInt() > claims
                    || stages == null
                    || made.put(no.asInt(), stages) != null) {
                return null;
            }
        }
        return made;
    }

    /** 판정 입력에 있는 절({@code present}, {@link #STAGES} 중)의 서로 다른 이름 1개 이상. 아니면 null. */
    private static List<String> stages(JsonNode node, Set<String> present) {
        if (!node.isArray() || node.isEmpty()) {
            return null;
        }
        List<String> stages = new ArrayList<>();
        for (JsonNode stage : node) {
            String name = stage.asString("");
            if (!present.contains(name) || stages.contains(name)) {
                return null;
            }
            stages.add(name);
        }
        return stages;
    }
}
