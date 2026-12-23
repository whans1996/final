package com.vibenote.prompteval;

import static com.vibenote.prompteval.GradeFixtures.JSON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmResponse;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** E-1 AC8: 퀴즈 기계 검사와 판정 LLM의 정답 유일률. */
class QuizCheckTest {

    @TempDir Path dir;

    static ObjectNode question(List<String> choices, int answerIndex, String explanation) {
        ObjectNode q = JSON.createObjectNode();
        q.put("question", "서비스는 어떻게 받나요?");
        choices.forEach(q.putArray("choices")::add);
        q.put("answerIndex", answerIndex);
        q.put("explanation", explanation);
        return q;
    }

    static final List<String> FOUR = List.of("생성자로 받는다", "new로 만든다", "정적 필드로 둔다", "매번 조회한다");

    @Test
    void AC8_해설의_선지_위치_언급을_잡는다() {
        for (String text :
                List.of(
                        "2번이 맞습니다.",
                        "3 번 보기는 틀렸습니다.",
                        "첫 번째 보기는 결합이 강합니다.",
                        "두번째 선지가 정답입니다.",
                        "A) 처럼 쓰면 안 됩니다.",
                        "위의 보기 중 생성자만 맞습니다.",
                        "보기 4는 틀립니다.",
                        "②가 정답입니다.",
                        "마지막 보기는 틀립니다.",
                        "정답은 B) 생성자 주입입니다.",
                        // 동사로 시작하는 명사 보기 이름과 위치 표현은 그대로 위치 언급이다
                        "2번 생성자 주입이 정답입니다.",
                        "3번 사용자 정의 예외는 틀립니다.",
                        "4번 변경 감지는 JPA 기능입니다.",
                        "1번 조회 결과는 캐시됩니다.",
                        "2번 실행 계획은 틀립니다.",
                        "3번 읽기 전용 트랜잭션이 맞습니다.",
                        "1번만 맞습니다.",
                        "2번 보기를 사용하면 됩니다.")) {
            assertThat(QuizCheck.mentionsPosition(text)).as(text).isTrue();
        }
        for (String text :
                List.of(
                        "생성자 주입은 final 필드로 바꿀 수 없게 합니다.",
                        "@Transactional은 런타임 예외에서 롤백합니다.",
                        "HTTP 200 응답을 돌려줍니다.",
                        "두 번 호출하면 같은 결과입니다.",
                        // 횟수 표현과 코드 인자는 선지 언급이 아니다 (#219)
                        "초기화는 1번만 실행됩니다.",
                        "2번 호출하면 캐시된 값을 돌려줍니다.",
                        "3번씩 다시 시도합니다.",
                        "4번 실행된 뒤 멈춥니다.",
                        "2번 읽으면 같은 값입니다.",
                        "max(a, b)는 큰 값을 돌려줍니다.",
                        "f(x, y, c)처럼 인자를 넘깁니다.")) {
            assertThat(QuizCheck.mentionsPosition(text)).as(text).isFalse();
        }

        assertThat(QuizCheck.mechanical(question(FOUR, 0, "생성자로 받으면 바꿔 끼우기 쉽습니다."))).isTrue();
        assertThat(QuizCheck.mechanical(question(FOUR, 0, "2번 보기는 결합이 강해집니다."))).isFalse();
        assertThat(
                        QuizCheck.mechanical(
                                question(
                                        List.of("생성자로 받는다", "생성자로 받는다 ", "정적 필드로 둔다", "매번 조회한다"),
                                        0,
                                        "설명")))
                .as("보기가 서로 달라야 한다 (앞뒤 공백 무시)")
                .isFalse();
        assertThat(QuizCheck.mechanical(question(FOUR.subList(0, 3), 0, "설명"))).isFalse();
        assertThat(QuizCheck.mechanical(question(FOUR, 4, "설명"))).isFalse();
        assertThat(QuizCheck.mechanical(question(FOUR, -1, "설명"))).isFalse();
    }

    /** EV-3: WP-7b(12-07)가 더한 O/X 문항은 보기가 ["맞다", "아니다"] 2개다. 보기 4개 규칙으로 세면 모두 실패가 된다. */
    @Test
    void EV3_AC5_OX_문항은_맞다_아니다_보기_2개와_정답_0_1이면_기계_검사를_통과한다() {
        assertThat(QuizCheck.mechanical(ox(List.of("맞다", "아니다"), 1, "생성자로 받습니다."))).isTrue();
        assertThat(QuizCheck.mechanical(ox(List.of("맞다", "아니다"), 0, "2번이 맞습니다.")))
                .as("해설 위치 언급은 OX도 실패")
                .isFalse();
        assertThat(QuizCheck.mechanical(ox(List.of("맞다", "아니다"), 2, "설명"))).isFalse();
        assertThat(QuizCheck.mechanical(ox(List.of("예", "아니오"), 0, "설명"))).isFalse();
        assertThat(QuizCheck.mechanical(ox(FOUR, 0, "설명"))).isFalse();
        assertThat(QuizCheck.mechanical(question(List.of("맞다", "아니다"), 0, "설명")))
                .as("유형이 OX가 아니면 보기 4개 규칙 그대로")
                .isFalse();
    }

    private static ObjectNode ox(List<String> choices, int answerIndex, String explanation) {
        ObjectNode q = question(choices, answerIndex, explanation);
        q.put("type", "OX");
        return q;
    }

    @Test
    void AC8_정답_유일률은_하나만_고르고_위치가_같을_때() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        // 수준마다 2문항: "예외가" 문항(answerIndex 1)은 [1]로 유일·일치.
        // DI 문항(answerIndex 0)은 입문 [0] 일치, 주니어 [0,1] 둘, 시니어 [2] 위치 다름
        LlmClient judge =
                request -> {
                    String p = request.prompt();
                    String correct =
                            p.contains("예외가")
                                    ? "[1]"
                                    : p.contains("입문 설명")
                                            ? "[0]"
                                            : p.contains("주니어 설명") ? "[0,1]" : "[2]";
                    return new LlmResponse("{\"correct\":" + correct + "}", "gemini-test", 1, 1);
                };

        Map<String, Object> details = new LinkedHashMap<>();
        JsonNode e = JSON.valueToTree(QuizCheck.grade(report, Optional.of(judge), details));

        assertThat(e.path("questions").asInt()).isEqualTo(6);
        assertThat(e.path("uniqueAnswer").asDouble()).isCloseTo(4.0 / 6, within(1e-3));
        assertThat(e.path("mechanical").asDouble()).isCloseTo(0.5, within(1e-3));
        assertThat(e.path("excluded").asInt()).isZero();
        assertThat(JSON.valueToTree(details).path("quizFailures")).isEmpty();
    }

    @Test
    void E3_AC6_정답_유일_실패를_없음_여럿_불일치로_나눠_센다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        // 수준마다 2문항: 1번 "예외가"(answerIndex 1)는 [1] 유일·일치.
        // 2번 DI(answerIndex 0)는 입문 [] 없음, 주니어 [0,1] 여럿, 시니어 [2] 불일치
        LlmClient judge =
                request -> {
                    String p = request.prompt();
                    String correct =
                            p.contains("예외가")
                                    ? "[1]"
                                    : p.contains("입문 설명")
                                            ? "[]"
                                            : p.contains("주니어 설명") ? "[0,1]" : "[2]";
                    return new LlmResponse("{\"correct\":" + correct + "}", "gemini-test", 1, 1);
                };
        Map<String, Object> details = new LinkedHashMap<>();

        JsonNode e = JSON.valueToTree(QuizCheck.grade(report, Optional.of(judge), details));

        assertThat(e.path("uniqueAnswer").asDouble()).isEqualTo(0.5);
        JsonNode issues = e.path("answerIssues");
        assertThat(issues.path("none").asInt()).isEqualTo(1);
        assertThat(issues.path("multiple").asInt()).isEqualTo(1);
        assertThat(issues.path("mismatch").asInt()).isEqualTo(1);
        // 문항별 판정은 details에만 (수준과 문항 번호, 판정이 고른 보기, 정답 번호)
        JsonNode nonUnique = JSON.valueToTree(details).path("quizNonUnique");
        assertThat(nonUnique).hasSize(3);
        assertThat(nonUnique.get(0).path("key").asString()).isEqualTo("beginner 2");
        assertThat(nonUnique.get(0).path("correct")).isEmpty();
        assertThat(nonUnique.get(0).path("answerIndex").asInt()).isZero();
        assertThat(nonUnique.get(1).path("correct").toString()).isEqualTo("[0,1]");
        assertThat(nonUnique.get(2).path("key").asString()).isEqualTo("senior 2");
    }

    @Test
    void E3_AC7_판정을_끄면_정답_유일_실패_유형도_건너뛴다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));

        JsonNode e =
                JSON.valueToTree(QuizCheck.grade(report, Optional.empty(), new LinkedHashMap<>()));

        assertThat(e.path("answerIssues").asString()).isEqualTo(EvalGrader.JUDGE_SKIPPED);
    }

    @Test
    void E2_AC10_정답_판정_실패는_콘솔에_쓰지_않고_details에_수준과_문항_번호로_남긴다() {
        JsonNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        // "예외가" 문항(수준마다 1번)은 두 번 다 예외 → 뺀다. 나머지는 바로 [0]
        LlmClient judge =
                request -> {
                    if (request.prompt().contains("예외가")) {
                        throw new IllegalStateException("Gemini 429 Too Many Requests");
                    }
                    return new LlmResponse("{\"correct\":[0]}", "gemini-test", 1, 1);
                };
        Map<String, Object> details = new LinkedHashMap<>();
        Map<String, Object> e = new LinkedHashMap<>();

        String console =
                GradeFixtures.stdout(
                        () -> e.putAll(QuizCheck.grade(report, Optional.of(judge), details)));

        assertThat(e.get("excluded")).isEqualTo(3);
        JsonNode failures = JSON.valueToTree(details).path("quizFailures");
        assertThat(failures).hasSize(6);
        assertThat(failures.get(0).path("key").asString()).isEqualTo("beginner 1");
        assertThat(failures.get(0).path("error").asString()).contains("429");
        assertThat(console).doesNotContain("429");
    }

    @Test
    void UC2_AC6_정답이_유일하게_가장_긴_MCQ_CODE_BLANK_비율을_낸다() {
        ObjectNode longest = question(List.of("가장 길게 쓴 정답 보기", "짧은 오답", "오답 둘", "오답 셋"), 0, "해설");
        ObjectNode tie = question(List.of("같은길이", "동일길이", "짧다", "짧다2"), 0, "해설");
        ObjectNode shorter = question(List.of("짧은 정답", "조금 더 긴 오답 보기", "오답", "오답2"), 0, "해설");
        ObjectNode ox = question(List.of("맞다", "아니다"), 1, "해설");
        ox.put("type", "OX");

        assertThat(QuizCheck.longestCorrect(List.of(longest, tie, shorter, ox)))
                .isCloseTo(1.0 / 3, within(1e-4));
        assertThat(QuizCheck.longestCorrect(List.of(ox))).isNull();
    }
}
