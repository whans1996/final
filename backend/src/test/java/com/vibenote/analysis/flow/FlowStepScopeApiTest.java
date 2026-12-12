package com.vibenote.analysis.flow;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * #468 (결정 D13): 선별 밖 파일 흐름 단계의 경로·줄 범위는 남에게 가리고, 주인에게는 fileId를 붙인다. 남에게 가는 상세 응답에는 주인의 프로젝트·커밋 정보가
 * 없다. 코드는 테스트 안에서 직접 만든다.
 */
class FlowStepScopeApiTest extends FlowTestSupport {

    private long adminController;
    private long selectedController;

    /**
     * 공개 DONE 분석. 1단계는 선별 controller(만들 때 fileId), 2단계는 선별 밖 AdminNoticeController(만들 때 fileId 없음).
     */
    private long publicAnalysis(long owner) {
        long id = analysis(owner, "DONE", "JUNIOR", List.of("POST /api/todos"));
        jdbc.update("UPDATE analyses SET is_public = TRUE, progress = 100 WHERE id = ?", id);
        selectedController =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_files WHERE analysis_id = ? AND layer ="
                                + " 'controller'",
                        Long.class,
                        id);
        adminController = addUnselectedAdmin(id);
        String steps =
                "[{\"no\":1,\"layer\":\"controller\",\"fileId\":%d,\"path\":\"src/main/java/todo/TodoController.java\",\"symbol\":\"TodoController.create\",\"title\":\"요청 받기\",\"description\":\"받는다\"},"
                                .formatted(selectedController)
                        + "{\"no\":2,\"layer\":null,\"fileId\":null,\"path\":\"src/main/java/admin/AdminNoticeController.java\",\"symbol\":\"AdminNoticeController.create\",\"title\":\"공지"
                        + " 만들기\",\"description\":\"공지를 만든다\"}]";
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, summary, steps,"
                        + " created_at) VALUES (?, 'POST /api/todos', 'DONE', '요약', ?, ?)",
                id,
                steps,
                LocalDateTime.now(KST).withNano(0));
        return id;
    }

    @Test
    void 이슈468_AC1_남에게는_선별_밖_파일_단계의_경로_symbol_줄_범위가_없고_글은_있다() throws Exception {
        long owner = createUser("i468a");
        long other = createUser("i468ao");
        long id = publicAnalysis(owner);

        for (String auth : new String[] {bearer(other), null}) {
            var request = get("/api/analyses/{id}/flows", id);
            if (auth != null) {
                request.header(HttpHeaders.AUTHORIZATION, auth);
            }
            mockMvc.perform(request)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].steps[0].fileId").value(selectedController))
                    .andExpect(
                            jsonPath("$[0].steps[0].path")
                                    .value("src/main/java/todo/TodoController.java"))
                    .andExpect(jsonPath("$[0].steps[1].fileId").value(nullValue()))
                    .andExpect(jsonPath("$[0].steps[1].path").value(nullValue()))
                    .andExpect(jsonPath("$[0].steps[1].symbol").value(nullValue()))
                    .andExpect(jsonPath("$[0].steps[1].startLine").value(nullValue()))
                    .andExpect(jsonPath("$[0].steps[1].title").value("공지 만들기"))
                    .andExpect(jsonPath("$[0].steps[1].description").value("공지를 만든다"));
        }
        mockMvc.perform(
                        get("/api/analyses/{id}/explanations", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flows[0].steps[0].path").exists())
                .andExpect(jsonPath("$.flows[0].steps[1].path").value(nullValue()))
                .andExpect(jsonPath("$.flows[0].steps[1].symbol").value(nullValue()))
                .andExpect(jsonPath("$.flows[0].steps[1].fileId").value(nullValue()))
                .andExpect(jsonPath("$.flows[0].steps[1].title").value("공지 만들기"));
    }

    @Test
    void 이슈468_AC1_남에게는_주인이_뺀_파일의_단계도_가린다() throws Exception {
        long owner = createUser("i468b");
        long other = createUser("i468bo");
        long id = publicAnalysis(owner);
        jdbc.update("UPDATE analysis_files SET selected = FALSE WHERE id = ?", selectedController);

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(jsonPath("$[0].steps[0].path").value(nullValue()))
                .andExpect(jsonPath("$[0].steps[0].fileId").value(nullValue()));
        // 주인에게는 그대로다 (WP-5 AC31)
        mockMvc.perform(
                        get("/api/analyses/{id}/flows", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(jsonPath("$[0].steps[0].fileId").value(selectedController))
                .andExpect(jsonPath("$[0].steps[0].startLine").isNumber());
    }

    @Test
    void 이슈468_Codex_흐름을_만든_뒤_주인이_선별에_더한_파일의_단계는_남에게도_보인다() throws Exception {
        long owner = createUser("i468s");
        long other = createUser("i468so");
        long id = publicAnalysis(owner);
        // 만들 때는 선별 밖이라 단계 JSON에 fileId가 없다. 주인이 나중에 설명 대상으로 더한다
        jdbc.update("UPDATE analysis_files SET selected = TRUE WHERE id = ?", adminController);

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].steps[1].fileId").value(adminController))
                .andExpect(
                        jsonPath("$[0].steps[1].path")
                                .value("src/main/java/admin/AdminNoticeController.java"))
                .andExpect(jsonPath("$[0].steps[1].symbol").value("AdminNoticeController.create"));
    }

    @Test
    void 이슈468_AC2_주인에게는_선별_밖_파일_단계에도_fileId와_줄_범위가_붙는다() throws Exception {
        long owner = createUser("i468c");
        long id = publicAnalysis(owner);

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].steps[1].fileId").value(adminController))
                .andExpect(jsonPath("$[0].steps[1].layer").value("controller"))
                .andExpect(
                        jsonPath("$[0].steps[1].path")
                                .value("src/main/java/admin/AdminNoticeController.java"))
                .andExpect(jsonPath("$[0].steps[1].startLine").isNumber());
        mockMvc.perform(
                        get("/api/analyses/{id}/explanations", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(jsonPath("$.flows[0].steps[1].fileId").value(adminController));
        // 저장된 steps JSON은 바뀌지 않는다
        String stored =
                jdbc.queryForObject(
                        "SELECT steps FROM analysis_flows WHERE analysis_id = ?", String.class, id);
        org.assertj.core.api.Assertions.assertThat(stored).contains("\"fileId\": null");
    }

    @Test
    void 이슈468_리뷰_웹_바깥_층_근거도_남에게는_선별_밖_파일을_빼고_주인에게는_fileId를_붙인다() throws Exception {
        long owner = createUser("i468e");
        long other = createUser("i468eo");
        long id = publicAnalysis(owner);
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, summary, steps,"
                        + " created_at) VALUES (?, 'POST /api/admin/notices', 'DONE', '요약', ?, ?)",
                id,
                "[{\"no\":1,\"layer\":null,\"fileId\":null,\"path\":\"src/main/java/admin/AdminNoticeController.java\",\"symbol\":\"AdminNoticeController.create\",\"title\":\"받기\",\"description\":\"받는다\"}]",
                LocalDateTime.now(KST).withNano(0));

        String forOther =
                mockMvc.perform(
                                get("/api/analyses/{id}/flows", id)
                                        .header(HttpHeaders.AUTHORIZATION, bearer(other)))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        org.assertj.core.api.Assertions.assertThat(forOther)
                .doesNotContain("AdminNoticeController");

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(
                        jsonPath("$[1].webLayer.before[0].evidence[0].fileId")
                                .value(adminController))
                .andExpect(
                        jsonPath("$[1].webLayer.before[0].evidence[0].path")
                                .value("src/main/java/admin/AdminNoticeController.java"));
    }

    @Test
    void 이슈468_AC3_남에게_가는_상세_응답에는_프로젝트와_커밋_정보가_없다() throws Exception {
        long owner = createUser("i468d");
        long other = createUser("i468do");
        long id = publicAnalysis(owner);

        mockMvc.perform(
                        get("/api/analyses/{id}", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mine").value(false))
                .andExpect(jsonPath("$.project").value(nullValue()))
                .andExpect(jsonPath("$.version").value(nullValue()));
        mockMvc.perform(get("/api/analyses/{id}", id))
                .andExpect(jsonPath("$.project").value(nullValue()));
        mockMvc.perform(
                        get("/api/analyses/{id}", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(jsonPath("$.project.id").isNumber())
                .andExpect(jsonPath("$.project.name").isString());
    }
}
