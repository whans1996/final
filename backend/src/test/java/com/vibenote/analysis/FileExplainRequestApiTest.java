package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.explain.FileExplainJob;
import com.vibenote.analysis.explain.FileExplainRequestService;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.exception.BusinessException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * F-28b AC3·AC5~AC9: 요청 시 파일 설명 접수·권한·하루 한도·동시 요청·사용량. 설명 작업({@link FileExplainJob})은 가짜로 두어 접수와
 * 상태만 본다 (실제 설명 저장은 {@link FileExplainJobTest}). 시연 계정 ID({@code EXEMPT_USER_IDS[1]})는 {@code
 * IntegrationTestBase} 설정에 있다.
 */
class FileExplainRequestApiTest extends AnalysisTestSupport {

    static final String LIMIT_MESSAGE = "오늘 파일 설명 횟수(20회)를 모두 썼습니다. 내일 다시 받을 수 있어요.";

    @MockitoBean FileExplainJob job;

    @Autowired FileExplainRequestService requestService;

    private long doneAnalysis(long userId) {
        return analysis(userId, "DONE");
    }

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

    /** 오늘(또는 requestedAt에) 요청한 설명 count개를 status로 넣는다. */
    private void requested(long analysisId, String status, int count, LocalDateTime requestedAt) {
        for (int i = 0; i < count; i++) {
            long id = insertFile(analysisId, "used/" + status + i + ".java", false, null);
            jdbc.update(
                    "UPDATE analysis_files SET explain_status = ?, explain_requested_at = ? WHERE"
                            + " id = ?",
                    status,
                    requestedAt,
                    id);
        }
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(KST).withNano(0);
    }

    private Map<String, Object> fileRow(long fileId) {
        return jdbc.queryForMap("SELECT * FROM analysis_files WHERE id = ?", fileId);
    }

    private ResultActions explain(long analysisId, long fileId, long userId) throws Exception {
        return mockMvc.perform(
                post("/api/analyses/{id}/files/{fileId}/explanation", analysisId, fileId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    // ───────────── AC3 ─────────────

    @Test
    void AC3_설명_없는_선별_밖_파일을_요청하면_202_PENDING이고_작업을_1회_시작한다() throws Exception {
        long userId = createUser("f28bac3", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = insertFile(id, "src/util/Dates.java", false, null);

        explain(id, fileId, userId)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value(fileId))
                .andExpect(jsonPath("$.explainStatus").value("PENDING"))
                .andExpect(jsonPath("$.selected").value(false))
                .andExpect(jsonPath("$.summary").value(nullValue()))
                .andExpect(jsonPath("$.content").value("class X {}"));

        Map<String, Object> row = fileRow(fileId);
        assertThat(row.get("explain_status")).isEqualTo("PENDING");
        assertThat(row.get("explain_requested_at")).isNotNull();
        assertThat(row.get("selected")).isEqualTo(false);
        verify(job, timeout(2000).times(1)).run(fileId);
        mockMvc.perform(
                        get("/api/analyses/{id}/files/{fileId}", id, fileId)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.explainStatus").value("PENDING"));
    }

    // ───────────── AC4 ─────────────

    @Test
    void AC4_설명이_실패한_선별_파일도_요청할_수_있다() throws Exception {
        long userId = createUser("f28bac4", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = insertFile(id, "web/TodoController.java", true, null);

        explain(id, fileId, userId)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.selected").value(true))
                .andExpect(jsonPath("$.explainStatus").value("PENDING"));
        verify(job, timeout(2000).times(1)).run(fileId);
    }

    // ───────────── AC5 ─────────────

    @Test
    void AC5_FAILED인_파일은_다시_요청하면_202이고_다시_1회로_센다() throws Exception {
        long userId = createUser("f28bac5", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = insertFile(id, "src/A.java", false, null);
        jdbc.update(
                "UPDATE analysis_files SET explain_status = 'FAILED', explain_requested_at = ?"
                        + " WHERE id = ?",
                now().minusDays(1),
                fileId);

        explain(id, fileId, userId)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.explainStatus").value("PENDING"));
        assertThat(((LocalDateTime) fileRow(fileId).get("explain_requested_at")).toLocalDate())
                .isEqualTo(LocalDate.now(KST));
        mockMvc.perform(
                        get("/api/users/me/ai-usage")
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.items[2].kind").value("FILE_EXPLANATION"))
                .andExpect(jsonPath("$.items[2].used").value(1));
    }

    // ───────────── AC6 ─────────────

    @Test
    void AC6_권한과_상태_검사는_404_다음_409이고_LLM을_부르지_않는다() throws Exception {
        long owner = createUser("f28bac6", "JUNIOR");
        long other = createUser("f28bac6o", "JUNIOR");
        long id = doneAnalysis(owner);
        long fileId = insertFile(id, "src/A.java", false, null);
        long explained = insertFile(id, "src/B.java", false, "이미 설명");
        long running = analysis(owner, "EXPLAINING");
        long runningFile = insertFile(running, "src/C.java", false, null);
        long otherAnalysis = doneAnalysis(owner);
        long otherFile = insertFile(otherAnalysis, "src/D.java", false, null);
        long deleted = doneAnalysis(owner);
        long deletedFile = insertFile(deleted, "src/E.java", false, null);
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);

        mockMvc.perform(post("/api/analyses/{id}/files/{fileId}/explanation", id, fileId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
        explain(id, fileId, other) // 공개여도 남의 분석
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        explain(deleted, deletedFile, owner)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        explain(999_999_999L, fileId, owner)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        explain(id, otherFile, owner)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
        explain(running, runningFile, owner)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_009"))
                .andExpect(jsonPath("$.message").value("분석이 끝난 뒤에 파일 설명을 요청할 수 있습니다."));
        explain(id, explained, owner)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_010"));

        assertThat(fileRow(fileId).get("explain_status")).isNull();
        assertThat(fileRow(runningFile).get("explain_status")).isNull();
        assertThat(fileRow(explained).get("explain_status")).isNull();
        verify(job, never()).run(anyLong());
    }

    @Test
    void AC6_한도를_다_써도_막힌_이유_409를_먼저_알린다() throws Exception {
        long owner = createUser("f28bac6b", "JUNIOR");
        long id = doneAnalysis(owner);
        requested(id, "DONE", 20, now());
        long explained = insertFile(id, "src/B.java", false, "이미 설명");

        explain(id, explained, owner)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_010"));
    }

    // ───────────── AC7 ─────────────

    @Test
    void AC7_오늘_20회를_쓰면_429이고_상태를_바꾸지_않는다() throws Exception {
        long userId = createUser("f28bac7", "JUNIOR");
        long id = doneAnalysis(userId);
        long other = doneAnalysis(userId);
        requested(id, "DONE", 15, now());
        requested(other, "PENDING", 5, now());
        long fileId = insertFile(id, "src/A.java", false, null);

        explain(id, fileId, userId)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ANALYSIS_011"))
                .andExpect(jsonPath("$.message").value(LIMIT_MESSAGE));
        assertThat(fileRow(fileId).get("explain_status")).isNull();
        assertThat(fileRow(fileId).get("explain_requested_at")).isNull();
        verify(job, never()).run(anyLong());
    }

    @Test
    void AC7_FAILED는_세지_않고_어제_요청도_세지_않는다() throws Exception {
        long userId = createUser("f28bac7b", "JUNIOR");
        long id = doneAnalysis(userId);
        requested(id, "DONE", 19, now());
        requested(id, "FAILED", 3, now());
        long fileId = insertFile(id, "src/A.java", false, null);
        explain(id, fileId, userId).andExpect(status().isAccepted());

        long u2 = createUser("f28bac7c", "JUNIOR");
        long id2 = doneAnalysis(u2);
        requested(id2, "DONE", 20, LocalDate.now(KST).atStartOfDay().minusSeconds(1));
        long file2 = insertFile(id2, "src/A.java", false, null);
        explain(id2, file2, u2).andExpect(status().isAccepted());
    }

    /**
     * 분석을 삭제하면 파일 행이 지워져 그 분석의 요청은 사용량에서 빠진다 (reviewer 지적 → 12-03 사용자 선택: 받아들이고 문서화). 실제 삭제 API를
     * 거친다.
     */
    @Test
    void AC7_분석을_삭제하면_그_분석의_요청은_사용량에서_빠진다() throws Exception {
        long userId = createUser("f28bac7d", "JUNIOR");
        long deleted = doneAnalysis(userId);
        requested(deleted, "DONE", 20, now());
        long id = doneAnalysis(userId);
        long fileId = insertFile(id, "src/A.java", false, null);
        explain(id, fileId, userId).andExpect(status().isTooManyRequests());

        mockMvc.perform(
                        delete("/api/analyses/{id}", deleted)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());

        explain(id, fileId, userId).andExpect(status().isAccepted());
    }

    @Test
    void AC7_시연_계정은_한도가_100이다() throws Exception {
        long userId = EXEMPT_USER_IDS[1];
        jdbc.update(
                "UPDATE users SET id = ? WHERE id = ?", userId, createUser("f28aexempt", "JUNIOR"));
        long id = doneAnalysis(userId);
        requested(id, "DONE", 20, now());
        long fileId = insertFile(id, "src/A.java", false, null);

        explain(id, fileId, userId).andExpect(status().isAccepted());
        mockMvc.perform(
                        get("/api/users/me/ai-usage")
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.items[2].limit").value(100))
                .andExpect(jsonPath("$.items[2].used").value(21));
    }

    // ───────────── AC8 ─────────────

    @Test
    void AC8_이미_PENDING이면_202로_지금_상태를_주고_새로_세지도_부르지도_않는다() throws Exception {
        long userId = createUser("f28bac8", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = insertFile(id, "src/A.java", false, null);
        LocalDateTime before = now().minusMinutes(3);
        jdbc.update(
                "UPDATE analysis_files SET explain_status = 'PENDING', explain_requested_at = ?"
                        + " WHERE id = ?",
                before,
                fileId);

        explain(id, fileId, userId)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.explainStatus").value("PENDING"));
        assertThat(fileRow(fileId).get("explain_requested_at")).isEqualTo(before);
        verify(job, never()).run(anyLong());
    }

    @Test
    void AC8_같은_파일에_두_요청이_겹치면_작업은_1회만_시작한다() throws Exception {
        long userId = createUser("f28bac8b", "JUNIOR");
        long id = doneAnalysis(userId);
        long fileId = insertFile(id, "src/A.java", false, null);

        List<String> codes = concurrently(call(userId, id, fileId), call(userId, id, fileId));

        assertThat(codes).containsExactly("OK", "OK");
        verify(job, timeout(2000).times(1)).run(fileId);
        Thread.sleep(300); // 늦게 오는 두 번째 실행이 없는지
        verify(job, times1()).run(fileId);
    }

    @Test
    void AC8_서로_다른_분석에_동시에_요청하면_한도_안에서_하나만_202다() throws Exception {
        long userId = createUser("f28bac8c", "JUNIOR");
        long a = doneAnalysis(userId);
        long b = doneAnalysis(userId);
        requested(a, "DONE", 19, now());
        long fa = insertFile(a, "src/A.java", false, null);
        long fb = insertFile(b, "src/B.java", false, null);

        List<String> codes = concurrently(call(userId, a, fa), call(userId, b, fb));

        assertThat(codes).containsExactlyInAnyOrder("OK", "ANALYSIS_011");
        verify(job, timeout(2000).times(1)).run(anyLong());
    }

    private static org.mockito.verification.VerificationMode times1() {
        return org.mockito.Mockito.times(1);
    }

    private List<String> concurrently(Callable<String> first, Callable<String> second)
            throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<String> a =
                    () -> {
                        start.await();
                        return first.call();
                    };
            Callable<String> b =
                    () -> {
                        start.await();
                        return second.call();
                    };
            List<Future<String>> results = List.of(pool.submit(a), pool.submit(b));
            start.countDown();
            return List.of(results.get(0).get(), results.get(1).get());
        } finally {
            pool.shutdown();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private Callable<String> call(long userId, long analysisId, long fileId) {
        return () -> {
            try {
                requestService.request(userId, analysisId, fileId);
                return "OK";
            } catch (BusinessException e) {
                return e.getErrorCode().name();
            }
        };
    }

    // ───────────── AC9 ─────────────

    @Test
    void AC9_사용량_세_번째_항목이_FILE_EXPLANATION이다() throws Exception {
        long userId = createUser("f28bac9", "JUNIOR");
        long id = doneAnalysis(userId);
        requested(id, "DONE", 6, now());
        requested(id, "PENDING", 1, now());
        requested(id, "FAILED", 2, now());

        mockMvc.perform(
                        get("/api/users/me/ai-usage")
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                // WP-9 AC8: COVER_LETTER, WP-7b AC33: 네 번째에 SELF_EXPLANATION, WP-11 AC25: QA, #458:
                // FLOW, FR-1e AC62: 맨 뒤 SPEECH
                .andExpect(jsonPath("$.items.length()").value(9))
                .andExpect(jsonPath("$.items[3].kind").value("SELF_EXPLANATION"))
                .andExpect(jsonPath("$.items[0].kind").value("ANALYSIS"))
                .andExpect(jsonPath("$.items[1].kind").value("INTERVIEW_FEEDBACK"))
                .andExpect(jsonPath("$.items[2].kind").value("FILE_EXPLANATION"))
                .andExpect(jsonPath("$.items[2].limit").value(20))
                .andExpect(jsonPath("$.items[2].used").value(7))
                .andExpect(jsonPath("$.items[2].remaining").value(13));
    }
}
