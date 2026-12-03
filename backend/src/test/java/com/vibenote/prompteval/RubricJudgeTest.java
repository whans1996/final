package com.vibenote.prompteval;

import static com.vibenote.prompteval.GradeFixtures.JSON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmResponse;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** E-2 AC1~AC3: D 기준표(출력마다 1~5점)·E 기준표(문항마다 3기준 1~5점). 판정 응답은 가짜 클라이언트가 준다. */
class RubricJudgeTest {

    @TempDir Path dir;

    static final double EPS = 1e-3;

    ObjectNode report() {
        return GradeFixtures.report(GradeFixtures.zip(dir));
    }

    @Test
    void AC1_key마다_한_번_수준별_1에서_5점을_받는다() {
        List<String> prompts = new ArrayList<>();
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode rubric =
                JSON.valueToTree(
                        new RubricJudge(FakeJudge.client(prompts)).levels(report(), details));

        // 개요 1 + 파일 2 + 흐름 1 = 4호출, 호출마다 세 수준 출력이 의도한 수준(id)과 함께 들어간다
        assertThat(prompts).hasSize(4);
        assertThat(prompts.get(0)).startsWith(FakeJudge.RUBRIC_LEVEL);
        assertThat(prompts.get(0)).contains("### beginner", "### junior", "### senior");
        assertThat(rubric.path("scored").asInt()).isEqualTo(12);
        assertThat(rubric.path("excluded").asInt()).isZero();
        // 입문 5 · 주니어 4 · 시니어 3
        assertThat(rubric.path("mean").asDouble()).isCloseTo(4.0, within(EPS));
        assertThat(rubric.path("byLevel").path("beginner").asDouble()).isEqualTo(5.0);
        assertThat(rubric.path("byLevel").path("junior").asDouble()).isEqualTo(4.0);
        assertThat(rubric.path("byLevel").path("senior").asDouble()).isEqualTo(3.0);
        for (String stage : List.of("overview", "file", "flow")) {
            assertThat(rubric.path("byStage").path(stage).asDouble())
                    .as(stage)
                    .isCloseTo(4.0, within(EPS));
        }
        // key·수준별 점수는 details에만 (AC10)
        assertThat(
                        JSON.valueToTree(details)
                                .path("levelRubric")
                                .path(GradeFixtures.API)
                                .path("junior")
                                .asInt())
                .isEqualTo(4);
    }

    @Test
    void AC1_파일은_새_필드까지_판정에_보낸다() {
        ObjectNode report = report();
        ObjectNode file = (ObjectNode) report.path("results").path("junior").path("files").get(0);
        file.put("whyThisWay", "컨트롤러를 얇게 두려고 서비스에 위임했다");
        file.put("commonMisconception", "컨트롤러가 저장까지 한다고 오해하기 쉽다");
        List<String> rubricPrompts = new ArrayList<>();
        List<String> levelPrompts = new ArrayList<>();

        new RubricJudge(FakeJudge.client(rubricPrompts)).levels(report, new LinkedHashMap<>());
        new LevelJudge(FakeJudge.client(levelPrompts), 42).judge(report, new LinkedHashMap<>());

        String fileRubric =
                rubricPrompts.stream()
                        .filter(p -> p.contains("파일 " + GradeFixtures.API))
                        .findFirst()
                        .orElseThrow();
        assertThat(fileRubric).contains("컨트롤러를 얇게 두려고 서비스에 위임했다", "컨트롤러가 저장까지 한다고 오해하기 쉽다");
        // 수준 맞히기(D.accuracy) 입력은 그대로 (F-27b AC11). 새 필드는 E-3 AC2 D.full 추가 판정에만 들어간다
        int base = LevelJudge.calls(report);
        assertThat(String.join("\n", levelPrompts.subList(0, base)))
                .doesNotContain("컨트롤러를 얇게 두려고", "컨트롤러가 저장까지");
        assertThat(levelPrompts.subList(base, levelPrompts.size()))
                .singleElement()
                .asString()
                .contains("컨트롤러를 얇게 두려고", "컨트롤러가 저장까지");
    }

    @Test
    void AC1_수준_하나_보고서도_채점한다() {
        ObjectNode report = report();
        ObjectNode results = (ObjectNode) report.path("results");
        results.remove("beginner");
        results.remove("senior");
        List<String> prompts = new ArrayList<>();

        JsonNode rubric =
                JSON.valueToTree(
                        new RubricJudge(FakeJudge.client(prompts))
                                .levels(report, new LinkedHashMap<>()));

        assertThat(prompts).hasSize(4);
        assertThat(prompts.get(0)).contains("### junior").doesNotContain("### beginner");
        assertThat(rubric.path("scored").asInt()).isEqualTo(4);
        assertThat(rubric.path("mean").asDouble()).isEqualTo(4.0);
        assertThat(rubric.path("byLevel").path("junior").asDouble()).isEqualTo(4.0);
        assertThat(rubric.path("byLevel").path("beginner").isNull()).isTrue();
        assertThat(RubricJudge.levelCalls(report)).isEqualTo(4);
    }

    @Test
    void AC2_퀴즈_세트마다_세_기준_점수를_받는다() {
        List<String> prompts = new ArrayList<>();
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode rubric =
                JSON.valueToTree(
                        new RubricJudge(FakeJudge.client(prompts)).quiz(report(), details));

        // 수준마다 한 번, 세트에 문항 2개 (개념·문항·보기·정답 번호·해설)
        assertThat(prompts).hasSize(3);
        assertThat(prompts.get(0))
                .startsWith(FakeJudge.RUBRIC_QUIZ)
                .contains("문항 1", "문항 2", "개념: @Transactional", "0) 그대로 남는다", "정답: 1", "해설: ");
        assertThat(rubric.path("questions").asInt()).isEqualTo(6);
        assertThat(rubric.path("excluded").asInt()).isZero();
        assertThat(rubric.path("grounding").asDouble()).isEqualTo(4.0);
        assertThat(rubric.path("distractors").asDouble()).isEqualTo(3.0);
        assertThat(rubric.path("explanation").asDouble()).isEqualTo(5.0);
        assertThat(rubric.path("mean").asDouble()).isCloseTo(4.0, within(EPS));
        assertThat(JSON.valueToTree(details).path("quizRubric").path("senior").size()).isEqualTo(2);
        assertThat(RubricJudge.quizCalls(report())).isEqualTo(3);
    }

    @Test
    void AC3_형식_오류는_한_번_더_묻고_빼고_센다() {
        // 개요: 형식 오류 → 재질문 성공. 파일 1: 6점 → id 누락 → 뺀다. 파일 2: 성공. 흐름: 예외 → 재질문 성공
        int[] call = {0};
        LlmClient judge =
                request -> {
                    call[0]++;
                    if (call[0] == 6) {
                        throw new IllegalStateException("429 한도 초과");
                    }
                    String content =
                            switch (call[0]) {
                                case 1 -> "채점 결과는 다음과 같습니다";
                                case 3 ->
                                        "{\"items\":[{\"id\":\"beginner\",\"score\":6},"
                                            + "{\"id\":\"junior\",\"score\":4},{\"id\":\"senior\",\"score\":3}]}";
                                case 4 ->
                                        "{\"items\":[{\"id\":\"beginner\",\"score\":5},"
                                                + "{\"id\":\"junior\",\"score\":4}]}";
                                default -> FakeJudge.answer(request.prompt(), null);
                            };
                    return new LlmResponse(content, "gemini-test", 1, 1);
                };

        Map<String, Object> details = new LinkedHashMap<>();
        JsonNode rubric = JSON.valueToTree(new RubricJudge(judge).levels(report(), details));

        assertThat(call[0]).isEqualTo(7);
        assertThat(rubric.path("scored").asInt()).isEqualTo(9);
        assertThat(rubric.path("excluded").asInt()).isEqualTo(3);
        assertThat(rubric.path("byStage").path("file").asDouble()).isCloseTo(4.0, within(EPS));
        // 실패 4번(형식 오류 3·예외 1)의 응답 앞부분·오류는 details에만 남는다 (실호출에서 원인을 보려고)
        JsonNode failures = JSON.valueToTree(details).path("rubricFailures");
        assertThat(failures.size()).isEqualTo(4);
        assertThat(failures.get(0).path("response").asString()).startsWith("채점 결과는");
        assertThat(failures.get(3).path("error").asString()).contains("429");
        assertThat(failures.get(1).path("key").asString()).isEqualTo(GradeFixtures.API);
    }

    /** 판정 모델이 {@code {"items":[...]}} 대신 항목 배열만 내는 경우 (12-02 dev 실호출, gemini-3.5-flash-lite). */
    static String bareArray(String content) {
        String prefix = "{\"items\":";
        return content.startsWith(prefix)
                ? content.substring(prefix.length(), content.length() - 1)
                : content;
    }

    @Test
    void AC3_최상위가_항목_배열이어도_읽는다() {
        int[] calls = {0};
        LlmClient judge =
                request -> {
                    calls[0]++;
                    return new LlmResponse(
                            bareArray(FakeJudge.answer(request.prompt(), null)),
                            "gemini-test",
                            1,
                            1);
                };
        Map<String, Object> details = new LinkedHashMap<>();
        RubricJudge rubric = new RubricJudge(judge);

        JsonNode levels = JSON.valueToTree(rubric.levels(report(), details));
        JsonNode quiz = JSON.valueToTree(rubric.quiz(report(), details));

        // 형식 오류로 다시 묻지 않는다: D 4 key + E 3수준
        assertThat(calls[0]).isEqualTo(7);
        assertThat(levels.path("scored").asInt()).isEqualTo(12);
        assertThat(levels.path("excluded").asInt()).isZero();
        assertThat(quiz.path("questions").asInt()).isEqualTo(6);
        assertThat(quiz.path("excluded").asInt()).isZero();
        assertThat(JSON.valueToTree(details).path("rubricFailures").size()).isZero();
    }

    @Test
    void AC3_범위_밖_점수는_형식_오류다() {
        for (String bad :
                List.of(
                        "{\"items\":[{\"no\":1,\"grounding\":0,\"distractors\":3,\"explanation\":5},"
                            + "{\"no\":2,\"grounding\":4,\"distractors\":3,\"explanation\":5}]}",
                        "{\"items\":[{\"no\":1,\"grounding\":4.5,\"distractors\":3,\"explanation\":5},"
                            + "{\"no\":2,\"grounding\":4,\"distractors\":3,\"explanation\":5}]}",
                        "{\"items\":[{\"no\":1,\"grounding\":\"4\",\"distractors\":3,\"explanation\":5},"
                            + "{\"no\":2,\"grounding\":4,\"distractors\":3,\"explanation\":5}]}",
                        "{\"items\":[{\"no\":1,\"grounding\":4,\"distractors\":3,\"explanation\":5},"
                            + "{\"no\":1,\"grounding\":4,\"distractors\":3,\"explanation\":5}]}",
                        "{\"items\":[{\"no\":1,\"grounding\":4,\"distractors\":3,\"explanation\":5},"
                            + "{\"no\":3,\"grounding\":4,\"distractors\":3,\"explanation\":5}]}")) {
            LlmClient judge = request -> new LlmResponse(bad, "gemini-test", 1, 1);

            JsonNode rubric =
                    JSON.valueToTree(new RubricJudge(judge).quiz(report(), new LinkedHashMap<>()));

            assertThat(rubric.path("questions").asInt()).as(bad).isZero();
            assertThat(rubric.path("excluded").asInt()).as(bad).isEqualTo(6);
            assertThat(rubric.path("mean").isNull()).as(bad).isTrue();
        }
    }
}
