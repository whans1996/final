package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vibenote.common.TestBlobs;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * WP-1 AC18 (P11·R3): 비밀 링크 토큰({@code X-Share-Token})으로 비공개 분석의 공개 GET 6개를 남과 같은 범위로 본다. 만료는 {@code
 * expires_at}을 과거로 바꿔 흉내 낸다 (서비스는 Clock 빈 기준으로 비교한다).
 */
class ShareLinkAccessApiTest extends AnalysisTestSupport {

    private static final String HEADER = "X-Share-Token";

    private long selectedFile;
    private long hiddenFile;

    private long id(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    /** 비공개 DONE 분석: 선별 파일·선별 밖 파일·개념 연결·흐름·메모. */
    private long privateAnalysis(long ownerId) {
        long id = insertAnalysis(ownerId, "DONE", null, false, "todo-app");
        jdbc.update(
                "UPDATE analyses SET progress = 100, memo = '주인 메모',"
                        + " overview = '{\"summary\":\"할 일 앱\",\"techStack\":[],\"layers\":[],"
                        + "\"readingOrder\":[],\"apis\":[]}' WHERE id = ?",
                id);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, role, content_hash, summary)"
                    + " VALUES (?, 'web/TodoController.java', 'controller', 'API', SHA2(?, 256),"
                    + " '설명')",
                id,
                TestBlobs.put(jdbc, "class A {}"));
        selectedFile =
                id("SELECT id FROM analysis_files WHERE analysis_id = ? AND selected = TRUE", id);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                    + " VALUES (?, 'src/main/resources/application.yml', 'config', FALSE, SHA2(?,"
                    + " 256))",
                id,
                TestBlobs.put(jdbc, "password: [REDACTED]"));
        hiddenFile =
                id("SELECT id FROM analysis_files WHERE analysis_id = ? AND selected = FALSE", id);
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id) VALUES (?,"
                        + " (SELECT MIN(id) FROM concepts WHERE status = 'PUBLISHED'), ?)",
                id,
                selectedFile);
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, created_at) VALUES"
                        + " (?, 'GET /api/todos', 'PENDING', NOW())",
                id);
        return id;
    }

    private String createLink(long analysisId, long ownerId) throws Exception {
        String json =
                mockMvc.perform(
                                post("/api/analyses/{id}/share-links", analysisId)
                                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"expiresInDays\":7}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    private String[] publicUrls(long id) {
        return new String[] {
            "/api/analyses/" + id,
            "/api/analyses/" + id + "/files",
            "/api/analyses/" + id + "/files/" + selectedFile,
            "/api/analyses/" + id + "/concepts",
            "/api/analyses/" + id + "/flows",
            "/api/analyses/" + id + "/structure"
        };
    }

    private MockHttpServletRequestBuilder as(
            MockHttpServletRequestBuilder req, Long userId, String token) {
        if (userId != null) {
            req = req.header(HttpHeaders.AUTHORIZATION, bearer(userId));
        }
        return token == null ? req : req.header(HEADER, token);
    }

    @Test
    void AC18_current는_토큰의_분석_id와_만료_시각을_준다() throws Exception {
        long o = createUser("wp1ac18c", "JUNIOR");
        long a = privateAnalysis(o);
        String t = createLink(a, o);

        mockMvc.perform(get("/api/share-links/current").header(HEADER, t))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analysisId").value(a))
                .andExpect(jsonPath("$.expiresAt").isString());
        // 헤더 없음·모르는 토큰은 404
        mockMvc.perform(get("/api/share-links/current"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get("/api/share-links/current").header(HEADER, "x".repeat(43)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }

    @Test
    void AC18_비회원과_남은_토큰으로_비공개_분석을_남과_같은_범위로_본다() throws Exception {
        long o = createUser("wp1ac18", "JUNIOR");
        long w = createUser("wp1ac18w", "JUNIOR");
        long a = privateAnalysis(o);
        String t = createLink(a, o);

        for (Long viewer : new Long[] {null, w}) {
            // 토큰 없이는 볼 수 없다
            mockMvc.perform(as(get("/api/analyses/{id}", a), viewer, null))
                    .andExpect(status().isNotFound());
            for (String url : publicUrls(a)) {
                mockMvc.perform(as(get(url), viewer, t)).andExpect(status().isOk());
            }
            mockMvc.perform(as(get("/api/analyses/{id}", a), viewer, t))
                    .andExpect(jsonPath("$.memo").value(nullValue()));
            // AC3 규칙: 선별 밖 파일은 남과 같이 막힌다
            mockMvc.perform(as(get("/api/analyses/{id}/files/{f}", a, hiddenFile), viewer, t))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
            mockMvc.perform(
                            as(get("/api/analyses/{id}/files", a), viewer, t)
                                    .param("selected", "false"))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));
        }
    }

    @Test
    void AC18_만료_취소_다른_분석_삭제_주인_탈퇴면_404() throws Exception {
        long o = createUser("wp1ac18x", "JUNIOR");
        long a = privateAnalysis(o);
        long other = privateAnalysis(o);
        String expired = createLink(a, o);
        String revoked = createLink(a, o);
        String valid = createLink(a, o);
        jdbc.update(
                "UPDATE analysis_share_links SET expires_at = ? WHERE token_hash = SHA2(?, 256)",
                LocalDateTime.now(KST).minusSeconds(5),
                expired);
        long revokedId =
                id("SELECT id FROM analysis_share_links WHERE token_hash = SHA2(?, 256)", revoked);
        mockMvc.perform(
                        delete("/api/analyses/{id}/share-links/{l}", a, revokedId)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isNoContent());

        for (String t : new String[] {expired, revoked}) {
            mockMvc.perform(get("/api/analyses/{id}", a).header(HEADER, t))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
            mockMvc.perform(get("/api/share-links/current").header(HEADER, t))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        }
        // 다른 분석 id에는 통하지 않는다
        mockMvc.perform(get("/api/analyses/{id}", other).header(HEADER, valid))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get("/api/analyses/{id}", a).header(HEADER, valid))
                .andExpect(status().isOk());

        // 주인 탈퇴
        jdbc.update("UPDATE users SET status = 'WITHDRAWN' WHERE id = ?", o);
        mockMvc.perform(get("/api/analyses/{id}", a).header(HEADER, valid))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/share-links/current").header(HEADER, valid))
                .andExpect(status().isNotFound());
        jdbc.update("UPDATE users SET status = 'ACTIVE' WHERE id = ?", o);

        // 삭제
        mockMvc.perform(
                        delete("/api/analyses/{id}", a)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().is2xxSuccessful());
        mockMvc.perform(get("/api/analyses/{id}", a).header(HEADER, valid))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get("/api/share-links/current").header(HEADER, valid))
                .andExpect(status().isNotFound());
    }

    @Test
    void AC18_쓰기_주인_전용_API는_토큰이_있어도_권한이_생기지_않는다() throws Exception {
        long o = createUser("wp1ac18p", "JUNIOR");
        long w = createUser("wp1ac18pw", "JUNIOR");
        long a = privateAnalysis(o);
        String t = createLink(a, o);

        // 비회원: 주인 전용 경로는 401
        for (MockHttpServletRequestBuilder req :
                new MockHttpServletRequestBuilder[] {
                    get("/api/analyses/{id}/status", a),
                    get("/api/analyses/{id}/quiz", a),
                    get("/api/analyses/{id}/share-links", a),
                    patch("/api/analyses/{id}/visibility", a)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"isPublic\":true}"),
                    post("/api/analyses/{id}/flows", a)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"endpoint\":\"GET /api/todos\"}")
                }) {
            mockMvc.perform(req.header(HEADER, t))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTH_401"));
        }
        // 로그인한 남: 토큰이 있어도 남의 분석이다
        mockMvc.perform(
                        patch("/api/analyses/{id}/visibility", a)
                                .header(HttpHeaders.AUTHORIZATION, bearer(w))
                                .header(HEADER, t)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"isPublic\":true}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(
                        get("/api/analyses/{id}/status", a)
                                .header(HttpHeaders.AUTHORIZATION, bearer(w))
                                .header(HEADER, t))
                .andExpect(status().isNotFound());
        mockMvc.perform(
                        get("/api/analyses/{id}/share-links", a)
                                .header(HttpHeaders.AUTHORIZATION, bearer(w))
                                .header(HEADER, t))
                .andExpect(status().isNotFound());
        assertThat(
                        jdbc.queryForObject(
                                "SELECT is_public FROM analyses WHERE id = ?", Boolean.class, a))
                .isFalse();
    }
}
