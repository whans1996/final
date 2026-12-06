package com.vibenote.concept.check;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** WP-13a AC12 보기 글의 이름 가리기 규칙. */
class ConceptCheckMaskerTest {

    @Test
    void AC12_이름_전체와_2자_이상_조각을_가린다() {
        assertThat(ConceptCheckMasker.terms("Base64 인코딩"))
                .containsExactly("Base64 인코딩", "Base64", "인코딩");
        assertThat(ConceptCheckMasker.mask("Base64는 바이너리를 Base64 인코딩으로 바꾼다.", "Base64 인코딩"))
                .isEqualTo("○○는 바이너리를 ○○으로 바꾼다.");
    }

    @Test
    void AC12_영문은_대소문자를_무시한다() {
        assertThat(ConceptCheckMasker.mask("jwt와 JWT, Jwt 모두", "JWT 인증"))
                .isEqualTo("○○와 ○○, ○○ 모두");
    }

    @Test
    void AC12_구분자로_나눈다_그리고_1자_조각은_가리지_않는다() {
        assertThat(ConceptCheckMasker.terms("CI/CD (지속 통합·배포), A"))
                .containsExactly("CI/CD (지속 통합·배포), A", "CI", "CD", "지속", "통합", "배포");
        assertThat(ConceptCheckMasker.mask("A 등급의 CI 서버", "CI/CD (지속 통합·배포), A"))
                .isEqualTo("A 등급의 ○○ 서버");
    }

    @Test
    void AC12_보기_카드와_묻는_카드의_이름을_함께_가린다() {
        assertThat(ConceptCheckMasker.mask("해시 함수는 Base64와 다르다.", "해시 함수", "Base64 인코딩"))
                .isEqualTo("○○는 ○○와 다르다.");
    }

    @Test
    void AC12_가릴_말이_없거나_글이_비면_그대로다() {
        assertThat(ConceptCheckMasker.mask("그대로", " ")).isEqualTo("그대로");
        assertThat(ConceptCheckMasker.mask("", "JWT")).isEmpty();
        assertThat(ConceptCheckMasker.mask("a.b+c", "a.b")).isEqualTo("○○+c");
    }
}
