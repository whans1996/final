package com.vibenote.prompteval;

import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * 판정에 보여 줄 보고서 출력 텍스트 (E-2 spec 6절). 수준 판정({@link LevelJudge})·기준표({@link RubricJudge})·쌍 비교({@link
 * PairwiseJudge})가 같은 함수로 개요·흐름 텍스트를 만든다. 파일은 수준 판정용 {@link #fileText}(F-27b AC11로 v1과 같은 입력)와
 * 기준표·쌍 비교용 {@link #fileTextFull}(v2 새 필드 포함)을 나눈다.
 */
final class EvalTexts {

    static final List<String> LEVELS = List.of("beginner", "junior", "senior");

    /**
     * 판정 단위: 단계({@code overview}·{@code file}·{@code flow}), 앱 단계, key(개요 {@code overview}, 파일 경로,
     * 흐름 {@code METHOD path}).
     */
    record Unit(String stage, LlmStage llmStage, String key) {}

    private EvalTexts() {}

    /** 보고서의 모든 수준에 나오는 단위. 순서는 개요 → 파일 → 흐름이고, 같은 단계 안에서는 수준 순서대로 처음 나온 순서다. */
    static List<Unit> units(JsonNode results) {
        List<Unit> units = new ArrayList<>();
        boolean overview = false;
        Set<String> files = new LinkedHashSet<>();
        Set<String> flows = new LinkedHashSet<>();
        for (String level : LEVELS) {
            JsonNode result = results.path(level);
            overview |= result.path("overview").isObject();
            result.path("files").forEach(f -> files.add(f.path("path").asString()));
            result.path("flows").forEach(f -> flows.add(f.path("endpoint").asString()));
        }
        if (overview) {
            units.add(new Unit("overview", LlmStage.OVERVIEW, "overview"));
        }
        files.forEach(path -> units.add(new Unit("file", LlmStage.FILE, path)));
        flows.forEach(endpoint -> units.add(new Unit("flow", LlmStage.FLOW, endpoint)));
        return units;
    }

    /** 수준 하나의 결과에서 단위의 텍스트 (기준표·쌍 비교용, 파일은 새 필드 포함). 없거나 비었으면 null. */
    static String text(JsonNode levelResult, Unit unit) {
        String text =
                switch (unit.stage()) {
                    case "overview" -> overviewText(levelResult.path("overview"));
                    case "file" ->
                            fileTextFull(find(levelResult.path("files"), "path", unit.key()));
                    default -> flowText(find(levelResult.path("flows"), "endpoint", unit.key()));
                };
        return text == null || text.isBlank() ? null : text;
    }

    static JsonNode find(JsonNode list, String field, String value) {
        for (JsonNode row : list) {
            if (value.equals(row.path(field).asString(null))) {
                return row;
            }
        }
        return null;
    }

    static String overviewText(JsonNode overview) {
        if (!overview.isObject()) {
            return null;
        }
        StringBuilder text = new StringBuilder(overview.path("summary").asString(""));
        for (JsonNode layer : overview.path("layers")) {
            text.append("\n- ")
                    .append(layer.path("layer").asString(""))
                    .append(": ")
                    .append(layer.path("role").asString(""));
        }
        for (JsonNode step : overview.path("readingOrder")) {
            text.append("\n- 읽는 순서 ")
                    .append(step.path("path").asString(""))
                    .append(": ")
                    .append(step.path("reason").asString(""));
        }
        return text.toString();
    }

    /** 수준 판정용 파일 텍스트: 역할 + 설명 (F-27b AC11, v1과 같은 입력). */
    static String fileText(JsonNode file) {
        if (file == null || file.path("explanation").isNull()) {
            return null;
        }
        return file.path("role").asString("") + "\n" + file.path("explanation").asString("");
    }

    /** 기준표·쌍 비교용 파일 텍스트: 역할 + 설명 + (있으면) 왜 이렇게 했나·흔한 오해 (F-27b 새 필드, v1에는 없음). */
    static String fileTextFull(JsonNode file) {
        String text = fileText(file);
        if (text == null) {
            return null;
        }
        StringBuilder full = new StringBuilder(text);
        String why = file.path("whyThisWay").asString("");
        if (!why.isBlank()) {
            full.append("\n왜 이렇게 했나: ").append(why);
        }
        String misconception = file.path("commonMisconception").asString("");
        if (!misconception.isBlank()) {
            full.append("\n흔한 오해: ").append(misconception);
        }
        return full.toString();
    }

    static String flowText(JsonNode flow) {
        if (flow == null || flow.path("summary").isNull() || flow.path("steps").isEmpty()) {
            return null;
        }
        StringBuilder text = new StringBuilder(flow.path("summary").asString(""));
        for (JsonNode step : flow.path("steps")) {
            text.append("\n")
                    .append(step.path("no").asInt())
                    .append(". ")
                    .append(step.path("title").asString(""))
                    .append(": ")
                    .append(step.path("description").asString(""));
        }
        return text.toString();
    }

    /** 수준 하나의 퀴즈 세트 (문항 번호 1부터, 개념, 문항, 보기 0~3, 정답 번호, 해설). 문항이 없으면 null. */
    static String quizText(JsonNode quiz) {
        if (!quiz.isArray() || quiz.isEmpty()) {
            return null;
        }
        StringBuilder text = new StringBuilder();
        int no = 1;
        for (JsonNode q : quiz) {
            text.append("문항 ").append(no++).append('\n');
            text.append("개념: ").append(q.path("conceptName").asString("(없음)")).append('\n');
            text.append("문항: ").append(q.path("question").asString("")).append('\n');
            int i = 0;
            for (JsonNode choice : q.path("choices")) {
                text.append(i++).append(") ").append(choice.asString("")).append('\n');
            }
            text.append("정답: ").append(q.path("answerIndex").asInt(-1)).append('\n');
            text.append("해설: ").append(q.path("explanation").asString("")).append("\n\n");
        }
        return text.toString().strip();
    }
}
