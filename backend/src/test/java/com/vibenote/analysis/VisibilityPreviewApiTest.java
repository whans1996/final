package com.vibenote.analysis;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/** WP-1 AC7 (V2, 결정 9) 공개 전 미리보기: 남에게 보일 선별 파일·가린 값 수·숨는 파일 수. */
class VisibilityPreviewApiTest extends AnalysisTestSupport {

    private void file(
            long analysisId, String path, String layer, boolean selected, String content) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                        + " VALUES (?, ?, ?, ?, SHA2(?, 256))",
                analysisId,
                path,
                layer,
                selected,
                TestBlobs.put(jdbc, content));
    }

    /** 선별 3개(그중 하나에 [REDACTED] 2곳), 선별 밖 5개. */
    private long analysis(long ownerId, String status) {
        long id = insertAnalysis(ownerId, status, null, false, "todo-app");
        file(id, "src/main/java/a/TodoController.java", "controller", true, "class A {}");
        file(
                id,
                "src/main/resources/application.yml",
                "config",
                true,
                "password: [REDACTED]\napi-key: [REDACTED]\n");
        file(id, "src/main/java/a/TodoService.java", "service", true, "class S {}");
        for (int i = 0; i < 5; i++) {
            file(id, "src/test/T" + i + ".java", "test", false, "class T {} // [REDACTED]");
        }
        return id;
    }

    @Test
    void AC7_주인은_선별_파일_목록과_가린_값_수_숨는_파일_수를_받는다() throws Exception {
        long o = createUser("wp1ac7", "JUNIOR");
        long a = analysis(o, "DONE");

        mockMvc.perform(
                        get("/api/analyses/{id}/visibility/preview", a)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files.length()").value(3))
                .andExpect(jsonPath("$.files[0].path").value("src/main/java/a/TodoController.java"))
                .andExpect(jsonPath("$.files[0].layer").value("controller"))
                .andExpect(jsonPath("$.files[0].redactedCount").value(0))
                .andExpect(jsonPath("$.files[0].fileId").isNumber())
                .andExpect(jsonPath("$.files[1].path").value("src/main/resources/application.yml"))
                .andExpect(jsonPath("$.files[1].redactedCount").value(2))
                .andExpect(jsonPath("$.hiddenFileCount").value(5))
                .andExpect(jsonPath("$.redactedCount").value(2));
    }

    @Test
    void AC7_남은_404_비회원은_401_DONE이_아니면_409_삭제는_404() throws Exception {
        long o = createUser("wp1ac7o", "JUNIOR");
        long w = createUser("wp1ac7w", "JUNIOR");
        long done = analysis(o, "DONE");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", done);
        long running = analysis(o, "EXPLAINING");

        mockMvc.perform(
                        get("/api/analyses/{id}/visibility/preview", done)
                                .header(HttpHeaders.AUTHORIZATION, bearer(w)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get("/api/analyses/{id}/visibility/preview", done))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
        mockMvc.perform(
                        get("/api/analyses/{id}/visibility/preview", running)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_006"));

        // 삭제한 분석은 주인에게도 404 (리뷰 권장)
        mockMvc.perform(
                        delete("/api/analyses/{id}", done)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().is2xxSuccessful());
        mockMvc.perform(
                        get("/api/analyses/{id}/visibility/preview", done)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }
}
