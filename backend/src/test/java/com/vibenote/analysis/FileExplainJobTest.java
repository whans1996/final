package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.vibenote.analysis.explain.FileExplainJob;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * F-28b AC3~AC5·AC10: 요청 시 파일 설명 작업. PENDING 행을 직접 넣고 {@link FileExplainJob#run}을 부른다. LLM은 mock
 * 프로필(파일 단계 fixture)이고 실패는 spy로 만든다.
 */
class FileExplainJobTest extends AnalysisTestSupport {

    /** {@code llm-fixtures/file/junior.json}의 no 1. */
    static final String FIXTURE_ROLE = "글 목록 조회와 새 글 작성 API를 제공하는 REST 컨트롤러";

    @MockitoSpyBean LlmClient llmClient;

    @Autowired FileExplainJob job;
    @Autowired AnalysisRecovery recovery;

    private long doneAnalysis(long userId) {
        long id = insertAnalysis(userId, "DONE", null, false, "todo-app");
        jdbc.update(
                "UPDATE analyses SET level = 'JUNIOR', progress = 100, overview ="
                        + " '{\"summary\":\"할 일 앱\",\"techStack\":[],\"layers\":[],"
                        + "\"readingOrder\":[],\"apis\":[]}' WHERE id = ?",
                id);
        return id;
    }

    private long pendingFile(long analysisId, String path, boolean selected) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash,"
                        + " explain_status, explain_requested_at) VALUES (?, ?, 'other', ?,"
                        + " SHA2(?, 256), 'PENDING', ?)",
                analysisId,
                path,
                selected,
                TestBlobs.put(jdbc, "public class Dates {}"),
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    private Map<String, Object> fileRow(long fileId) {
        return jdbc.queryForMap("SELECT * FROM analysis_files WHERE id = ?", fileId);
    }

    private static LlmRequest fileStage() {
        return argThat(r -> r != null && r.stage() == LlmStage.FILE);
    }

    @Test
    void AC3_파일_하나로_설명을_만들어_저장하고_DONE이다() throws Exception {
        long userId = createUser("f28bjob3", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = pendingFile(id, "src/util/Dates.java", false);

        job.run(fileId);

        Map<String, Object> row = fileRow(fileId);
        assertThat(row.get("explain_status")).isEqualTo("DONE");
        assertThat(row.get("role")).isEqualTo(FIXTURE_ROLE);
        assertThat((String) row.get("summary")).isNotBlank();
        assertThat(row.get("why_this_way")).isNotNull();
        assertThat(row.get("selected")).isEqualTo(false);

        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient).complete(captor.capture());
        LlmRequest request = captor.getValue();
        assertThat(request.stage()).isEqualTo(LlmStage.FILE);
        assertThat(request.analysisId()).isEqualTo(id);
        assertThat(request.userId()).isEqualTo(userId);
        assertThat(request.prompt()).contains("src/util/Dates.java").contains("할 일 앱");

        mockMvc.perform(
                        get("/api/analyses/{id}/files/{fileId}", id, fileId)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.explainStatus").value("DONE"))
                .andExpect(jsonPath("$.role").value(FIXTURE_ROLE));
        mockMvc.perform(
                        get("/api/analyses/{id}", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.fileCount").value(0))
                .andExpect(jsonPath("$.explainedFileCount").value(0));
    }

    @Test
    void WP5_AC4_요청_설명을_저장하면_캐시된_코드_지도_노드도_새_요약을_보인다() throws Exception {
        // Codex #434: 구조 응답은 DONE 분석마다 캐시되므로 설명 저장 커밋 뒤 그 분석 캐시를 비워야 한다
        long userId = createUser("wp5jobmap", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = pendingFile(id, "src/util/Dates.java", true);
        mockMvc.perform(
                        get("/api/analyses/{id}/structure", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.nodes[0].fileId").value(fileId))
                .andExpect(jsonPath("$.nodes[0].summary").isEmpty());

        job.run(fileId);

        mockMvc.perform(
                        get("/api/analyses/{id}/structure", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.nodes[0].summary").isNotEmpty())
                .andExpect(jsonPath("$.nodes[0].role").value(FIXTURE_ROLE));
    }

    @Test
    void AC4_선별_파일의_설명이_채워지면_explainedFileCount가_1_늘어난다() throws Exception {
        long userId = createUser("f28bjob4", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = pendingFile(id, "web/TodoController.java", true);

        mockMvc.perform(
                        get("/api/analyses/{id}", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.fileCount").value(1))
                .andExpect(jsonPath("$.explainedFileCount").value(0));

        job.run(fileId);

        assertThat(fileRow(fileId).get("explain_status")).isEqualTo("DONE");
        mockMvc.perform(
                        get("/api/analyses/{id}", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.explainedFileCount").value(1));
    }

    @Test
    void AC5_LLM이_형식을_두_번_틀리면_FAILED이고_summary는_NULL이다() {
        long userId = createUser("f28bjob5", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = pendingFile(id, "src/A.java", false);
        doReturn(new LlmResponse("{\"files\":1}", "fake", 0, 0))
                .when(llmClient)
                .complete(fileStage());

        job.run(fileId);

        Map<String, Object> row = fileRow(fileId);
        assertThat(row.get("explain_status")).isEqualTo("FAILED");
        assertThat(row.get("summary")).isNull();
    }

    @Test
    void AC5_LLM이_응답하지_못하면_FAILED다() {
        long userId = createUser("f28bjob5b", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = pendingFile(id, "src/A.java", false);
        doThrow(new BusinessException(ErrorCode.LLM_503)).when(llmClient).complete(fileStage());

        job.run(fileId);

        assertThat(fileRow(fileId).get("explain_status")).isEqualTo("FAILED");
    }

    @Test
    void AC3_PENDING이_아니거나_분석이_삭제돼_행이_없으면_아무것도_하지_않는다() {
        long userId = createUser("f28bjob3b", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = pendingFile(id, "src/A.java", false);
        jdbc.update("UPDATE analysis_files SET explain_status = 'FAILED' WHERE id = ?", fileId);

        job.run(fileId);
        job.run(999_999_999L);

        assertThat(fileRow(fileId).get("explain_status")).isEqualTo("FAILED");
        verify(llmClient, never()).complete(fileStage());
    }

    @Test
    void AC10_재시작_복구는_PENDING인_파일_설명을_FAILED로_바꾼다() {
        long userId = createUser("f28bjob10", "JUNIOR");
        long id = doneAnalysis(userId);
        long pending = pendingFile(id, "src/A.java", false);
        long done = pendingFile(id, "src/B.java", false);
        jdbc.update(
                "UPDATE analysis_files SET explain_status = 'DONE', summary = '설명' WHERE id = ?",
                done);

        recovery.recover();

        assertThat(fileRow(pending).get("explain_status")).isEqualTo("FAILED");
        assertThat(fileRow(done).get("explain_status")).isEqualTo("DONE");
    }
}
