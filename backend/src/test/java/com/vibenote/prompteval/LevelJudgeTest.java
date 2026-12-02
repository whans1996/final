package com.vibenote.prompteval;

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
