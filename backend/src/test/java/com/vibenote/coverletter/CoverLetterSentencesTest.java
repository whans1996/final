package com.vibenote.coverletter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** WP-9 1.3절 문장 나누기 (서버가 정한다). */
class CoverLetterSentencesTest {

    @Test
    void 줄바꿈과_마침표_느낌표_물음표_뒤_공백에서_나눈다() {
        assertThat(CoverLetterSentences.split("첫 문장입니다. 둘째인가요? 셋째!\n넷째 줄\n\n  다섯째.  "))
                .containsExactly("첫 문장입니다.", "둘째인가요?", "셋째!", "넷째 줄", "다섯째.");
    }

    @Test
    void 숫자_사이_점과_줄임표에서는_나누지_않는다() {
        assertThat(CoverLetterSentences.split("응답을 3.5초에서 1.2초로 줄였습니다... 그 뒤로 안정적입니다."))
                .containsExactly("응답을 3.5초에서 1.2초로 줄였습니다... 그 뒤로 안정적입니다.");
    }

    @Test
    void 빈_글은_빈_목록이다() {
        assertThat(CoverLetterSentences.split("  \n ")).isEmpty();
        assertThat(CoverLetterSentences.split(null)).isEmpty();
    }
}
