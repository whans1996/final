package com.vibenote.seedsource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.vibenote.seedsource.SentenceSplitter.Sentence;
import java.util.List;
import org.junit.jupiter.api.Test;

class SentenceSplitterTest {

    private static SeedCard card(String body) {
        return SeedCard.parse(
                "spring/sample",
                """
                ---
                name: 샘플
                category: spring
                difficulty: JUNIOR
                reference: https://docs.spring.io/spring-framework/reference/
                ---

                ## summary

                요약 첫 문장이다. 요약 둘째 문장이다.

                ## body

                %s

                ## example

                ```java
                int a = 1;
                ```
                """
                        .formatted(body));
    }

    @Test
    void AC1_코드_블록과_제목_줄과_표_구분_줄은_빼고_목록_항목을_줄_단위로_나눈다() {
        List<Sentence> sentences =
                SentenceSplitter.split(
                        card(
                                """
                                ## 핵심
                                - 첫째 항목은 서비스 계층에 붙인다.
                                - 둘째 항목은 읽기 전용으로 둔다

                                ```java
                                // 이 주석. 문장 아님.
                                ```

                                | 속성 이름 | 속성의 뜻 |
                                |---|---|
                                | readOnly | 읽기 전용 힌트 |
                                """));

        assertThat(sentences)
                .extracting(Sentence::section, Sentence::no, Sentence::text)
                .containsExactly(
                        tuple("summary", 1, "요약 첫 문장이다."),
                        tuple("summary", 2, "요약 둘째 문장이다."),
                        tuple("body", 3, "첫째 항목은 서비스 계층에 붙인다."),
                        tuple("body", 4, "둘째 항목은 읽기 전용으로 둔다"),
                        tuple("body", 5, "속성 이름 / 속성의 뜻"),
                        tuple("body", 6, "readOnly / 읽기 전용 힌트"));
    }

    @Test
    void AC1_인라인_코드와_약어와_숫자에서는_나누지_않는다() {
        assertThat(SentenceSplitter.splitLine("`a. b`를 쓴다. 예를 들어 e.g. 이런 경우다. 버전 1.5 이상에서 된다!"))
                .containsExactly("`a. b`를 쓴다.", "예를 들어 e.g. 이런 경우다.", "버전 1.5 이상에서 된다!");
    }

    @Test
    void AC1_닫는_따옴표와_괄호까지_문장에_넣는다() {
        assertThat(SentenceSplitter.splitLine("\"모두 성공한다.\" 다음 문장이다 (괄호 안이다.) 끝."))
                .containsExactly("\"모두 성공한다.\"", "다음 문장이다 (괄호 안이다.)", "끝.");
    }

    @Test
    void AC1_8자_미만_조각은_앞_문장에_붙이고_첫_조각이면_다음_문장에_붙인다() {
        assertThat(SentenceSplitter.splitText("짧다. 이 문장은 충분히 길다. 예: 끝."))
                .containsExactly("짧다. 이 문장은 충분히 길다. 예: 끝.");
        assertThat(SentenceSplitter.splitText("이 문장은 충분히 길다.\n- 짧음"))
                .containsExactly("이 문장은 충분히 길다. 짧음");
    }

    @Test
    void AC1_수준별_절도_판정_대상이고_절_순서는_고정이다() {
        SeedCard c =
                SeedCard.parse(
                        "java/x",
                        """
                        ---
                        name: x
                        category: java
                        difficulty: JUNIOR
                        reference: https://docs.oracle.com/
                        ---

                        ## summary

                        요약 문장은 여기에 있다.

                        ## body

                        본문 문장은 여기에 있다.

                        ## body-junior

                        주니어 본문 문장이다.

                        ## summary-beginner

                        입문 요약 문장이다.

                        ## example

                        ```text
                        x
                        ```
                        """);

        assertThat(SentenceSplitter.split(c))
                .extracting(Sentence::section)
                .containsExactly("summary", "body", "summary-beginner", "body-junior");
    }

    @Test
    void AC1_본문의_한글_소제목은_절이_아니라_본문에_남는다() {
        SeedCard c = card("## 주의\n- 내부 호출에는 적용되지 않는다.");

        assertThat(c.sections()).containsOnlyKeys("summary", "body", "example");
        assertThat(c.sections().get("body")).startsWith("## 주의");
    }

    @Test
    void AC1_코드_블록_안의_정보_문자열이_붙은_펜스_줄은_닫는_줄이_아니다() {
        assertThat(
                        SentenceSplitter.splitText(
                                "````markdown\n```java\n코드 안의 문장이다.\n```\n````\n밖의 문장은 여기 있다."))
                .containsExactly("밖의 문장은 여기 있다.");
        assertThat(SentenceSplitter.splitText("```\n```java 안\n아직 코드 안이다.\n```\n밖의 문장은 여기 있다."))
                .containsExactly("밖의 문장은 여기 있다.");
    }

    @Test
    void AC1_짝이_없는_백틱은_인라인_코드로_보지_않는다() {
        assertThat(SentenceSplitter.splitLine("백틱 ` 하나가 있는 문장이다. 다음 문장이다."))
                .containsExactly("백틱 ` 하나가 있는 문장이다.", "다음 문장이다.");
    }

    @Test
    void AC1_닫는_펜스_뒤의_NBSP는_공백이고_info에_백틱이_있으면_펜스가_아니다() {
        assertThat(SentenceSplitter.splitText("```\n코드 안이다.\n```\u00A0\n밖의 문장은 여기 있다."))
                .containsExactly("밖의 문장은 여기 있다.");
        assertThat(SentenceSplitter.splitText("```a` 이 줄은 펜스가 아니다.\n다음 문장도 여기 있다."))
                .containsExactly("```a` 이 줄은 펜스가 아니다.", "다음 문장도 여기 있다.");
    }

    @Test
    void AC1_백틱_여러_개로_감싼_인라인_코드_안에서도_나누지_않는다() {
        assertThat(
                        SentenceSplitter.splitLine(
                                "``first identifier. second identifier`` 뒤 문장이다. 다음 문장이다."))
                .containsExactly("``first identifier. second identifier`` 뒤 문장이다.", "다음 문장이다.");
        assertThat(SentenceSplitter.splitLine("``a ` b. c`` 문장이다. 끝 문장이다."))
                .containsExactly("``a ` b. c`` 문장이다.", "끝 문장이다.");
    }
}
