package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.concept.ConceptCategories;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 단계별 출력 스키마({@code llm-schemas/<stage>.json})가 OpenAI strict 규칙을 지키고, Mock fixture가 그 스키마에 맞는지 본다
 * (F-27 AC7).
 *
 * <p>스키마 검사기는 이 테스트가 쓰는 키워드({@code type}·{@code properties}·{@code required}·{@code
 * additionalProperties}·{@code items}·{@code anyOf}·{@code enum})만 다룬다 (의존성 추가 없음, spec 7절).
 */
class LlmSchemasTest {

    static final JsonMapper JSON = JsonMapper.builder().build();

    /** fixture 위치. Gradle 테스트의 작업 폴더는 backend다. */
    static final List<Path> FIXTURE_DIRS =
            List.of(
                    Path.of("src/main/resources/llm-fixtures"),
                    Path.of("src/test/resources/llm-fixtures"));

    final LlmSchemas schemas = LlmSchemas.load();

    @Test
    void AC7_모든_단계의_스키마가_있다() {
        for (LlmStage stage : LlmStage.values()) {
            assertThat(schemas.of(stage)).as(stage.key()).isNotNull();
            assertThat(schemas.of(stage).path("type").asString()).isEqualTo("object");
        }
    }

    @Test
    void AC7_모든_object_노드가_strict_규칙을_지킨다() {
        for (LlmStage stage : LlmStage.values()) {
            List<String> errors = new ArrayList<>();
            checkStrict(schemas.of(stage), "$", errors);
            assertThat(errors).as(stage.key()).isEmpty();
        }
    }

    /** 공통 fixture({@code <stage>.json})와 수준별 fixture({@code <stage>/<level>.json}, F-27b AC14). */
    static Stream<Path> fixtures() throws IOException {
        List<Path> files = new ArrayList<>();
        for (Path dir : FIXTURE_DIRS) {
            try (Stream<Path> list = Files.walk(dir, 2)) {
                list.filter(p -> p.toString().endsWith(".json")).forEach(files::add);
            }
        }
        return files.stream().sorted();
    }

    /** 공통 fixture는 파일 이름이, 수준별 fixture는 폴더 이름이 단계다. */
    static LlmStage stageOf(Path fixture) {
        Path parent = fixture.getParent();
        String key =
                parent.getFileName().toString().equals("llm-fixtures")
                        ? fixture.getFileName().toString().replace(".json", "")
                        : parent.getFileName().toString();
        return LlmStage.valueOf(key.toUpperCase(Locale.ROOT));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtures")
    void AC7_Mock_fixture가_단계_스키마에_맞는다(Path fixture) throws IOException {
        LlmStage stage = stageOf(fixture);
        String content = Files.readString(fixture, StandardCharsets.UTF_8);

        // Mock은 fixture의 이름(conceptName)을 프롬프트 목록의 id로 바꿔 돌려준다. 파서가 받는 것은 그 결과다
        String output =
                new MockLlmClient(path -> content)
                        .complete(new LlmRequest(stage, null, promptFor(stage, content)))
                        .content();

        List<String> errors = new ArrayList<>();
        validate(schemas.of(stage), JSON.readTree(output), "$", errors);
        assertThat(errors).as(fixture.toString()).isEmpty();
    }

    /** fixture에 나오는 이름이 모두 연결되도록 Mock이 읽는 목록 줄을 만든다. */
    static String promptFor(LlmStage stage, String fixture) {
        List<String> names = new ArrayList<>();
        JSON.readTree(fixture).findValues("conceptName").forEach(n -> names.add(n.asString()));
        StringBuilder prompt = new StringBuilder();
        for (int i = 0; i < Math.max(names.size(), 3); i++) {
            String name = i < names.size() ? names.get(i) : "개념" + i;
            switch (stage) {
                case CONCEPT ->
                        prompt.append(i + 1).append(" | ").append(name).append(" | spring\n");
                case QUIZ -> prompt.append(i + 1).append(" | ").append(name).append('\n');
                case RECOMMEND ->
                        prompt.append(i + 1).append(" | ").append(name).append(" | web\n");
                default -> {}
            }
        }
        return prompt.toString();
    }

    /**
     * OpenAI strict: object마다 {@code additionalProperties:false}, {@code required}가 properties 키
     * 전부.
     */
    static void checkStrict(JsonNode schema, String at, List<String> errors) {
        if (types(schema).contains("object")) {
            if (!schema.path("additionalProperties").isBoolean()
                    || schema.path("additionalProperties").asBoolean()) {
                errors.add(at + ": additionalProperties:false 아님");
            }
            Set<String> keys = new HashSet<>(schema.path("properties").propertyNames());
            Set<String> required = new HashSet<>();
            schema.path("required").forEach(r -> required.add(r.asString()));
            if (keys.isEmpty() || !keys.equals(required)) {
                errors.add(at + ": required " + required + " ≠ properties " + keys);
            }
            for (String key : keys) {
                checkStrict(schema.path("properties").path(key), at + "." + key, errors);
            }
        }
        if (schema.has("items")) {
            checkStrict(schema.get("items"), at + "[]", errors);
        }
        int i = 0;
        for (JsonNode option : schema.path("anyOf")) {
            checkStrict(option, at + "|" + i++, errors);
        }
    }

    /**
     * 값이 스키마에 맞는지 본다. strict 모드는 선택 필드를 null로 채우지만 fixture는 그 전에 만든 것이라 생략할 수 있다. 그래서 null을 허용하는
     * 필드만 생략을 허용한다 (파서가 생략과 null을 같게 다룬다, AC8).
     */
    static void validate(JsonNode schema, JsonNode value, String at, List<String> errors) {
        if (schema.has("anyOf")) {
            for (JsonNode option : schema.get("anyOf")) {
                List<String> sub = new ArrayList<>();
                validate(option, value, at, sub);
                if (sub.isEmpty()) {
                    return;
                }
            }
            errors.add(at + ": anyOf 어느 것에도 맞지 않음");
            return;
        }
        Set<String> types = types(schema);
        String actual = typeOf(value);
        if (!types.contains(actual) && !(actual.equals("integer") && types.contains("number"))) {
            errors.add(at + ": " + types + " 아님 (" + actual + ")");
            return;
        }
        if (schema.has("enum") && actual.equals("string")) {
            Set<String> allowed = new HashSet<>();
            schema.get("enum").forEach(e -> allowed.add(e.asString()));
            if (!allowed.contains(value.asString())) {
                errors.add(at + ": enum 밖의 값 " + value.asString());
            }
        }
        if (actual.equals("object")) {
            JsonNode properties = schema.path("properties");
            for (String key : value.propertyNames()) {
                if (!properties.has(key)) {
                    errors.add(at + ": 스키마에 없는 키 " + key);
                }
            }
            for (JsonNode r : schema.path("required")) {
                String key = r.asString();
                if (!value.has(key) && !nullable(properties.path(key))) {
                    errors.add(at + ": 필수 키 없음 " + key);
                }
            }
            for (String key : properties.propertyNames()) {
                if (value.has(key)) {
                    validate(properties.get(key), value.get(key), at + "." + key, errors);
                }
            }
        } else if (actual.equals("array")) {
            int i = 0;
            for (JsonNode item : value) {
                validate(schema.get("items"), item, at + "[" + i++ + "]", errors);
            }
        }
    }

    static boolean nullable(JsonNode schema) {
        if (types(schema).contains("null")) {
            return true;
        }
        for (JsonNode option : schema.path("anyOf")) {
            if (types(option).contains("null")) {
                return true;
            }
        }
        return false;
    }

    static Set<String> types(JsonNode schema) {
        Set<String> types = new HashSet<>();
        JsonNode type = schema.path("type");
        if (type.isString()) {
            types.add(type.asString());
        } else {
            type.forEach(t -> types.add(t.asString()));
        }
        return types;
    }

    static String typeOf(JsonNode value) {
        if (value.isNull()) {
            return "null";
        }
        if (value.isObject()) {
            return "object";
        }
        if (value.isArray()) {
            return "array";
        }
        if (value.isString()) {
            return "string";
        }
        if (value.isBoolean()) {
            return "boolean";
        }
        return value.isIntegralNumber() ? "integer" : "number";
    }

    @Test
    void F27b_AC14_수준별_fixture_17개가_스키마_순회에_들어간다() throws IOException {
        Path main = FIXTURE_DIRS.get(0);
        List<Path> leveled =
                fixtures().filter(p -> p.startsWith(main) && !p.getParent().equals(main)).toList();

        // WP-6: flow_level 3개가 더해져 12 → 15, WP-5 AC23: flow/failure·failure-empty 2개가 더해져 17
        assertThat(leveled).hasSize(17);
        assertThat(leveled.stream().map(LlmSchemasTest::stageOf).distinct())
                .containsExactlyInAnyOrder(
                        LlmStage.OVERVIEW,
                        LlmStage.FILE,
                        LlmStage.FLOW,
                        LlmStage.QUIZ,
                        LlmStage.FLOW_LEVEL);
    }

    @Test
    void F27b_AC14_같은_단계의_세_수준_fixture는_서로_다르다() throws IOException {
        Path main = FIXTURE_DIRS.get(0);
        for (String stage : List.of("overview", "file", "flow", "quiz", "flow_level")) {
            Set<String> contents = new HashSet<>();
            for (String level : List.of("beginner", "junior", "senior")) {
                contents.add(
                        JSON.readTree(read(main.resolve(stage).resolve(level + ".json")))
                                .toString());
            }
            assertThat(contents).as(stage).hasSize(3);
        }
    }

    @Test
    void F27b_AC14_파일_fixture는_senior_모두에_whyThisWay가_있고_beginner는_비유를_담는다() throws IOException {
        Path file = FIXTURE_DIRS.get(0).resolve("file");
        JsonNode senior = JSON.readTree(read(file.resolve("senior.json"))).path("files");
        JsonNode beginner = JSON.readTree(read(file.resolve("beginner.json"))).path("files");

        assertThat(senior.valueStream())
                .isNotEmpty()
                .allSatisfy(f -> assertThat(f.path("whyThisWay").asString()).isNotBlank());
        // 비유: "~처럼"·"~에 비유하면" 같은 표현 (기준표 beginner "비유 1개 이상")
        assertThat(beginner.valueStream())
                .anySatisfy(
                        f ->
                                assertThat(f.path("explanation").asString())
                                        .containsAnyOf("처럼", "비유"));
    }

    private static String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    /** K-1 AC6(#163): 새 초안의 카테고리·난이도는 enum이고 수준별 요약 3개가 필수다. */
    @Test
    void K1_AC6_concept_스키마의_새_초안은_카테고리_난이도_enum과_수준_요약을_가진다() {
        JsonNode draft =
                schemas.of(LlmStage.CONCEPT)
                        .at("/properties/concepts/items/properties/new/anyOf/0");

        List<String> categories = new ArrayList<>();
        draft.at("/properties/category/enum").forEach(e -> categories.add(e.asString()));
        assertThat(categories).containsExactlyElementsOf(ConceptCategories.ORDERED);
        assertThat(draft.at("/properties/difficulty/enum").valueStream().map(JsonNode::asString))
                .containsExactly("BEGINNER", "JUNIOR", "SENIOR");

        JsonNode levels = draft.at("/properties/levelSummaries");
        assertThat(levels.path("type").asString()).isEqualTo("object");
        assertThat(levels.path("required").valueStream().map(JsonNode::asString))
                .containsExactlyInAnyOrder("beginner", "junior", "senior");
        assertThat(draft.path("required").valueStream().map(JsonNode::asString))
                .contains("levelSummaries");
    }

    /** FR-1c AC27: FR-1 0.3절 예약 단계 6개가 있고, 맨 위 필드가 spec 표와 같다 (다른 묶음이 이 모양을 믿고 쓴다). */
    @Test
    void FR1c_AC27_예약_단계_6개의_맨_위_필드가_spec_0_3절과_같다() {
        assertThat(topFields(LlmStage.QA_COACH))
                .containsExactly("reply", "hint", "askBack", "citations");
        assertThat(
                        schemas.of(LlmStage.QA_COACH)
                                .at("/properties/citations/items/properties/kind/enum")
                                .valueStream()
                                .map(JsonNode::asString))
                .containsExactly("CODE", "CARD", "NCS", "RECORD");
        assertThat(topFields(LlmStage.INTERVIEW_CLAIMS)).containsExactly("claims");
        assertThat(topFields(LlmStage.INTERVIEW_MATCH))
                .containsExactly("verdicts", "why", "tradeoff", "followUp", "consistency");
        assertThat(
                        schemas.of(LlmStage.INTERVIEW_MATCH)
                                .at("/properties/verdicts/items/properties/verdict/enum")
                                .valueStream()
                                .map(JsonNode::asString))
                .containsExactly("SUPPORTED", "NOT_FOUND", "CONTRADICTED");
        assertThat(topFields(LlmStage.CUSTOM_UNIT)).containsExactly("title", "oneLine", "steps");
        assertThat(topFields(LlmStage.COVER_LETTER_QUESTION)).containsExactly("questions");
        assertThat(topFields(LlmStage.NEWS_TAG)).containsExactly("tags");
        assertThat(
                        Stream.of(
                                        LlmStage.QA_COACH,
                                        LlmStage.INTERVIEW_CLAIMS,
                                        LlmStage.INTERVIEW_MATCH,
                                        LlmStage.CUSTOM_UNIT,
                                        LlmStage.COVER_LETTER_QUESTION,
                                        LlmStage.NEWS_TAG)
                                .map(LlmStage::key))
                .containsExactly(
                        "qa_coach",
                        "interview_claims",
                        "interview_match",
                        "custom_unit",
                        "cover_letter_question",
                        "news_tag");
    }

    private List<String> topFields(LlmStage stage) {
        return schemas.of(stage).path("required").valueStream().map(JsonNode::asString).toList();
    }

    @Test
    void K1_AC6_enum_밖의_값은_스키마_검사에서_걸린다() {
        JsonNode schema = JSON.readTree("{\"type\": \"string\", \"enum\": [\"a\"]}");
        List<String> errors = new ArrayList<>();

        validate(schema, JSON.readTree("\"b\""), "$", errors);

        assertThat(errors).hasSize(1);
    }
}
