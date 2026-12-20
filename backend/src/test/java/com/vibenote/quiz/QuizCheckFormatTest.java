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
}
