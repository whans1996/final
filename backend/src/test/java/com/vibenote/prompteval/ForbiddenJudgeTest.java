package com.vibenote.prompteval;

import static com.vibenote.prompteval.GradeFixtures.JSON;
import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmResponse;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;

/** E-1 AC6: 라벨 금지 사실 문장을 수준마다 판정 모델이 출력과 대조한다. 판정 응답은 가짜 클라이언트가 준다. */
class ForbiddenJudgeTest {

    @TempDir Path dir;

    @Test
    void AC6_금지_사실은_수준마다_판정하고_형식_오류는_뺀다() {
        // 입문: 1번 주장. 주니어: 형식 오류 → 재질문에 주장 없음. 시니어: 범위 밖 번호 2회 → 뺀다
        List<String> prompts = new ArrayList<>();
        Map<String, Integer> asked = new LinkedHashMap<>();
        LlmClient judge =
                request -> {
                    String p = request.prompt();
                    prompts.add(p);
                    String level =
                            p.contains("입문 설명")
                                    ? "beginner"
                                    : p.contains("주니어 설명") ? "junior" : "senior";
                    int n = asked.merge(level, 1, Integer::sum);
                    String content =
                            switch (level) {
                                case "beginner" -> "{\"made\":[1]}";
                                case "junior" -> n == 1 ? "판정 결과입니다" : "{\"made\":[]}";
                                default -> "{\"made\":[3]}";
                            };
                    return new LlmResponse(content, "gemini-test", 1, 1);
                };
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode b =
                JSON.valueToTree(
                        new ForbiddenJudge(judge)
                                .judge(
                                        GradeFixtures.report(GradeFixtures.zip(dir)),
                                        GradeFixtures.label(),
                                        details));

        assertThat(prompts).hasSize(5);
        assertThat(b.path("forbiddenHits").asInt()).isEqualTo(1);
        assertThat(b.path("forbiddenChecked").asInt()).isEqualTo(4);
        assertThat(b.path("forbiddenExcluded").asInt()).isEqualTo(1);
        // 금지 문장은 번호를 달아 넣고, 출력 텍스트에는 경로를 넣지 않는다
        String first = prompts.get(0);
        assertThat(first)
                .contains("1. " + GradeFixtures.label().path("forbidden").get(0).asString())
                .contains("2. ")
                .doesNotContain("src/main/java/io/spring");
        assertThat(JSON.valueToTree(details).path("forbiddenHits")).hasSize(1);
        // 형식 오류 3번(주니어 1·시니어 2)은 details.forbiddenFailures에 수준과 응답 앞부분으로 남는다 (#312)
        JsonNode failures = JSON.valueToTree(details).path("forbiddenFailures");
        assertThat(failures).hasSize(3);
        assertThat(failures.get(0).path("key").asString()).isEqualTo("junior");
        assertThat(failures.get(0).path("response").asString()).isEqualTo("판정 결과입니다");
    }

    @Test
    void AC6_판정_응답이_최상위_배열이어도_읽는다() {
        // 판정 모델이 {"made":[...]} 대신 번호 배열만 내는 경우 (EV-1r 12-02 실측 "[]", RubricJudge와 같은 규칙)
        List<String> prompts = new ArrayList<>();
        LlmClient judge =
                request -> {
                    prompts.add(request.prompt());
                    String content = request.prompt().contains("입문 설명") ? "[1]" : "[]";
                    return new LlmResponse(content, "gemini-test", 1, 1);
                };
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode b =
                JSON.valueToTree(
                        new ForbiddenJudge(judge)
                                .judge(
                                        GradeFixtures.report(GradeFixtures.zip(dir)),
                                        GradeFixtures.label(),
                                        details));

        assertThat(prompts).hasSize(3);
        assertThat(b.path("forbiddenHits").asInt()).isEqualTo(1);
        assertThat(b.path("forbiddenExcluded").asInt()).isZero();
        assertThat(JSON.valueToTree(details).path("forbiddenFailures")).isEmpty();
    }

    private static final Pattern HEADER =
            Pattern.compile("^\\[(overview|file|flow|concept|quiz|other)\\]$");

    /** 빈 줄과 (있으면) 절 머리를 뺀 줄 목록. */
    private static List<String> lines(String text, boolean dropHeaders) {
        return Arrays.stream(text.split("\n"))
                .filter(line -> !line.isBlank())
                .filter(line -> !dropHeaders || !HEADER.matcher(line).matches())
                .toList();
    }

    /** 프롬프트의 출력 텍스트에 든 수준 표시로 수준을 고른다. */
    private static String level(String prompt) {
        return prompt.contains("입문 설명")
                ? "beginner"
                : prompt.contains("주니어 설명") ? "junior" : "senior";
    }

    @Test
    void E3_AC4_판정_입력을_단계_절로_나누고_단계별_금지_사실을_센다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        JsonNode beginner = report.path("results").path("beginner");

        String sectioned = ForbiddenJudge.sectionedText(beginner);

        // 절 머리는 단계 이름만 (경로·endpoint 없음), 파일은 파일마다 한 절
        assertThat(lines(sectioned, false).stream().filter(l -> HEADER.matcher(l).matches()))
                .containsExactly("[overview]", "[file]", "[file]", "[flow]", "[concept]", "[quiz]");
        assertThat(sectioned).doesNotContain("src/main/java/io/spring", "POST /articles");
        // 절 머리를 빼면 지금 판정 입력(outputText)과 같은 문장들이다
        assertThat(lines(sectioned, true)).isEqualTo(lines(EvalGrader.outputText(beginner), false));

        List<String> prompts = new ArrayList<>();
        LlmClient judge =
                request -> {
                    prompts.add(request.prompt());
                    String content =
                            switch (level(request.prompt())) {
                                case "beginner" ->
                                        "{\"made\":[{\"no\":1,\"stages\":[\"file\",\"quiz\"]}]}";
                                case "junior" ->
                                        "{\"made\":[{\"no\":2,\"stages\":[\"overview\"]}]}";
                                default -> "{\"made\":[]}";
                            };
                    return new LlmResponse(content, "gemini-test", 1, 1);
                };
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode b =
                JSON.valueToTree(
                        new ForbiddenJudge(judge).judge(report, GradeFixtures.label(), details));

        // 호출 수·합계의 뜻은 그대로: 수준마다 한 번, 수준별 서로 다른 번호 수의 합
        assertThat(prompts).hasSize(3);
        assertThat(prompts.get(0)).contains("[file]", "[quiz]");
        assertThat(b.path("forbiddenHits").asInt()).isEqualTo(2);
        assertThat(b.path("forbiddenChecked").asInt()).isEqualTo(6);
        JsonNode byStage = b.path("forbiddenByStage");
        assertThat(byStage.path("file").asInt()).isEqualTo(1);
        assertThat(byStage.path("quiz").asInt()).isEqualTo(1);
        assertThat(byStage.path("overview").asInt()).isEqualTo(1);
        assertThat(byStage.path("flow").asInt()).isZero();
        assertThat(byStage.path("concept").asInt()).isZero();
        assertThat(byStage.path("other").asInt()).isZero();
        assertThat(byStage.path("unknown").asInt()).isZero();
        // 주장한 문장은 details에만 수준·번호·단계와 함께 남는다
        JsonNode hit = JSON.valueToTree(details).path("forbiddenHits").get(0);
        assertThat(hit.path("level").asString()).isEqualTo("beginner");
        assertThat(hit.path("no").asInt()).isEqualTo(1);
        assertThat(hit.path("stages").toString()).isEqualTo("[\"file\",\"quiz\"]");
        assertThat(hit.path("claim").asString())
                .isEqualTo(GradeFixtures.label().path("forbidden").get(0).asString());
    }

    @Test
    void E3_AC5_번호만_오면_unknown이고_단계가_틀리면_다시_묻는다() {
        // 입문: 번호만 → unknown. 주니어: 빈 stages → 모르는 단계 → 뺀다. 시니어: 같은 번호 두 번 → 재질문 성공
        List<String> prompts = new ArrayList<>();
        Map<String, Integer> asked = new LinkedHashMap<>();
        LlmClient judge =
                request -> {
                    prompts.add(request.prompt());
                    String level = level(request.prompt());
                    int n = asked.merge(level, 1, Integer::sum);
                    String content =
                            switch (level) {
                                case "beginner" -> "[1]";
                                case "junior" ->
                                        n == 1
                                                ? "{\"made\":[{\"no\":1,\"stages\":[]}]}"
                                                : "{\"made\":[{\"no\":1,\"stages\":[\"nowhere\"]}]}";
                                default ->
                                        n == 1
                                                ? "{\"made\":[{\"no\":2,\"stages\":[\"flow\"]},"
                                                        + "{\"no\":2,\"stages\":[\"file\"]}]}"
                                                : "{\"made\":[{\"no\":2,\"stages\":[\"flow\"]}]}";
                            };
                    return new LlmResponse(content, "gemini-test", 1, 1);
                };
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode b =
                JSON.valueToTree(
                        new ForbiddenJudge(judge)
                                .judge(
                                        GradeFixtures.report(GradeFixtures.zip(dir)),
                                        GradeFixtures.label(),
                                        details));

        assertThat(prompts).hasSize(5);
        assertThat(b.path("forbiddenHits").asInt()).isEqualTo(2);
        assertThat(b.path("forbiddenExcluded").asInt()).isEqualTo(1);
        assertThat(b.path("forbiddenByStage").path("unknown").asInt()).isEqualTo(1);
        assertThat(b.path("forbiddenByStage").path("flow").asInt()).isEqualTo(1);
        assertThat(b.path("forbiddenByStage").path("file").asInt()).isZero();
        assertThat(JSON.valueToTree(details).path("forbiddenFailures")).hasSize(3);
    }

    @Test
    void E3_AC5_입력에_없는_절_이름과_범위_밖_번호는_다시_묻는다() {
        // 합성 보고서에는 [other] 절이 없다.
        // 입문: 없는 절 other → 재질문에 객체 안 번호 배열 {"made":[1]} → unknown.
        // 주니어: 범위 밖 번호 99 → 재질문에 2번을 file 절에서. 시니어: 주장 없음
        List<String> prompts = new ArrayList<>();
        Map<String, Integer> asked = new LinkedHashMap<>();
        LlmClient judge =
                request -> {
                    prompts.add(request.prompt());
                    String level = level(request.prompt());
                    int n = asked.merge(level, 1, Integer::sum);
                    String content =
                            switch (level) {
                                case "beginner" ->
                                        n == 1
                                                ? "{\"made\":[{\"no\":1,\"stages\":[\"other\"]}]}"
                                                : "{\"made\":[1]}";
                                case "junior" ->
                                        n == 1
                                                ? "{\"made\":[{\"no\":99,\"stages\":[\"file\"]}]}"
                                                : "{\"made\":[{\"no\":2,\"stages\":[\"file\"]}]}";
                                default -> "{\"made\":[]}";
                            };
                    return new LlmResponse(content, "gemini-test", 1, 1);
                };
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode b =
                JSON.valueToTree(
                        new ForbiddenJudge(judge)
                                .judge(
                                        GradeFixtures.report(GradeFixtures.zip(dir)),
                                        GradeFixtures.label(),
                                        details));

        assertThat(prompts).hasSize(5);
        // 안내문에는 절 이름 목록이 있지만 출력에는 [other] 절 머리 줄이 없다
        assertThat(prompts.get(0).lines()).doesNotContain("[other]").contains("[file]");
        assertThat(b.path("forbiddenHits").asInt()).isEqualTo(2);
        assertThat(b.path("forbiddenExcluded").asInt()).isZero();
        assertThat(b.path("forbiddenByStage").path("unknown").asInt()).isEqualTo(1);
        assertThat(b.path("forbiddenByStage").path("file").asInt()).isEqualTo(1);
        assertThat(b.path("forbiddenByStage").path("other").asInt()).isZero();
        assertThat(JSON.valueToTree(details).path("forbiddenFailures")).hasSize(2);
    }

    @Test
    void E2_AC10_금지_사실_판정_오류는_콘솔에_쓰지_않고_details에_남긴다() {
        LlmClient judge =
                request -> {
                    throw new IllegalStateException("Gemini 429 Too Many Requests");
                };
        Map<String, Object> details = new LinkedHashMap<>();
        Map<String, Object> b = new LinkedHashMap<>();

        String console =
                GradeFixtures.stdout(
                        () ->
                                b.putAll(
                                        new ForbiddenJudge(judge)
                                                .judge(
                                                        GradeFixtures.report(
                                                                GradeFixtures.zip(dir)),
                                                        GradeFixtures.label(),
                                                        details)));

        assertThat(b.get("forbiddenExcluded")).isEqualTo(3);
        JsonNode failures = JSON.valueToTree(details).path("forbiddenFailures");
        assertThat(failures).hasSize(6);
        assertThat(failures.get(0).path("error").asString()).contains("429");
        assertThat(console).doesNotContain("429");
    }
}
