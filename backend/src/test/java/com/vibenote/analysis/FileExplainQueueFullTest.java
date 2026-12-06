package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.explain.FileExplainExecutorConfig;
import com.vibenote.common.TestBlobs;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpHeaders;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * F-28b AC5: 실행기 큐가 가득 차면 요청은 202로 접수되지만 커밋 뒤 그 파일이 FAILED로 저장된다. FAILED 표시는 커밋 이후 콜백에서 새 트랜잭션으로 써야
 * 남는다 (reviewer 지적, {@code FileExplainRequestService#markFailed}).
 */
class FileExplainQueueFullTest extends AnalysisTestSupport {

    @MockitoBean(name = FileExplainExecutorConfig.EXECUTOR)
    ThreadPoolTaskExecutor executor;

    @Test
    void AC5_실행기가_가득_차면_202_뒤_파일이_FAILED로_저장된다() throws Exception {
        doThrow(new TaskRejectedException("가득 참")).when(executor).execute(any(Runnable.class));
        long userId = createUser("f28bqfull", "JUNIOR");
        long id = insertAnalysis(userId, "DONE", null, false, "todo-app");
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                        + " VALUES (?, 'src/A.java', 'other', FALSE, SHA2(?, 256))",
                id,
                TestBlobs.put(jdbc, "class A {}"));
        long fileId =
                jdbc.queryForObject(
                        "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, id);

        mockMvc.perform(
                        post("/api/analyses/{id}/files/{fileId}/explanation", id, fileId)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.explainStatus").value("PENDING"));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT explain_status FROM analysis_files WHERE id = ?",
                                String.class,
                                fileId))
                .isEqualTo("FAILED");
    }
}
