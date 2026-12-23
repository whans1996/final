package com.vibenote.analysis.qa;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** WP-11 K2 출처 검증과 답 본문 표시 다시 매기기 (docs/specs/WP-11-qa-search.md AC21, 9절 ⑩). */
class QaAnswerTest {

    static final List<CodeChunk> PROMPTED =
            List.of(
                    new CodeChunk(1L, "src/A.java", 1, 60, "a"),
                    new CodeChunk(2L, "src/B.java", 1, 60, "b"));

    static QaAnswer answer(String text, int... chunks) {
        List<QaAnswer.RawCitation> citations =
                java.util.Arrays.stream(chunks)
                        .mapToObj(c -> new QaAnswer.RawCitation(c, 1, 2))
                        .toList();
        return new QaAnswer(true, text, citations);
    }

    @Test
    void AC21_출처_표시는_남은_출처_순번으로_다시_매기고_없는_표시는_지운다() {
        QaAnswer.Resolved resolved = answer("B에서 저장합니다 [2]. 참고로 [1] 그리고 [7]", 2).resolve(PROMPTED);

        assertThat(resolved.found()).isTrue();
        assertThat(resolved.citations()).extracting(Citation::path).containsExactly("src/B.java");
        assertThat(resolved.answer()).isEqualTo("B에서 저장합니다 [1]. 참고로 그리고");
    }

    @Test
    void AC21_코드_표기와_코드_블록_안의_대괄호_숫자는_건드리지_않는다() {
        String text =
                "`args[0]`과 `parts[2]`를 씁니다 [2].\n```java\nint x = arr[1];\n```\nitems[0] 끝 [1]";

        QaAnswer.Resolved resolved = answer(text, 2, 1).resolve(PROMPTED);

        assertThat(resolved.answer())
                .isEqualTo(
                        "`args[0]`과 `parts[2]`를 씁니다 [1].\n"
                                + "```java\n"
                                + "int x = arr[1];\n"
                                + "```\n"
                                + "items[0] 끝 [2]");
    }

    @Test
    void UX17_AC36_붙어_있는_출처_표시도_모두_다시_매기고_없는_번호만_지운다() {
        assertThat(answer("저장합니다 [2][1].", 2, 1).resolve(PROMPTED).answer())
                .isEqualTo("저장합니다 [1][2].");
        assertThat(answer("저장합니다[7][2]. 끝 [7][6]", 2).resolve(PROMPTED).answer())
                .isEqualTo("저장합니다[1]. 끝");
    }

    @Test
    void UX17_AC36_붙어_있는_같은_출처_번호는_한_번만_쓴다() {
        assertThat(answer("저장합니다 [2][2].", 2).resolve(PROMPTED).answer()).isEqualTo("저장합니다 [1].");
        assertThat(answer("저장합니다[1][2][1].", 1, 2).resolve(PROMPTED).answer())
                .isEqualTo("저장합니다[1][2].");
    }

    @Test
    void UX17_AC36_이차원_배열_인덱스는_붙어_있어도_출처로_보지_않는다() {
        assertThat(answer("board[2][1]을 봅니다 [2]", 2).resolve(PROMPTED).answer())
                .isEqualTo("board[2][1]을 봅니다 [1]");
    }

    @Test
    void AC21_아주_큰_대괄호_숫자도_예외_없이_그대로_둔다() {
        QaAnswer.Resolved resolved = answer("값은 [99999999999]입니다 [1]", 1).resolve(PROMPTED);

        assertThat(resolved.answer()).isEqualTo("값은 [99999999999]입니다 [1]");
    }
}
