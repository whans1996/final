package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.quiz.domain.QuestionType;
import java.util.List;
import org.junit.jupiter.api.Test;

/** WP-7 AC18: 정답 유일 2차 점검 입력에 코드 빈칸 문항의 코드가 들어간다 (Codex P2). */
class QuizCheckFormatTest {

    @Test
    void WP7_AC18_CODE_BLANK는_코드를_함께_넘기고_MCQ는_코드_줄이_없다() {
        GeneratedQuestion blank =
                new GeneratedQuestion(
                        null,
                        "빈칸에 들어갈 것은?",
                        List.of("@Service", "@Mapper", "@Entity", "@Bean"),
                        0,
                        "해설",
                        QuestionType.CODE_BLANK,
                        "____\nclass TodoService {}");
        GeneratedQuestion mcq =
                new GeneratedQuestion(null, "질문", List.of("a", "b", "c", "d"), 1, "해설");

        String text = QuizCheck.questions(List.of(blank, mcq));

        assertThat(text).contains("코드:\n____\nclass TodoService {}");
        assertThat(text.substring(text.indexOf("no=2"))).doesNotContain("코드:");
    }

    @Test
    void 이슈464_AC4_OX는_유형_줄과_보기_2개만_넘기고_MCQ에는_유형_줄이_없다() {
        GeneratedQuestion ox =
                new GeneratedQuestion(
                        null, "맞나요?", List.of("맞다", "아니다"), 1, "해설", QuestionType.OX, null);
        GeneratedQuestion mcq =
                new GeneratedQuestion(null, "질문", List.of("a", "b", "c", "d"), 1, "해설");

        String text = QuizCheck.questions(List.of(ox, mcq));
        String first = text.substring(0, text.indexOf("no=2"));

        assertThat(first).contains("유형: OX (보기 2개)").contains("1) 맞다\n2) 아니다\n표시된 정답: 2");
        assertThat(text.substring(text.indexOf("no=2"))).doesNotContain("유형:");
    }

    @Test
    void UC2_AC4_검수에_해설과_근거_줄을_넘긴다() {
        GeneratedQuestion q =
                new GeneratedQuestion(
                        null,
                        "createArticle은 200을 반환한다.",
                        List.of("맞다", "아니다"),
                        0,
                        "ResponseEntity.ok()를 반환합니다.",
                        QuestionType.OX,
                        null,
                        new QuizEvidence("src/ArticlesApi.java", "return ResponseEntity.ok("));

        String text = QuizCheck.questions(List.of(q));

        assertThat(text)
                .contains("해설: ResponseEntity.ok()를 반환합니다.\n")
                .contains("근거: src/ArticlesApi.java — return ResponseEntity.ok(\n");
    }

    private static final GeneratedQuestion LONGEST =
            new GeneratedQuestion(
                    null,
                    "글 저장이 끝나면 무엇을 돌려주나?",
                    List.of("짧은 오답", "201 Created와 저장한 글의 id를 함께 돌려줍니다", "오답 둘", "오답 셋"),
                    1,
                    "해설");

    private static tools.jackson.databind.JsonNode json(String text) {
        return tools.jackson.databind.json.JsonMapper.builder().build().readTree(text);
    }

    @Test
    void 이슈559_정답이_홀로_가장_긴_객관식에만_다시_쓰기_표시를_넘긴다() {
        GeneratedQuestion balanced =
                new GeneratedQuestion(null, "질문", List.of("aaaa", "bbbb", "c", "d"), 0, "해설");
        String text = QuizCheck.questions(List.of(LONGEST, balanced));

        assertThat(text.substring(0, text.indexOf("no=2"))).contains("정답이 가장 긴 보기: 예");
        assertThat(text.substring(text.indexOf("no=2"))).doesNotContain("정답이 가장 긴 보기");
    }

    @Test
    void 이슈559_UNIQUE인_문항의_오답을_정답보다_길게_다시_쓰면_그_보기만_바꾼다() {
        String longer = "저장에 실패해도 예외를 삼키고 항상 200 OK와 빈 본문만 돌려줍니다";
        QuizCheck.Outcome outcome =
                QuizCheck.read(
                        json(
                                "{\"checks\":[{\"no\":1,\"verdict\":\"UNIQUE\",\"reason\":\"r\","
                                        + "\"rewriteChoice\":1,\"rewriteText\":\""
                                        + longer
                                        + "\"}]}"),
                        List.of(LONGEST));

        assertThat(outcome.rewrites()).containsEntry(1, new QuizCheck.Rewrite(0, longer));
        GeneratedQuestion fixed = QuizCheck.apply(List.of(LONGEST), outcome.rewrites()).get(0);
        assertThat(fixed.choices())
                .containsExactly(longer, LONGEST.choices().get(1), "오답 둘", "오답 셋");
        assertThat(fixed.answerIndex()).isEqualTo(1);
        assertThat(QuizResponseParser.longestOnly(fixed)).isFalse();
    }

    @Test
    void 이슈559_정답_번호_더_짧은_글_겹치는_보기_UNIQUE_아닌_판정의_다시_쓰기는_버린다() {
        String longer = "저장에 실패해도 예외를 삼키고 항상 200 OK와 빈 본문만 돌려줍니다";
        List<String> bad =
                List.of(
                        "{\"no\":1,\"verdict\":\"UNIQUE\",\"reason\":\"r\",\"rewriteChoice\":2,\"rewriteText\":\""
                                + longer
                                + "\"}",
                        "{\"no\":1,\"verdict\":\"UNIQUE\",\"reason\":\"r\",\"rewriteChoice\":1,\"rewriteText\":\"짧다\"}",
                        "{\"no\":1,\"verdict\":\"UNIQUE\",\"reason\":\"r\",\"rewriteChoice\":3,\"rewriteText\":\"오답"
                            + " 셋\"}",
                        "{\"no\":1,\"verdict\":\"UNIQUE\",\"reason\":\"r\",\"rewriteChoice\":5,\"rewriteText\":\""
                                + longer
                                + "\"}",
                        "{\"no\":1,\"verdict\":\"AMBIGUOUS\",\"reason\":\"r\",\"rewriteChoice\":1,\"rewriteText\":\""
                                + longer
                                + "\"}");
        for (String item : bad) {
            assertThat(
                            QuizCheck.read(json("{\"checks\":[" + item + "]}"), List.of(LONGEST))
                                    .rewrites())
                    .as(item)
                    .isEmpty();
        }
        // 정답이 가장 길지 않은 문항은 다시 쓰지 않는다
        GeneratedQuestion balanced =
                new GeneratedQuestion(null, "질문", List.of("aaaa", "bbbb", "c", "d"), 0, "해설");
        assertThat(
                        QuizCheck.read(
                                        json(
                                                "{\"checks\":[{\"no\":1,\"verdict\":\"UNIQUE\",\"reason\":\"r\","
                                                    + "\"rewriteChoice\":2,\"rewriteText\":\""
                                                        + longer
                                                        + "\"}]}"),
                                        List.of(balanced))
                                .rewrites())
                .isEmpty();
    }
}
