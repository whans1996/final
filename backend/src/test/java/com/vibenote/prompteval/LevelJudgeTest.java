package com.vibenote.prompteval;

import static com.vibenote.prompteval.EvalTexts.LEVELS;
import static com.vibenote.prompteval.GradeFixtures.JSON;
import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** E-1 AC7: 같은 key의 세 수준 출력을 섞어 판정 LLM에 수준을 묻는다. 판정 응답은 가짜 클라이언트가 준다. */
class LevelJudgeTest {

    @TempDir Path dir;

    /** 섞인 설명 하나 ({@code ### a} 다음 줄부터 다음 항목 또는 출력 형식 안내 전까지, 여러 줄). */
    private static final Pattern ITEM =
            Pattern.compile("### ([a-c])\\n(.*?)(?=\\n### |\\n\\n출력 형식)", Pattern.DOTALL);

    /** 합성 보고서의 수준 표시("입문 설명" 등)를 보고 맞게 답한다. */
    static String correctAnswer(String prompt) {
        Matcher m = ITEM.matcher(prompt.replace("\r", ""));
        List<String> items = new ArrayList<>();
        while (m.find()) {
            String text = m.group(2);
            String level =
                    text.contains("입문 설명")
                            ? "beginner"
                            : text.contains("주니어 설명") ? "junior" : "senior";
            items.add("{\"id\":\"" + m.group(1) + "\",\"level\":\"" + level + "\"}");
        }
        return "{\"items\":[" + String.join(",", items) + "]}";
    }

    static LlmClient recording(List<String> prompts) {
        return request -> {
            prompts.add(request.prompt());
            return new LlmResponse(correctAnswer(request.prompt()), "gemini-test", 1, 1);
        };
    }

    @Test
    void AC7_같은_seed면_섞는_순서가_같다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        List<String> first = new ArrayList<>();
        List<String> second = new ArrayList<>();

        Map<String, Object> result =
                new LevelJudge(recording(first), 42).judge(report, new LinkedHashMap<>());
        new LevelJudge(recording(second), 42).judge(report, new LinkedHashMap<>());

        // 개요 1 + 파일 2 + 흐름 1 = 4묶음 × 3수준
        assertThat(first).hasSize(4).isEqualTo(second);
        assertThat(JSON.valueToTree(result).path("judged").asInt()).isEqualTo(12);
        assertThat(JSON.valueToTree(result).path("accuracy").asDouble()).isEqualTo(1.0);
        assertThat(JSON.valueToTree(result).path("judge").asString()).isEqualTo("gemini-test");
        // 세 출력이 섞여 들어가고 수준 이름은 프롬프트의 설명 부분에 드러나지 않는다
        assertThat(first.get(0)).contains("### a", "### b", "### c");

        boolean anyDiffers = false;
        for (long seed = 1; seed <= 10 && !anyDiffers; seed++) {
            List<String> other = new ArrayList<>();
            new LevelJudge(recording(other), seed).judge(report, new LinkedHashMap<>());
            anyDiffers = !other.equals(first);
        }
        assertThat(anyDiffers).as("seed가 다르면 섞는 순서가 달라진다").isTrue();
    }

    @Test
    void AC7_판정_형식_오류는_한_번_더_묻고_빼고_센다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        // 묶음 1: 형식 오류 → 재질문 성공. 묶음 2: 수준 중복 → 재질문도 id 누락 → 뺀다. 묶음 3·4: 바로 성공
        String duplicate =
                "{\"items\":[{\"id\":\"a\",\"level\":\"junior\"},{\"id\":\"b\",\"level\":\"junior\"},"
                    + "{\"id\":\"c\",\"level\":\"senior\"}]}";
        String missing = "{\"items\":[{\"id\":\"a\",\"level\":\"junior\"}]}";
        int[] call = {0};
        LlmClient judge =
                request -> {
                    call[0]++;
                    String content =
                            switch (call[0]) {
                                case 1 -> "수준을 판정하면 다음과 같습니다";
                                case 3 -> duplicate;
                                case 4 -> missing;
                                default -> correctAnswer(request.prompt());
                            };
                    return new LlmResponse(content, "gemini-test", 1, 1);
                };

        Map<String, Object> details = new LinkedHashMap<>();
        JsonNode result = JSON.valueToTree(new LevelJudge(judge, 42).judge(report, details));

        assertThat(call[0]).isEqualTo(6);
        assertThat(result.path("excluded").asInt()).isEqualTo(1);
        assertThat(result.path("judged").asInt()).isEqualTo(9);
        assertThat(result.path("accuracy").asDouble()).isEqualTo(1.0);
        // 형식 오류 3번의 응답 앞부분은 details.levelFailures에 남는다 (#312)
        JsonNode failures = JSON.valueToTree(details).path("levelFailures");
        assertThat(failures).hasSize(3);
        assertThat(failures.get(0).path("response").asString()).startsWith("수준을 판정하면");
        assertThat(failures.get(2).path("response").asString()).isEqualTo(missing);
    }

    @Test
    void AC7_판정_응답이_최상위_배열이어도_읽는다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        // 판정 모델이 {"items":[...]} 대신 항목 배열만 내는 경우 (EV-1r 12-02 실측, RubricJudge와 같은 규칙)
        int[] call = {0};
        LlmClient judge =
                request -> {
                    call[0]++;
                    String wrapped = correctAnswer(request.prompt());
                    String bare = wrapped.substring("{\"items\":".length(), wrapped.length() - 1);
                    return new LlmResponse(bare, "gemini-test", 1, 1);
                };

        Map<String, Object> details = new LinkedHashMap<>();
        JsonNode result = JSON.valueToTree(new LevelJudge(judge, 42).judge(report, details));

        assertThat(call[0]).isEqualTo(4);
        assertThat(result.path("excluded").asInt()).isZero();
        assertThat(result.path("judged").asInt()).isEqualTo(12);
        assertThat(JSON.valueToTree(details).path("levelFailures")).isEmpty();
    }

    /** 맞는 답에서 junior·senior를 맞바꾼다 (판정기가 두 수준을 헷갈린 경우). */
    static String swapJuniorSenior(String answer) {
        return answer.replace("\"junior\"", "\"tmp\"")
                .replace("\"senior\"", "\"junior\"")
                .replace("\"tmp\"", "\"senior\"");
    }

    @Test
    void E3_AC1_혼동_행렬과_단계별_정확도를_낸다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        // 파일 묶음(2개)에서만 junior·senior를 맞바꿔 답한다. 개요·흐름은 맞게 답한다
        LlmClient judge =
                request -> {
                    String answer = correctAnswer(request.prompt());
                    return new LlmResponse(
                            request.stage() == LlmStage.FILE ? swapJuniorSenior(answer) : answer,
                            "gemini-test",
                            1,
                            1);
                };
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode d = JSON.valueToTree(new LevelJudge(judge, 42).judge(report, details));

        // 기존 값: 4묶음 × 3수준 = 12, 파일 2묶음의 junior·senior 4개가 틀림
        assertThat(d.path("judged").asInt()).isEqualTo(12);
        assertThat(d.path("accuracy").asDouble()).isEqualTo(0.6667);
        JsonNode confusion = d.path("confusion");
        assertThat(confusion.path("beginner").path("beginner").asInt()).isEqualTo(4);
        assertThat(confusion.path("beginner").path("junior").asInt()).isZero();
        assertThat(confusion.path("beginner").path("senior").asInt()).isZero();
        assertThat(confusion.path("junior").path("junior").asInt()).isEqualTo(2);
        assertThat(confusion.path("junior").path("senior").asInt()).isEqualTo(2);
        assertThat(confusion.path("senior").path("junior").asInt()).isEqualTo(2);
        assertThat(confusion.path("senior").path("senior").asInt()).isEqualTo(2);
        assertThat(confusion.path("junior").path("beginner").asInt()).isZero();
        assertThat(confusion.path("senior").path("beginner").asInt()).isZero();
        // 9칸 모두 있고(0 포함), 대각선 합 = 맞힌 수, 전체 합 = judged
        int diagonal = 0;
        int total = 0;
        for (String level : LEVELS) {
            assertThat(confusion.path(level).size()).isEqualTo(3);
            for (String guess : LEVELS) {
                int n = confusion.path(level).path(guess).asInt();
                total += n;
                diagonal += level.equals(guess) ? n : 0;
            }
        }
        assertThat(diagonal).isEqualTo(8);
        assertThat(total).isEqualTo(d.path("judged").asInt());
        JsonNode byStage = d.path("byStage");
        assertThat(byStage.path("overview").path("judged").asInt()).isEqualTo(3);
        assertThat(byStage.path("overview").path("accuracy").asDouble()).isEqualTo(1.0);
        assertThat(byStage.path("file").path("judged").asInt()).isEqualTo(6);
        assertThat(byStage.path("file").path("correct").asInt()).isEqualTo(2);
        assertThat(byStage.path("file").path("accuracy").asDouble()).isEqualTo(0.3333);
        assertThat(byStage.path("flow").path("accuracy").asDouble()).isEqualTo(1.0);
        // 출력별 판정은 details에만 남는다 (key가 eval 파일 경로일 수 있다)
        JsonNode guesses = JSON.valueToTree(details).path("levelGuesses");
        assertThat(guesses).hasSize(12);
        JsonNode wrong = null;
        for (JsonNode g : guesses) {
            if (g.path("key").asString().equals(GradeFixtures.API)
                    && g.path("level").asString().equals("junior")) {
                wrong = g;
            }
        }
        assertThat(wrong).isNotNull();
        assertThat(wrong.path("stage").asString()).isEqualTo("file");
        assertThat(wrong.path("guess").asString()).isEqualTo("senior");
    }

    /** 첫 파일(ArticlesApi)에 v2 새 필드를 넣는다: 입문·주니어는 whyThisWay, 시니어는 commonMisconception만. */
    static void addNewFields(JsonNode report) {
        Map<String, String> marks =
                Map.of("beginner", "입문 설명", "junior", "주니어 설명", "senior", "시니어 설명");
        for (String level : LEVELS) {
            ObjectNode file = (ObjectNode) report.path("results").path(level).path("files").get(0);
            if (level.equals("senior")) {
                file.put("commonMisconception", marks.get(level) + ": 흔한 오해");
            } else {
                file.put("whyThisWay", marks.get(level) + ": 이렇게 쓴 이유");
            }
        }
    }

    @Test
    void E3_AC2_새_필드가_있는_파일_묶음만_한_번_더_판정해_D_full을_낸다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        addNewFields(report);
        // 새 필드가 보이지 않는 파일 판정은 junior·senior를 헷갈리고, 보이면 맞힌다
        List<String> prompts = new ArrayList<>();
        LlmClient judge =
                request -> {
                    prompts.add(request.prompt());
                    String answer = correctAnswer(request.prompt());
                    boolean sees =
                            request.prompt().contains("왜 이렇게 했나")
                                    || request.prompt().contains("흔한 오해");
                    return new LlmResponse(
                            request.stage() == LlmStage.FILE && !sees
                                    ? swapJuniorSenior(answer)
                                    : answer,
                            "gemini-test",
                            1,
                            1);
                };
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode d = JSON.valueToTree(new LevelJudge(judge, 42).judge(report, details));

        // 기존 D 입력은 그대로(role+explanation): 4묶음 호출, 파일 2묶음 모두 헷갈림
        assertThat(d.path("accuracy").asDouble()).isEqualTo(0.6667);
        // 새 필드가 있는 ArticlesApi 묶음만 한 번 더 판정 → 5호출
        assertThat(prompts).hasSize(5);
        assertThat(prompts.get(4)).contains("왜 이렇게 했나", "흔한 오해");
        JsonNode full = d.path("full");
        assertThat(full.path("calls").asInt()).isEqualTo(1);
        assertThat(full.path("judged").asInt()).isEqualTo(12);
        assertThat(full.path("excluded").asInt()).isZero();
        // 개요 3 + ArticlesApi(새 필드) 3 + ArticleCommandService(재사용) 1 + 흐름 3 = 10
        assertThat(full.path("accuracy").asDouble()).isEqualTo(0.8333);
        JsonNode fullGuesses = JSON.valueToTree(details).path("levelGuessesFull");
        assertThat(fullGuesses).hasSize(3);
        assertThat(fullGuesses.get(0).path("key").asString()).isEqualTo(GradeFixtures.API);
    }

    @Test
    void E3_AC2_새_필드_재판정이_두_번_다_실패하면_D_full에서만_뺀다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        addNewFields(report);
        // 새 필드가 보이는 판정(재판정)만 두 번 다 예외
        LlmClient judge =
                request -> {
                    if (request.prompt().contains("왜 이렇게 했나")) {
                        throw new IllegalStateException("Gemini 429 Too Many Requests");
                    }
                    return new LlmResponse(correctAnswer(request.prompt()), "gemini-test", 1, 1);
                };
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode d = JSON.valueToTree(new LevelJudge(judge, 42).judge(report, details));

        // 기존 D는 그대로, D.full은 그 묶음만 빼고 센다
        assertThat(d.path("judged").asInt()).isEqualTo(12);
        assertThat(d.path("excluded").asInt()).isZero();
        assertThat(d.path("full").path("calls").asInt()).isEqualTo(1);
        assertThat(d.path("full").path("excluded").asInt()).isEqualTo(1);
        assertThat(d.path("full").path("judged").asInt()).isEqualTo(9);
        JsonNode json = JSON.valueToTree(details);
        assertThat(json.path("levelFailures")).isEmpty();
        assertThat(json.path("levelFailuresFull")).hasSize(2);
        assertThat(json.path("levelFailuresFull").get(0).path("key").asString())
                .isEqualTo(GradeFixtures.API);
        assertThat(json.path("levelGuessesFull")).isEmpty();
    }

    @Test
    void E3_AC2_설명이_빈_파일은_새_필드만_있어도_다시_판정하지_않는다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        // 입문 첫 파일: 역할·설명이 비었고 새 필드만 있다 → 기존 D 묶음에서 빠지므로 D.full에서도 빠져야 한다
        ObjectNode file = (ObjectNode) report.path("results").path("beginner").path("files").get(0);
        file.put("role", "");
        file.put("explanation", "");
        file.put("whyThisWay", "입문 설명: 이렇게 쓴 이유");
        List<String> prompts = new ArrayList<>();

        JsonNode d =
                JSON.valueToTree(
                        new LevelJudge(recording(prompts), 42)
                                .judge(report, new LinkedHashMap<>()));

        // 개요 1 + 파일 1 + 흐름 1 = 3묶음, 다시 판정하는 묶음 없음
        assertThat(prompts).hasSize(3);
        assertThat(d.path("groups").asInt()).isEqualTo(3);
        assertThat(d.path("full").path("calls").asInt()).isZero();
        assertThat(d.path("full").path("judged").asInt()).isEqualTo(9);
        assertThat(LevelJudge.fullCalls(report)).isZero();
    }

    @Test
    void E3_AC3_새_필드가_없으면_추가_호출_없이_D_full이_D와_같다() {
        // 합성 보고서 파일 행에는 새 필드가 없다 (v1과 같은 모양)
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        List<String> prompts = new ArrayList<>();

        JsonNode d =
                JSON.valueToTree(
                        new LevelJudge(recording(prompts), 42)
                                .judge(report, new LinkedHashMap<>()));

        // 개요 1 + 파일 2 + 흐름 1 = 4묶음, 다시 판정하지 않는다
        assertThat(prompts).hasSize(4);
        assertThat(d.path("full").path("calls").asInt()).isZero();
        assertThat(d.path("full").path("accuracy").asDouble())
                .isEqualTo(d.path("accuracy").asDouble());
        assertThat(d.path("full").path("judged").asInt()).isEqualTo(d.path("judged").asInt());
    }

    @Test
    void E2_AC10_판정_실패는_details에만_남기고_콘솔에_key를_쓰지_않는다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        // 파일 묶음(key = 파일 경로)은 두 번 다 예외 → 뺀다. 개요·흐름은 바로 성공
        LlmClient judge =
                request -> {
                    if (request.stage() == LlmStage.FILE) {
                        throw new IllegalStateException("Gemini 429 Too Many Requests");
                    }
                    return new LlmResponse(correctAnswer(request.prompt()), "gemini-test", 1, 1);
                };
        Map<String, Object> details = new LinkedHashMap<>();
        Map<String, Object> result = new LinkedHashMap<>();

        String console =
                GradeFixtures.stdout(
                        () -> result.putAll(new LevelJudge(judge, 42).judge(report, details)));

        JsonNode failures = JSON.valueToTree(details).path("levelFailures");
        int fileGroups = ((Number) result.get("excluded")).intValue();
        assertThat(fileGroups).isPositive();
        assertThat(failures).hasSize(fileGroups * 2);
        assertThat(failures.get(0).path("key").asString()).isEqualTo(GradeFixtures.API);
        assertThat(failures.get(0).path("error").asString()).contains("429");
        assertThat(console).doesNotContain(GradeFixtures.API).doesNotContain("429");
    }
}
