package com.vibenote.prompteval;

import static com.vibenote.prompteval.GradeFixtures.JSON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * 합성 보고서(dev DS-02-01)를 채점한다. 판정 LLM은 가짜 클라이언트만 쓴다. AC 번호는 E-1 spec(AC5·AC6·AC7·AC9·AC10)과 E-2
 * spec(AC3·AC4·AC8·AC9·AC10, 메서드 주석에 "E-2")이 섞여 있다.
 */
class EvalGraderTest {

    /** E-2 AC4: 문서대로 {@code -Pbaseline}을 주면 러너까지 전달된다 (12-02 리뷰: 태스크가 옵션을 넘기지 않아 조용히 무시됐다). */
    @Test
    void AC4_promptGrade_태스크는_러너가_읽는_옵션을_모두_넘긴다() throws IOException {
        String gradle = Files.readString(Path.of("build.gradle"));
        String task = gradle.substring(gradle.indexOf("tasks.register('promptGrade'"));
        task = task.substring(0, task.indexOf("\n}"));
        String runner =
                Files.readString(
                        Path.of("src/test/java/com/vibenote/prompteval/PromptGradeRunner.java"));

        java.util.regex.Matcher m =
                java.util.regex.Pattern.compile("option\\(\"(\\w+)\"").matcher(runner);
        int found = 0;
        while (m.find()) {
            found++;
            assertThat(task)
                    .as("promptGrade 태스크가 넘기는 옵션: " + m.group(1))
                    .contains("'" + m.group(1) + "'");
        }
        assertThat(found).isGreaterThanOrEqualTo(6);
    }

    @TempDir Path dir;

    static final double EPS = 1e-3;

    JsonNode scores(ObjectNode report, JsonNode label) {
        Map<String, Object> grade = new EvalGrader(Optional.empty(), 42).grade(report, label);
        return JSON.valueToTree(grade).path("scores");
    }

    @Test
    void AC5_없는_경로와_심볼을_환각으로_센다() {
        JsonNode scores = scores(GradeFixtures.report(GradeFixtures.zip(dir)), null);

        // A: 단계별 첫 시도 통과율·최종 통과율 (file은 junior가 재시도, quiz는 senior가 실패)
        assertThat(scores.path("A").path("overview").path("firstPass").asDouble()).isEqualTo(1.0);
        assertThat(scores.path("A").path("file").path("firstPass").asDouble())
                .isCloseTo(2.0 / 3, within(EPS));
        assertThat(scores.path("A").path("file").path("ok").asDouble()).isEqualTo(1.0);
        assertThat(scores.path("A").path("quiz").path("ok").asDouble())
                .isCloseTo(2.0 / 3, within(EPS));
        // B: 수준마다 가리킨 경로 9개(읽는 순서 2 + 흐름 단계 4 + 개념 3) 중 index에 없는 것 2개
        assertThat(scores.path("B").path("unknownPath").asDouble()).isCloseTo(2.0 / 9, within(EPS));
        // 경로가 있는 흐름 단계 심볼 3개 중 ArticleMapper.insertArticle은 본문에 없다
        assertThat(scores.path("B").path("unknownSymbol").asDouble())
                .isCloseTo(1.0 / 3, within(EPS));
        // 근거: 개념 3개(L25는 20줄 파일 밖) + 흐름 단계 4개(심볼 없음 1, 경로 없음 1) → 7개 중 4개 유효
        assertThat(scores.path("evidence").path("valid").asDouble())
                .isCloseTo(4.0 / 7, within(EPS));
        assertThat(scores.path("evidence").path("checked").asInt()).isEqualTo(21);
    }

    @Test
    void AC5_lineHint가_줄_수를_넘으면_근거_무효() {
        ObjectNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        // 15줄 파일(ArticleCommandService)을 가리키는 개념 하나씩만 남긴다
        String[] hints = {"L1-L15", "L14-L16", "L0"};
        String[] levels = {"beginner", "junior", "senior"};
        for (int i = 0; i < levels.length; i++) {
            ObjectNode result = (ObjectNode) report.path("results").path(levels[i]);
            result.putArray("flows");
            ArrayNode concepts = result.putArray("concepts");
            ObjectNode concept = concepts.addObject();
            concept.put("name", "@Transactional");
            concept.put("path", GradeFixtures.SVC);
            concept.put("lineHint", hints[i]);
        }

        JsonNode scores = scores(report, null);

        assertThat(scores.path("evidence").path("checked").asInt()).isEqualTo(3);
        assertThat(scores.path("evidence").path("valid").asDouble())
                .isCloseTo(1.0 / 3, within(EPS));
        // long을 넘는 줄 번호도 예외 없이 무효 (보고서가 채점에서 빠지지 않게)
        assertThat(EvalGrader.withinLines("L99999999999999999999", 15)).isFalse();
        assertThat(EvalGrader.withinLines("L1-L99999999999999999999", 15)).isFalse();
    }

    @Test
    void AC6_금지_사실_판정_입력에는_퀴즈의_정답_보기만_넣는다() {
        JsonNode quiz =
                JSON.readTree(
                        """
                        {"quiz":[{"conceptName":"@Transactional","question":"예외가 나면 저장은?",
                          "choices":["그대로 남는다","되돌려진다","두 번 저장된다","로그만 남는다"],
                          "answerIndex":1,"explanation":"런타임 예외면 롤백됩니다."}]}
                        """);

        String text = EvalGrader.outputText(quiz);

        // 오답 보기는 일부러 틀린 문장이라 출력의 주장이 아니다
        assertThat(text).contains("예외가 나면 저장은?", "되돌려진다", "런타임 예외면 롤백됩니다.");
        assertThat(text).doesNotContain("그대로 남는다", "두 번 저장된다", "로그만 남는다");
    }

    @Test
    void AC6_must_재현율과_정밀도를_계산한다() {
        JsonNode scores =
                scores(GradeFixtures.report(GradeFixtures.zip(dir)), GradeFixtures.label());

        // 수준마다 출력 3개(@Transactional·의존성 주입 (DI)·JPA 엔티티), 라벨 must 3개 중 2개 재현.
        // "의존성 주입 (DI)"와 "의존성 주입(DI)"는 공백을 무시해 같은 개념이다
        JsonNode c = scores.path("C");
        assertThat(c.path("mustRecall").asDouble()).isCloseTo(2.0 / 3, within(EPS));
        assertThat(c.path("precision").asDouble()).isCloseTo(2.0 / 3, within(EPS));
        assertThat(c.path("wrongRate").asDouble()).isCloseTo(1.0 / 3, within(EPS));
        // 재현한 must 2개 중 근거 파일이 맞는 것은 @Transactional 하나 (DI는 ArticlesApi를 가리킴)
        assertThat(c.path("mustEvidenceMatch").asDouble()).isCloseTo(0.5, within(EPS));
        assertThat(c.path("excluded").asInt()).isZero();

        // 커버리지: 라벨 파일 4개 중 선별 2개, FE(api layer) 1개 중 0개. API 라벨 2개·탐지 2개 중 1개 일치
        JsonNode coverage = scores.path("coverage");
        assertThat(coverage.path("labelFiles").asDouble()).isCloseTo(0.5, within(EPS));
        assertThat(coverage.path("labelFeFiles").asDouble()).isEqualTo(0.0);
        assertThat(coverage.path("apiRecall").asDouble()).isCloseTo(0.5, within(EPS));
        assertThat(coverage.path("apiPrecision").asDouble()).isCloseTo(0.5, within(EPS));
        // 금지 사실 문장은 판정 모델로만 센다 (ForbiddenJudgeTest). 판정이 꺼져 있으면 건너뛴다
        assertThat(scores.path("B").path("forbiddenHits").asString())
                .isEqualTo(EvalGrader.JUDGE_SKIPPED);
    }

    @Test
    void AC6_개념_단계가_실패한_수준은_C에서_빼고_뺀_수를_낸다() {
        ObjectNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        // 앱처럼 개념 단계가 실패하면 빈 목록과 errors.concept이 남는다. 실패율은 A가 세므로 C에서 다시 깎지 않는다 (#218)
        ObjectNode senior = (ObjectNode) report.path("results").path("senior");
        senior.putArray("concepts");
        ((ObjectNode) senior.path("errors")).put("concept", "형식 오류 2회");

        JsonNode c = scores(report, GradeFixtures.label()).path("C");

        // 입문·주니어만: must 6개 중 4개, 출력 6개 중 good 4개
        assertThat(c.path("mustRecall").asDouble()).isCloseTo(2.0 / 3, within(EPS));
        assertThat(c.path("precision").asDouble()).isCloseTo(2.0 / 3, within(EPS));
        assertThat(c.path("outputs").asInt()).isEqualTo(6);
        assertThat(c.path("excluded").asInt()).isEqualTo(1);
    }

    @Test
    void AC10_채점_결과에_돌린_수준을_남긴다() {
        ObjectNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        report.putArray("levels").add("junior");

        JsonNode grade = JSON.valueToTree(new EvalGrader(Optional.empty(), 42).grade(report, null));

        // 요약이 같은 저장소 재실행 중 수준이 많은 것을 고를 때 쓴다 (#223)
        assertThat(grade.path("levels").toString()).isEqualTo("[\"junior\"]");

        // levels가 없는 보고서는 results의 수준 이름으로 대신한다
        report.remove("levels");
        JsonNode fallback =
                JSON.valueToTree(new EvalGrader(Optional.empty(), 42).grade(report, null));
        assertThat(fallback.path("levels").toString())
                .isEqualTo("[\"beginner\",\"junior\",\"senior\"]");
    }

    @Test
    void AC6_라벨이_없으면_C와_커버리지는_라벨_없음() {
        JsonNode scores = scores(GradeFixtures.report(GradeFixtures.zip(dir)), null);

        assertThat(scores.path("C").asString()).isEqualTo(EvalGrader.NO_LABEL);
        assertThat(scores.path("coverage").asString()).isEqualTo(EvalGrader.NO_LABEL);
        assertThat(scores.path("B").path("forbiddenHits").asString())
                .isEqualTo(EvalGrader.NO_LABEL);
        // 라벨 없이도 기계 지표는 계산된다
        assertThat(scores.path("B").path("unknownPath").isNumber()).isTrue();
    }

    @Test
    void AC9_판정을_끄면_판정_지표만_건너뛴다() {
        Map<String, Object> grade =
                new EvalGrader(Optional.empty(), 42)
                        .grade(GradeFixtures.report(GradeFixtures.zip(dir)), GradeFixtures.label());
        JsonNode node = JSON.valueToTree(grade);
        JsonNode scores = node.path("scores");

        assertThat(scores.path("D").asString()).isEqualTo(EvalGrader.JUDGE_SKIPPED);
        assertThat(scores.path("B").path("forbiddenHits").asString())
                .isEqualTo(EvalGrader.JUDGE_SKIPPED);
        assertThat(scores.path("E").path("uniqueAnswer").asString())
                .isEqualTo(EvalGrader.JUDGE_SKIPPED);
        // 기계 검사는 그대로: 수준마다 2문항 중 해설에 "2번 보기"가 있는 1문항이 실패
        assertThat(scores.path("E").path("mechanical").asDouble()).isCloseTo(0.5, within(EPS));
        assertThat(scores.path("E").path("questions").asInt()).isEqualTo(6);
        assertThat(scores.path("C").path("mustRecall").isNumber()).isTrue();
        assertThat(node.path("fixture").asString()).isEqualTo(GradeFixtures.FIXTURE);
        assertThat(node.path("split").asString()).isEqualTo("dev");
        assertThat(node.path("contamination").asString()).isEqualTo("high");
    }

    @Test
    void AC5_fixtureZip이_없으면_러너_캐시에서_같은_이름을_찾는다() throws IOException {
        Path repos = Files.createDirectories(dir.resolve("repos"));
        Path cached = Files.writeString(repos.resolve("DS-02-01.zip"), "");
        String elsewhere = dir.resolve("other-pc/repos/DS-02-01.zip").toString();

        assertThat(EvalPaths.locateZip(cached.toString(), repos)).isEqualTo(cached);
        assertThat(EvalPaths.locateZip(elsewhere, repos)).isEqualTo(cached);
        assertThat(EvalPaths.locateZip(dir.resolve("x/DS-02-02.zip").toString(), repos)).isNull();
        assertThat(EvalPaths.locateZip("", repos)).isNull();
    }

    @Test
    void AC7_판정을_켜면_D와_E_정답_유일률과_금지_사실이_채워진다() {
        // 판정 프롬프트 첫 줄로 세 판정을 구분해 답한다 (수준은 맞히고, 정답은 answerIndex와 같은 하나, 금지 사실은 1번 주장)
        LlmClient judge =
                request -> {
                    String p = request.prompt();
                    String content;
                    if (p.startsWith("너는 코드 설명의 대상 수준")) {
                        content = LevelJudgeTest.correctAnswer(p);
                    } else if (p.startsWith("너는 객관식 퀴즈 문항")) {
                        content = p.contains("예외가") ? "{\"correct\":[1]}" : "{\"correct\":[0]}";
                    } else {
                        content = "{\"made\":[1]}";
                    }
                    return new LlmResponse(content, "gemini-test", 1, 1);
                };

        JsonNode scores =
                JSON.valueToTree(
                                new EvalGrader(Optional.of(judge), 42)
                                        .grade(
                                                GradeFixtures.report(GradeFixtures.zip(dir)),
                                                GradeFixtures.label()))
                        .path("scores");

        assertThat(scores.path("D").path("accuracy").asDouble()).isEqualTo(1.0);
        assertThat(scores.path("D").path("judged").asInt()).isEqualTo(12);
        assertThat(scores.path("E").path("uniqueAnswer").asDouble()).isEqualTo(1.0);
        // 수준 3개 × 1건, 판정 수는 수준 3개 × 라벨 금지 문장 2개
        assertThat(scores.path("B").path("forbiddenHits").asInt()).isEqualTo(3);
        assertThat(scores.path("B").path("forbiddenChecked").asInt()).isEqualTo(6);
        // 기계 지표는 판정과 무관하게 그대로
        assertThat(scores.path("B").path("unknownPath").asDouble()).isCloseTo(2.0 / 9, within(EPS));
    }

    @Test
    void AC8_판정을_끄면_기준표와_쌍_비교를_건너뛴다() {
        ObjectNode v1 = GradeFixtures.baseline(GradeFixtures.zip(dir));

        JsonNode grade =
                JSON.valueToTree(
                        new EvalGrader(Optional.empty(), 42)
                                .grade(
                                        GradeFixtures.report(GradeFixtures.zip(dir)),
                                        GradeFixtures.label(),
                                        List.of(v1)));
        JsonNode scores = grade.path("scores");

        assertThat(scores.path("D").asString()).isEqualTo(EvalGrader.JUDGE_SKIPPED);
        assertThat(scores.path("E").path("rubric").asString()).isEqualTo(EvalGrader.JUDGE_SKIPPED);
        assertThat(scores.path("pairwise").asString()).isEqualTo(EvalGrader.JUDGE_SKIPPED);
        // 판정 없는 지표는 그대로
        assertThat(scores.path("E").path("mechanical").asDouble()).isCloseTo(0.5, within(EPS));
        assertThat(grade.has("judgeCalls")).isFalse();
    }

    @Test
    void E3_AC7_새_필드_수준_판정_예상_호출을_더하고_판정을_끄면_부르지_않는다() {
        ObjectNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        LevelJudgeTest.addNewFields(report);
        List<String> prompts = new ArrayList<>();

        JsonNode grade =
                JSON.valueToTree(
                        new EvalGrader(Optional.of(FakeJudge.client(prompts)), 42)
                                .grade(report, GradeFixtures.label()));
        JsonNode calls = grade.path("judgeCalls");

        // 새 필드가 있는 파일 묶음 1개만 다시 판정한다. 다른 종류의 수는 그대로
        assertThat(calls.path("수준 판정(새 필드)").asInt()).isEqualTo(1);
        assertThat(calls.path("수준 판정").asInt()).isEqualTo(4);
        int total = 0;
        for (JsonNode n : calls) {
            total += n.asInt();
        }
        assertThat(prompts).hasSize(total);
        assertThat(grade.path("scores").path("D").path("full").path("calls").asInt()).isEqualTo(1);

        // 판정을 끄면 LLM을 부르지 않고, 콘솔 예상 호출에는 새 종류가 보인다
        Map<String, Object> off = new LinkedHashMap<>();
        String console =
                GradeFixtures.stdout(
                        () ->
                                off.putAll(
                                        new EvalGrader(Optional.empty(), 42)
                                                .grade(report, GradeFixtures.label())));
        JsonNode scores = JSON.valueToTree(off).path("scores");
        assertThat(scores.path("D").asString()).isEqualTo(EvalGrader.JUDGE_SKIPPED);
        assertThat(scores.path("E").path("answerIssues").asString())
                .isEqualTo(EvalGrader.JUDGE_SKIPPED);
        assertThat(console).contains("수준 판정(새 필드)=1");
    }

    @Test
    void AC9_판정_예상_호출_수를_종류별로_센다() {
        List<String> prompts = new ArrayList<>();
        ObjectNode v1 = GradeFixtures.baseline(GradeFixtures.zip(dir));

        JsonNode grade =
                JSON.valueToTree(
                        new EvalGrader(Optional.of(FakeJudge.client(prompts)), 42)
                                .grade(
                                        GradeFixtures.report(GradeFixtures.zip(dir)),
                                        GradeFixtures.label(),
                                        List.of(v1)));
        JsonNode calls = grade.path("judgeCalls");

        // 수준 판정 4묶음, 정답 6문항, 금지 사실 3수준, D 기준표 4 key, E 기준표 3수준, 쌍 비교 (3 key + 퀴즈 3) × 2
        assertThat(calls.path("수준 판정").asInt()).isEqualTo(4);
        assertThat(calls.path("수준 판정(새 필드)").asInt()).isZero();
        assertThat(calls.path("정답").asInt()).isEqualTo(6);
        assertThat(calls.path("금지 사실").asInt()).isEqualTo(3);
        assertThat(calls.path("D 기준표").asInt()).isEqualTo(4);
        assertThat(calls.path("E 기준표").asInt()).isEqualTo(3);
        assertThat(calls.path("쌍 비교").asInt()).isEqualTo(12);
        // 형식 오류가 없으면 실제 호출 수와 같다
        int total = 0;
        for (JsonNode n : calls) {
            total += n.asInt();
        }
        assertThat(prompts).hasSize(total);
        assertThat(grade.path("scores").path("D").path("rubric").path("scored").asInt())
                .isEqualTo(12);
        assertThat(grade.path("scores").path("E").path("rubric").path("questions").asInt())
                .isEqualTo(6);
        assertThat(grade.path("scores").path("pairwise").path("judged").asInt()).isEqualTo(12);
    }

    @Test
    void AC3_D와_E_기준표_판정_실패를_함께_남긴다() {
        // 기준표 판정만 늘 형식 오류: D 4 key·E 3수준 × 2번씩 실패가 모두 details에 남는다 (E가 D 기록을 덮어쓰지 않는다)
        List<String> prompts = new ArrayList<>();
        LlmClient fake = FakeJudge.client(prompts);
        LlmClient judge =
                request ->
                        request.prompt().startsWith(FakeJudge.RUBRIC_LEVEL)
                                        || request.prompt().startsWith(FakeJudge.RUBRIC_QUIZ)
                                ? new LlmResponse("채점할 수 없습니다", "gemini-test", 1, 1)
                                : fake.complete(request);

        JsonNode details =
                JSON.valueToTree(
                                new EvalGrader(Optional.of(judge), 42)
                                        .grade(GradeFixtures.report(GradeFixtures.zip(dir)), null))
                        .path("details");

        JsonNode failures = details.path("rubricFailures");
        assertThat(failures.size()).isEqualTo(14);
        assertThat(failures.get(0).path("key").asString()).isEqualTo("overview");
        assertThat(failures.get(13).path("key").asString()).isEqualTo("quiz senior");
    }

    @Test
    void AC10_기준표와_쌍_비교_세부는_details에만_있다() {
        ObjectNode v1 = GradeFixtures.baseline(GradeFixtures.zip(dir));

        JsonNode grade =
                JSON.valueToTree(
                        new EvalGrader(Optional.of(FakeJudge.client(new ArrayList<>())), 42)
                                .grade(
                                        GradeFixtures.report(GradeFixtures.zip(dir)),
                                        null,
                                        List.of(v1)));

        String scores = grade.path("scores").toString();
        for (String secret : List.of("io/spring", "ArticlesApi", "/articles", "@Transactional")) {
            assertThat(scores).as(secret).doesNotContain(secret);
        }
        JsonNode details = grade.path("details");
        assertThat(details.path("levelRubric").has(GradeFixtures.API)).isTrue();
        assertThat(details.path("quizRubric").path("junior").size()).isEqualTo(2);
        assertThat(
                        details.path("pairwise")
                                .path("file " + GradeFixtures.API)
                                .path("junior")
                                .asString())
                .isEqualTo("v2");
        assertThat(details.path("pairwiseUnmatched").toString()).contains(GradeFixtures.SVC);
    }
}
