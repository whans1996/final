package com.vibenote.analysis;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * WP-1 공개 분석의 파일 범위(V2)와 비회원 공개 GET(B9) (docs/specs/WP-1-visibility-security.md AC3~AC5). 공개 전환은
 * SQL이 아니라 {@code PATCH /visibility}로 한다 (점검 문서 V2 "SQL로 직접 넣음" 공백).
 */
class PublicAnalysisAccessApiTest extends AnalysisTestSupport {

    private long selectedFile;
    private long hiddenFile;

    private long id(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    /** 선별 파일 f1·선별 밖 파일 f2, 개념 연결·흐름이 있는 DONE 분석. 공개 여부는 주인이 PATCH로 바꾼다. */
    private long analysis(long ownerId, boolean makePublic) throws Exception {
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
        if (makePublic) {
            mockMvc.perform(
                            patch("/api/analyses/{id}/visibility", id)
                                    .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"isPublic\":true}"))
                    .andExpect(status().isOk());
        }
        return id;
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

    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder req, Long userId) {
        return userId == null ? req : req.header(HttpHeaders.AUTHORIZATION, bearer(userId));
    }

    @Test
    void AC3_남과_비회원은_공개_분석의_선별_밖_파일을_받지_못하고_주인은_받는다() throws Exception {
        long o = createUser("wp1ac3", "JUNIOR");
        long w = createUser("wp1ac3w", "JUNIOR");
        long a = analysis(o, true);

        for (Long viewer : new Long[] {w, null}) {
            mockMvc.perform(as(get("/api/analyses/{id}/files/{f}", a, hiddenFile), viewer))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
            mockMvc.perform(
                            as(get("/api/analyses/{id}/files", a), viewer)
                                    .param("selected", "false"))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));
            mockMvc.perform(as(get("/api/analyses/{id}/files/{f}", a, selectedFile), viewer))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").value("class A {}"));
        }

        // 주인은 F-28b AC1·AC2 그대로
        mockMvc.perform(as(get("/api/analyses/{id}/files/{f}", a, hiddenFile), o))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("password: [REDACTED]"));
        mockMvc.perform(as(get("/api/analyses/{id}/files", a), o).param("selected", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(hiddenFile));
    }

    /**
     * 토큰을 보냈는데 만료·위조면 비회원으로 내리지 않고 401 AUTH_401을 준다. 주인이 만료된 Access 토큰으로 남 취급(선별 밖 404·비공개 404)을 받아
     * 재발급 기회를 잃지 않게 한다 (PR #374 Codex 리뷰). 토큰이 없으면 비회원 그대로다.
     */
    @Test
    void AC3_분석_공개_GET에_잘못된_토큰을_보내면_비회원이_아니라_401이다() throws Exception {
        long o = createUser("wp1ac3t", "JUNIOR");
        long a = analysis(o, true);
        long priv = analysis(o, false);
        String bad = "Bearer expired.or.forged";

        for (String url : publicUrls(a)) {
            mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bad))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTH_401"));
        }
        mockMvc.perform(
                        get("/api/analyses/{id}/files/{f}", a, hiddenFile)
                                .header(HttpHeaders.AUTHORIZATION, bad))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/analyses/{id}", priv).header(HttpHeaders.AUTHORIZATION, bad))
                .andExpect(status().isUnauthorized());
        // 토큰이 없으면 비회원 (AC4)
        mockMvc.perform(get("/api/analyses/{id}", a)).andExpect(status().isOk());
    }

    @Test
    void AC4_비회원은_공개_DONE_분석의_GET_6개를_로그인한_남과_같게_본다() throws Exception {
        long o = createUser("wp1ac4", "JUNIOR");
        long w = createUser("wp1ac4w", "JUNIOR");
        long a = analysis(o, true);

        for (String url : publicUrls(a)) {
            String asMember =
                    mockMvc.perform(as(get(url), w))
                            .andExpect(status().isOk())
                            .andReturn()
                            .getResponse()
                            .getContentAsString();
            mockMvc.perform(get(url))
                    .andExpect(status().isOk())
                    .andExpect(content().json(asMember));
        }
        mockMvc.perform(get("/api/analyses/{id}", a))
                .andExpect(jsonPath("$.mine").value(false))
                .andExpect(jsonPath("$.memo").value(nullValue()))
                .andExpect(jsonPath("$.overview.summary").value("할 일 앱"));
    }

    @Test
    void AC4_비회원은_비공개_진행중_삭제_주인탈퇴_분석에_404를_받는다() throws Exception {
        long o = createUser("wp1ac4n", "JUNIOR");
        long hidden = analysis(o, false);
        long hiddenSelected = selectedFile;
        long running = analysis(o, true);
        long runningSelected = selectedFile;
        jdbc.update("UPDATE analyses SET status = 'EXPLAINING' WHERE id = ?", running);
        long deleted = analysis(o, true);
        long deletedSelected = selectedFile;
        mockMvc.perform(
                        delete("/api/analyses/{id}", deleted)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isNoContent());
        long gone = createUser("wp1ac4g", "JUNIOR");
        long withdrawn = analysis(gone, true);
        long withdrawnSelected = selectedFile;
        jdbc.update("UPDATE users SET status = 'WITHDRAWN' WHERE id = ?", gone);

        long[][] cases = {
            {hidden, hiddenSelected},
            {running, runningSelected},
            {deleted, deletedSelected},
            {withdrawn, withdrawnSelected}
        };
        for (long[] c : cases) {
            selectedFile = c[1];
            for (String url : publicUrls(c[0])) {
                mockMvc.perform(get(url))
                        .andExpect(status().isNotFound())
                        .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
            }
        }
    }

    @Test
    void AC5_비회원은_쓰기와_주인_전용_API에_401을_받는다() throws Exception {
        long o = createUser("wp1ac5", "JUNIOR");
        long a = analysis(o, true);

        MockHttpServletRequestBuilder[] requests = {
            post("/api/analyses/{id}/flows", a)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"endpoints\":[{\"method\":\"GET\",\"path\":\"/api/todos\"}]}"),
            post("/api/analyses/{id}/files/{f}/explanation", a, hiddenFile),
            patch("/api/analyses/{id}/visibility", a)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"isPublic\":false}"),
            patch("/api/analyses/{id}", a)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"x\"}"),
            delete("/api/analyses/{id}", a),
            get("/api/analyses/{id}/status", a),
            get("/api/analyses/{id}/changes", a),
            get("/api/analyses/{id}/quiz", a),
            get("/api/analyses"),
            get("/api/analyses/{id}/visibility/preview", a)
        };
        for (MockHttpServletRequestBuilder req : requests) {
            mockMvc.perform(req)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTH_401"));
        }
    }
}
