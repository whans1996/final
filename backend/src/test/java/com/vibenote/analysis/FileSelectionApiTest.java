package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.explain.FileExplainJob;
import com.vibenote.common.TestBlobs;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-5 AC30·AC31: 분석 뒤 파일 넣기·빼기 ({@code PATCH /api/analyses/{id}/files/{fileId}}). 설명 작업은 가짜로 두어
 * 접수만 본다.
 */
class FileSelectionApiTest extends AnalysisTestSupport {

    @MockitoBean FileExplainJob job;

    private long analysis(long userId, String status) {
        long id = insertAnalysis(userId, status, null, false, "todo-app");
        jdbc.update(
                "UPDATE analyses SET level = 'JUNIOR', overview = '{\"summary\":\"할 일 앱\","
                        + "\"techStack\":[],\"layers\":[],\"readingOrder\":[],\"apis\":[]}'"
                        + " WHERE id = ?",
                id);
        return id;
    }

    private long insertFile(long analysisId, String path, boolean selected, String summary) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash,"
                        + " summary) VALUES (?, ?, 'other', ?, SHA2(?, 256), ?)",
                analysisId,
                path,
                selected,
                TestBlobs.put(jdbc, "class X {}"),
                summary);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    private void selectedFiles(long analysisId, int count) {
        for (int i = 0; i < count; i++) {
            insertFile(analysisId, "src/S" + i + ".java", true, "설명");
        }
    }

    private Map<String, Object> fileRow(long fileId) {
        return jdbc.queryForMap("SELECT * FROM analysis_files WHERE id = ?", fileId);
    }

    private ResultActions select(long analysisId, long fileId, long userId, String body)
            throws Exception {
        return mockMvc.perform(
                patch("/api/analyses/{id}/files/{fileId}", analysisId, fileId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    @Test
    void WP5_AC30_설명_없는_선별_밖_파일을_넣으면_선별에_들고_설명을_요청한다() throws Exception {
        long userId = createUser("wp5ac30a", "JUNIOR");
        long id = analysis(userId, "DONE");
        selectedFiles(id, 29);
        long fileId = insertFile(id, "src/util/Dates.java", false, null);

        select(id, fileId, userId, "{\"selected\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(fileId))
                .andExpect(jsonPath("$.selected").value(true))
                .andExpect(jsonPath("$.explainStatus").value("PENDING"));

        Map<String, Object> row = fileRow(fileId);
        assertThat(row.get("selected")).isEqualTo(true);
        assertThat(row.get("explain_status")).isEqualTo("PENDING");
        assertThat(row.get("explain_requested_at")).isNotNull();
        verify(job, timeout(2000).times(1)).run(fileId);
        mockMvc.perform(
                        get("/api/analyses/{id}", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.fileCount").value(30));
    }

    @Test
    void WP5_AC30_설명이_이미_있으면_한도를_쓰지_않고_선별만_바뀐다() throws Exception {
        long userId = createUser("wp5ac30b", "JUNIOR");
        long id = analysis(userId, "DONE");
        selectedFiles(id, 2);
        long fileId = insertFile(id, "src/util/Dates.java", false, "날짜 도우미");

        select(id, fileId, userId, "{\"selected\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selected").value(true))
                .andExpect(jsonPath("$.explainStatus").isEmpty());

        assertThat(fileRow(fileId).get("explain_requested_at")).isNull();
        verify(job, never()).run(anyLong());
    }

    @Test
    void WP5_AC30_오늘_파일_설명_한도를_다_썼으면_429이고_선별은_그대로다() throws Exception {
        long userId = createUser("wp5ac30c", "JUNIOR");
        long id = analysis(userId, "DONE");
        selectedFiles(id, 2);
        for (int i = 0; i < 20; i++) {
            long used = insertFile(id, "used/U" + i + ".java", false, null);
            jdbc.update(
                    "UPDATE analysis_files SET explain_status = 'DONE', explain_requested_at = ?"
                            + " WHERE id = ?",
                    LocalDateTime.now(KST).withNano(0),
                    used);
        }
        long fileId = insertFile(id, "src/util/Dates.java", false, null);

        select(id, fileId, userId, "{\"selected\":true}")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ANALYSIS_011"));

        assertThat(fileRow(fileId).get("selected")).isEqualTo(false);
        verify(job, never()).run(anyLong());
    }

    @Test
    void WP5_AC31_선별이_30개면_넣기는_409_ANALYSIS_025() throws Exception {
        long userId = createUser("wp5ac31a", "JUNIOR");
        long id = analysis(userId, "DONE");
        selectedFiles(id, 30);
        long fileId = insertFile(id, "src/util/Dates.java", false, "설명");

        select(id, fileId, userId, "{\"selected\":true}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_025"))
                .andExpect(jsonPath("$.message").value("분석 파일은 30개까지 고를 수 있어요. 다른 파일을 먼저 빼 주세요."));
        assertThat(fileRow(fileId).get("selected")).isEqualTo(false);
    }

    @Test
    void WP5_AC31_빼기는_200이고_설명은_남으며_마지막_하나는_409_ANALYSIS_026() throws Exception {
        long userId = createUser("wp5ac31b", "JUNIOR");
        long id = analysis(userId, "DONE");
        long first = insertFile(id, "src/A.java", true, "A 설명");
        long second = insertFile(id, "src/B.java", true, "B 설명");

        select(id, first, userId, "{\"selected\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selected").value(false))
                .andExpect(jsonPath("$.summary").value("A 설명"));
        assertThat(fileRow(first).get("selected")).isEqualTo(false);
        assertThat(fileRow(first).get("summary")).isEqualTo("A 설명");

        select(id, second, userId, "{\"selected\":false}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_026"));
        assertThat(fileRow(second).get("selected")).isEqualTo(true);
    }

    @Test
    void WP5_AC31_이미_그_상태면_바꾸지_않고_200() throws Exception {
        long userId = createUser("wp5ac31c", "JUNIOR");
        long id = analysis(userId, "DONE");
        long only = insertFile(id, "src/A.java", true, "A 설명");

        select(id, only, userId, "{\"selected\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selected").value(true));
        verify(job, never()).run(anyLong());
    }

    @Test
    void WP5_AC31_남의_분석은_404_DONE_아니면_409_ANALYSIS_009_selected_없으면_400() throws Exception {
        long userId = createUser("wp5ac31d", "JUNIOR");
        long other = createUser("wp5ac31e", "JUNIOR");
        long id = analysis(userId, "DONE");
        long fileId = insertFile(id, "src/A.java", false, "A");
        insertFile(id, "src/B.java", true, "B");
        long running = analysis(userId, "EXPLAINING");
        long runningFile = insertFile(running, "src/A.java", false, "A");

        select(id, fileId, other, "{\"selected\":true}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        select(id, 999_999_999L, userId, "{\"selected\":true}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
        select(running, runningFile, userId, "{\"selected\":true}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_009"));
        select(id, fileId, userId, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        assertThat(fileRow(fileId).get("selected")).isEqualTo(false);
    }
}
