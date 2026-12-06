package com.vibenote.common.og;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * 공유 미리보기 OG HTML (docs/specs/WP-12b-shell.md AC25~AC29). 봇이 받는 메타만 담은 HTML이라 공통 JSON 응답 형식을 쓰지
 * 않는다. 공개 판정은 WP-1 비회원 공개 분석 규칙(공개·DONE·주인 ACTIVE·미삭제)을 그대로 쓰고 토큰은 보지 않는다.
 */
@TestPropertySource(properties = "app.public-base-url=https://vibe.example.org/")
class OgControllerTest extends IntegrationTestBase {

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void cleanUpUsers() {
        jdbc.update("DELETE FROM users WHERE email LIKE '%@og.test'");
    }

    private long createUser(String name) {
        return userService.signup(new SignupRequest(name + "@og.test", "vibe1234", name, "JUNIOR"));
    }

    private String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    private long insertAnalysis(long userId, String status, String title) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status) VALUES (?, ?, 'ZIP', ?, ?, 'BEGINNER', ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                title,
                title,
                status);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    private static final String BASE = "https://vibe.example.org";
    private static final String SUMMARY =
            "Spring Boot와 MyBatis로 할 일 목록을 저장·조회하는 REST API입니다. 컨트롤러가 요청을 받아 서비스에 넘기고"
                    + " 서비스는 매퍼를 불러 DB를 읽고 씁니다. 이 문장은 120자를 넘기기 위해 조금 더 길게 이어 쓴 설명입니다. 끝.";

    private long analysis(long ownerId, String title, String status, boolean isPublic) {
        long id = insertAnalysis(ownerId, status, title);
        jdbc.update(
                "UPDATE analyses SET is_public = ?, overview = JSON_OBJECT('summary', ?,"
                        + " 'techStack', JSON_ARRAY(), 'layers', JSON_ARRAY(), 'readingOrder',"
                        + " JSON_ARRAY(), 'apis', JSON_ARRAY()) WHERE id = ?",
                isPublic,
                SUMMARY,
                id);
        return id;
    }

    private String html(MockHttpServletRequestBuilder req) throws Exception {
        return mockMvc.perform(req)
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/html;charset=UTF-8"))
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private String siteHtml() throws Exception {
        return html(get("/api/og/site"));
    }

    private static String meta(String property, String content) {
        String attr = property.startsWith("og:") ? "property" : "name";
        return "<meta " + attr + "=\"" + property + "\" content=\"" + content + "\">";
    }

    @Test
    void AC25_공개_분석은_제목_요약_주소_대표_이미지를_담은_OG_HTML을_준다() throws Exception {
        long o = createUser("og25");
        long a = analysis(o, "todo-api", "DONE", true);

        String body =
                mockMvc.perform(get("/api/og/analyses/{id}", a))
                        .andExpect(status().isOk())
                        .andExpect(
                                header().string(HttpHeaders.CACHE_CONTROL, "public, max-age=300"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        String description = SUMMARY.substring(0, 120) + "…";
        assertThat(body)
                .startsWith("<!doctype html>")
                .contains("<title>todo-api 분석 · 바이브노트</title>")
                .contains(meta("og:title", "todo-api 분석 · 바이브노트"))
                .contains(meta("og:description", description))
                .contains(meta("description", description))
                .contains(meta("og:url", BASE + "/analyses/" + a))
                .contains(meta("og:image", BASE + "/og-image.png"))
                .contains(meta("og:image:width", "1200"))
                .contains(meta("og:image:height", "630"))
                .contains(meta("og:type", "website"))
                .contains(meta("og:site_name", "바이브노트"))
                .contains(meta("twitter:card", "summary_large_image"))
                .contains("<link rel=\"canonical\" href=\"" + BASE + "/analyses/" + a + "\">")
                .doesNotContain("<script");
    }

    @Test
    void AC25_제목이_없으면_프로젝트_이름을_쓰고_요약이_120자_이하면_그대로다() throws Exception {
        long o = createUser("og25b");
        long a = analysis(o, "todo-api", "DONE", true);
        jdbc.update(
                "UPDATE analyses SET title = NULL, project_name = 'my-proj',"
                        + " overview = JSON_SET(overview, '$.summary', '짧은 요약') WHERE id = ?",
                a);

        assertThat(html(get("/api/og/analyses/{id}", a)))
                .contains(meta("og:title", "my-proj 분석 · 바이브노트"))
                .contains(meta("og:description", "짧은 요약"));
    }

    @Test
    void AC26_비공개_삭제_없음_DONE_아님_탈퇴한_주인_분석은_모두_사이트_기본_OG와_같다() throws Exception {
        long o = createUser("og26");
        long gone = createUser("og26g");
        long privateOne = analysis(o, "secret-proj", "DONE", false);
        long running = analysis(o, "running-proj", "EXPLAINING", true);
        long deleted = analysis(o, "deleted-proj", "DONE", true);
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);
        long orphan = analysis(gone, "gone-proj", "DONE", true);
        jdbc.update("UPDATE users SET status = 'WITHDRAWN' WHERE id = ?", gone);

        String site = siteHtml();
        assertThat(site)
                .contains(meta("og:title", "바이브노트 — AI가 쓴 코드를 내 지식으로"))
                .contains(meta("og:url", BASE + "/"));
        for (Object id : new Object[] {privateOne, running, deleted, orphan, 999_999_999L, "abc"}) {
            String body = html(get("/api/og/analyses/{id}", id));
            assertThat(body).as("id=%s", id).isEqualTo(site);
        }
    }

    @Test
    void AC26_주인이_토큰을_보내도_비공개_분석은_사이트_기본이다() throws Exception {
        long o = createUser("og26t");
        long a = analysis(o, "secret-proj", "DONE", false);

        assertThat(
                        html(
                                get("/api/og/analyses/{id}", a)
                                        .header(HttpHeaders.AUTHORIZATION, bearer(o))))
                .isEqualTo(siteHtml())
                .doesNotContain("secret-proj");
    }

    @Test
    void AC27_프로필은_닉네임과_소개_앞_120자를_쓰고_이메일은_넣지_않는다() throws Exception {
        long u = createUser("og27");
        jdbc.update("UPDATE users SET bio = ? WHERE id = ?", SUMMARY, u);

        String body = html(get("/api/og/users/{id}", u));

        assertThat(body)
                .contains(meta("og:title", "og27 · 바이브노트"))
                .contains(meta("og:description", SUMMARY.substring(0, 120) + "…"))
                .contains(meta("og:url", BASE + "/users/" + u))
                .doesNotContain("@og.test")
                .doesNotContain("JUNIOR");
    }

    @Test
    void AC27_소개가_없으면_기본_문구이고_탈퇴_없는_회원은_사이트_기본이다() throws Exception {
        long u = createUser("og27b");
        long gone = createUser("og27g");
        jdbc.update("UPDATE users SET status = 'WITHDRAWN' WHERE id = ?", gone);

        assertThat(html(get("/api/og/users/{id}", u)))
                .contains(meta("og:description", "바이브노트에서 내 프로젝트를 설명할 수 있게 공부하고 있어요."));
        String site = siteHtml();
        assertThat(html(get("/api/og/users/{id}", gone))).isEqualTo(site);
        assertThat(html(get("/api/og/users/{id}", 999_999_999L))).isEqualTo(site);
    }

    @Test
    void AC28_닉네임_제목_요약의_꺾쇠_따옴표_앰퍼샌드는_이스케이프된다() throws Exception {
        long o = createUser("og28");
        long a = analysis(o, "<script>alert(\"x\")</script>&p", "DONE", true);
        jdbc.update(
                "UPDATE analyses SET overview = JSON_SET(overview, '$.summary', ?) WHERE id = ?",
                "\"><script>bad()</script> & 'q'",
                a);

        String body = html(get("/api/og/analyses/{id}", a));

        assertThat(body)
                .doesNotContain("<script")
                .contains(
                        meta(
                                "og:title",
                                "&lt;script&gt;alert(&quot;x&quot;)&lt;/script&gt;&amp;p 분석 ·"
                                        + " 바이브노트"))
                .contains("&quot;&gt;&lt;script&gt;bad()&lt;/script&gt; &amp; &#39;q&#39;");
    }

    @Test
    void AC28_프로필의_닉네임과_소개도_이스케이프된다() throws Exception {
        long u = createUser("og28u");
        jdbc.update(
                "UPDATE users SET nickname = ?, bio = ? WHERE id = ?",
                "<b>\"n&\"</b>",
                "\"><script>bad()</script> & 'q'",
                u);

        String body = html(get("/api/og/users/{id}", u));

        assertThat(body)
                .doesNotContain("<script")
                .doesNotContain("<b>")
                .contains(meta("og:title", "&lt;b&gt;&quot;n&amp;&quot;&lt;/b&gt; · 바이브노트"))
                .contains("&quot;&gt;&lt;script&gt;bad()&lt;/script&gt; &amp; &#39;q&#39;");
    }

    @Test
    void AC29_사이트_기본_OG는_이미지와_설명을_담고_공개로_열린다() throws Exception {
        String body = siteHtml();

        assertThat(body)
                .contains("<title>바이브노트 — AI가 쓴 코드를 내 지식으로</title>")
                .contains(meta("og:image", BASE + "/og-image.png"))
                .contains(meta("og:type", "website"))
                .contains("<link rel=\"canonical\" href=\"" + BASE + "/\">")
                .doesNotContain("<script");
    }
}
