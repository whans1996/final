package com.vibenote.seedsource;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.seedsource.PageExtractor.Page;
import org.junit.jupiter.api.Test;

/** 직접 만든 HTML 픽스처만 쓴다 (실제 문서를 복사하지 않는다, spec 7절) */
class PageExtractorTest {

    private static final String LONG = "가".repeat(520);

    @Test
    void AC3_메뉴와_스크립트를_빼고_main의_블록_요소를_단락으로_만든다() {
        Page page =
                PageExtractor.extract(
                        """
                        <html><head><title>t</title><style>.a{}</style></head><body>
                        <header>사이트 머리</header><nav><ul><li>메뉴 1</li></ul></nav>
                        <main>
                          <h1>트랜잭션 관리</h1>
                          <div class="paragraph"><p>선언적 트랜잭션은   프록시로 동작한다.</p></div>
                          <ul><li><p>첫째 항목</p></li><li>둘째 항목</li></ul>
                          <pre><code>@Transactional
                        void save() {}</code></pre>
                          <script>alert(1)</script>
                          <aside>옆 광고</aside>
                        </main>
                        <footer>저작권</footer></body></html>
                        """,
                        null);

        assertThat(page.paragraphs())
                .containsExactly(
                        "트랜잭션 관리",
                        "선언적 트랜잭션은 프록시로 동작한다.",
                        "첫째 항목",
                        "둘째 항목",
                        "@Transactional\nvoid save() {}");
        assertThat(page.fragment()).isEmpty();
    }

    @Test
    void AC3_main이_없으면_article_다음_role_main_그다음_body를_쓴다() {
        assertThat(
                        PageExtractor.extract(
                                        "<body><p>밖</p><article><p>글 본문</p></article></body>", null)
                                .paragraphs())
                .containsExactly("글 본문");
        assertThat(
                        PageExtractor.extract(
                                        "<body><p>밖</p><div role=\"main\"><p>역할"
                                                + " 본문</p></div></body>",
                                        null)
                                .paragraphs())
                .containsExactly("역할 본문");
        assertThat(PageExtractor.extract("<body><p>몸 본문</p></body>", null).paragraphs())
                .containsExactly("몸 본문");
    }

    @Test
    void AC3_조각이_제목이면_그_제목부터_같은_수준_이상의_다음_제목_전까지를_조각_절로_둔다() {
        Page page =
                PageExtractor.extract(
                        """
                        <main>
                          <h2>소개</h2><p>앞 내용</p>
                          <h2 id="rollback">롤백 규칙</h2>
                          <p>기본은 런타임 예외에서 롤백한다.</p>
                          <h3>세부</h3><p>체크 예외는 커밋된다.</p>
                          <h2>다음 절</h2><p>뒤 내용</p>
                        </main>
                        """,
                        "rollback");

        assertThat(page.fragment()).containsExactly(2, 3, 4, 5);
        assertThat(page.paragraphs().get(2)).isEqualTo("롤백 규칙");
        assertThat(page.paragraphs().get(5)).isEqualTo("체크 예외는 커밋된다.");
    }

    @Test
    void AC3_조각이_제목이_아닌_요소면_그_안의_단락을_조각_절로_둔다() {
        Page page =
                PageExtractor.extract(
                        "<main><p>앞</p><div id=\"sec\"><p>안 하나</p><p>안 둘</p></div><p>뒤</p></main>",
                        "sec");

        assertThat(page.fragment()).containsExactly(1, 2);
    }

    @Test
    void AC3_없는_조각은_무시한다() {
        assertThat(PageExtractor.extract("<main><p>본문</p></main>", "none").fragment()).isEmpty();
    }

    @Test
    void AC3_본문이_500자_미만이면_짧음으로_표시한다() {
        assertThat(PageExtractor.extract("<main><p>짧은 본문</p></main>", null).shortText()).isTrue();
        assertThat(PageExtractor.extract("<main><p>" + LONG + "</p></main>", null).shortText())
                .isFalse();
    }

    @Test
    void AC3_아주_긴_단락은_상한에서_자른다() {
        String huge = "나".repeat(PageExtractor.MAX_PARAGRAPH + 100);

        assertThat(
                        PageExtractor.extract("<main><p>" + huge + "</p></main>", null)
                                .paragraphs()
                                .get(0))
                .hasSize(PageExtractor.MAX_PARAGRAPH + 1)
                .endsWith("…");
    }

    @Test
    void AC3_body가_루트면_body에_바로_있는_글자도_단락이다() {
        assertThat(
                        PageExtractor.extract("<body>직접 쓴 글 <b>굵게</b><p>문단</p></body>", null)
                                .paragraphs())
                .containsExactly("직접 쓴 글 굵게", "문단");
    }

    @Test
    void AC3_블록_자식_앞뒤의_글자는_문서_순서대로_따로_단락이_된다() {
        assertThat(PageExtractor.extract("<main>앞 설명<p>중간 근거</p>뒤 설명</main>", null).paragraphs())
                .containsExactly("앞 설명", "중간 근거", "뒤 설명");
    }
}
