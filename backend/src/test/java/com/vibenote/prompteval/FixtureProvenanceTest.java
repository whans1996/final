package com.vibenote.prompteval;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * AX-1 AC46: AX-1이 더한 단계(digest·module·route·concept_expand·file_self_explain)의 프롬프트·mock
 * fixture·출력 스키마(태그 목록)는 dev 데이터와 저장소 자신으로만 만든다. 출처 목록({@code
 * prompt-eval/fixture-provenance.json})이 단계마다 있고 dev(또는 self)인지, 파일 안에 eval 저장소 이름이 들어가지 않았는지 본다.
 */
class FixtureProvenanceTest {

    static final List<String> AX_STAGES =
            List.of(
                    "digest",
                    "module",
                    "route",
                    "concept_expand",
                    "file_self_explain",
                    "flow_unit",
                    "flow_self_explain",
                    // FR-1 0.3절 예약 단계 (FR-1c AC27)
                    "qa_coach",
                    "interview_claims",
                    "interview_match",
                    "custom_unit",
                    "cover_letter_question",
                    "news_tag");

    private static final ObjectMapper JSON = JsonMapper.builder().build();
    private static final Path MAIN = Path.of("src/main/resources");
    private static final Path PROVENANCE =
            Path.of("src/test/resources/prompt-eval/fixture-provenance.json");

    @Test
    void AC46_새_단계마다_출처가_있고_dev나_저장소_자신이다() {
        JsonNode stages = JSON.readTree(PROVENANCE.toFile()).path("stages");
        for (String stage : AX_STAGES) {
            JsonNode entry = stages.path(stage);
            assertThat(entry.isObject()).as(stage + " 출처 항목").isTrue();
            String source = entry.path("source").asString("");
            if (!"self".equals(source)) {
                assertThat(EvalFixturesTest.splitOf(source))
                        .as(stage + "의 출처 " + source)
                        .isEqualTo("dev");
            }
            assertThat(entry.path("note").asString("")).as(stage + " 출처 설명").isNotBlank();
        }
    }

    @Test
    void AC46_새_단계_프롬프트_fixture_스키마에_eval_저장소_이름이_없다() throws IOException {
        List<String> evalNames = evalRepoNames();
        // 검사가 실제로 eval 이름을 읽는지 (DS-02-07 spring-petclinic)
        assertThat(evalNames).contains("spring-petclinic");

        for (String stage : AX_STAGES) {
            List<Path> files = new ArrayList<>();
            files.add(MAIN.resolve("llm-fixtures/" + stage + ".json"));
            files.add(MAIN.resolve("llm-schemas/" + stage + ".json"));
            if ("digest".equals(stage)) {
                files.add(MAIN.resolve("analysis/digest-tags.json"));
            }
            try (Stream<Path> prompts = Files.list(MAIN.resolve("prompts/" + stage))) {
                prompts.forEach(files::add);
            }
            for (Path file : files) {
                assertThat(file).as(stage).exists();
                String text =
                        Files.readString(file, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
                for (String name : evalNames) {
                    assertThat(text).as(file + "에 eval 저장소 " + name).doesNotContain(name);
                }
            }
        }
    }

    /** datasets.json의 split=eval 저장소 이름 (owner/repo의 repo, 소문자). */
    private static List<String> evalRepoNames() {
        JsonNode root = JSON.readTree(EvalPaths.ROOT.resolve("data/datasets.json").toFile());
        List<String> names = new ArrayList<>();
        for (JsonNode dataset : root.path("datasets")) {
            for (JsonNode repo : dataset.path("repos")) {
                if (!"eval".equals(repo.path("split").asString(""))) {
                    continue;
                }
                String slug = repo.path("repo").asString("").split(" ")[0];
                String name = slug.substring(slug.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
                if (!name.isBlank()) {
                    names.add(name);
                }
            }
        }
        return names;
    }
}
