package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.concept.ConceptExtractor;
import com.vibenote.analysis.concept.ConceptRerunJob;
import com.vibenote.analysis.concept.ConceptRerunService;
import com.vibenote.analysis.concept.ExtractedConcept;
import com.vibenote.common.TestBlobs;
import com.vibenote.llm.LlmBudget;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/** WP-5 AC34(파이프라인 개념 상태)·AC35(개념 다시 뽑기). */
class ConceptStatusApiTest extends AnalysisTestSupport {

    @Autowired AnalysisPipeline pipeline;

    @Autowired ConceptRerunJob rerunJob;

    @Autowired ConceptRerunService rerunService;

    @Autowired com.vibenote.analysis.concept.ConceptLinkService linkService;

    @MockitoSpyBean ConceptExtractor extractor;

    @MockitoBean LlmBudget llmBudget;

    @BeforeEach
    void llmAvailable() {
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(true);
    }

    private long runPipeline(String name) throws Exception {
        long userId = createUser(name, "JUNIOR");
        long id = insertAnalysis(userId, "FETCHING", null, false, "todo-app");
        jdbc.update("UPDATE analyses SET level = 'JUNIOR' WHERE id = ?", id);
        Path tmp = tempZip(id);
        Files.createDirectories(tmp.getParent());
        Files.write(
                tmp,
                zip(
                        Map.of(
                                "todo/src/main/java/a/TodoController.java",
                                "@RestController class TodoController {}",
                                "todo/src/main/java/a/TodoService.java",
                                "@Service class TodoService {}")));
        pipeline.run(id);
        assertThat(analysisRow(id).get("status")).isEqualTo("DONE");
        return id;
    }

    private long doneAnalysis(long userId, String conceptStatus, int reruns) {
        long id = insertAnalysis(userId, "DONE", null, false, "todo-app");
        jdbc.update(
                "UPDATE analyses SET level = 'JUNIOR', concept_status = ?, concept_reruns = ?"
                        + " WHERE id = ?",
                conceptStatus,
                reruns,
                id);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash,"
                        + " summary) VALUES (?, 'src/A.java', 'service', TRUE, SHA2(?, 256),"
                        + " '설명')",
                id,
                TestBlobs.put(jdbc, "class A {}"));
        return id;
    }

    private ResultActions rerun(long analysisId, long userId) throws Exception {
        return mockMvc.perform(
                post("/api/analyses/{id}/concepts/extract", analysisId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private String conceptStatus(long id) {
        return (String) analysisRow(id).get("concept_status");
    }

    private static void await(Supplier<Boolean> condition) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.get()) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("20초 안에 끝나지 않았다");
    }

    private long conceptId(String name) {
        return jdbc.queryForObject("SELECT id FROM concepts WHERE name = ?", Long.class, name);
    }

    private long anyPublishedConcept(int offset) {
        return jdbc.queryForObject(
                "SELECT id FROM concepts WHERE status = 'PUBLISHED' ORDER BY id LIMIT 1 OFFSET ?",
                Long.class,
                offset);
    }

    // ───────────── AC34 ─────────────

    @Test
    void WP5_AC34_추출이_성공하면_READY() throws Exception {
        long concept = anyPublishedConcept(0);
        doReturn(Optional.of(List.of(new ExtractedConcept(concept, null, null, null, null))))
                .when(extractor)
                .tryExtract(any(), any(), any());

        long id = runPipeline("wp5ac34a");

        assertThat(conceptStatus(id)).isEqualTo("READY");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analysis_concepts WHERE analysis_id = ?",
                                Integer.class,
                                id))
                .isEqualTo(1);
    }

    @Test
    void WP5_AC34_추출이_실패하면_FAILED이고_분석은_DONE이다() throws Exception {
        doReturn(Optional.empty()).when(extractor).tryExtract(any(), any(), any());

        long id = runPipeline("wp5ac34b");

        assertThat(conceptStatus(id)).isEqualTo("FAILED");
    }

    @Test
    void WP5_AC34_추출이_예외로_끝나도_FAILED이고_분석은_DONE이다() throws Exception {
        doThrow(new IllegalStateException("boom")).when(extractor).tryExtract(any(), any(), any());

        long id = runPipeline("wp5ac34c");

        assertThat(conceptStatus(id)).isEqualTo("FAILED");
    }

    @Test
    void WP5_AC34_연결이_0개면_EMPTY() throws Exception {
        doReturn(Optional.of(List.of())).when(extractor).tryExtract(any(), any(), any());

        long id = runPipeline("wp5ac34d");

        assertThat(conceptStatus(id)).isEqualTo("EMPTY");
        mockMvc.perform(
                        get("/api/analyses/{id}", id)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer((Long) analysisRow(id).get("user_id"))))
                .andExpect(jsonPath("$.conceptStatus").value("EMPTY"))
                .andExpect(jsonPath("$.conceptRerunsLeft").value(2));
    }

    @Test
    void WP5_AC34_저장_때_분석이_취소_삭제로_진행_중이_아니면_상태도_쓰지_않는다() {
        long userId = createUser("wp5ac34e", "JUNIOR");
        long canceled = insertAnalysis(userId, "FAILED", null, false, "todo-app");

        linkService.save(canceled, List.of(), null, true);

        assertThat(conceptStatus(canceled)).isNull();
    }

    // ───────────── AC35 ─────────────

    @Test
    void WP5_AC35_FAILED면_202_RUNNING이고_끝나면_AI_연결만_더해_READY다() throws Exception {
        long userId = createUser("wp5ac35a", "JUNIOR");
        long id = doneAnalysis(userId, "FAILED", 0);
        long manual = anyPublishedConcept(0);
        long hidden = anyPublishedConcept(1);
        long fresh = anyPublishedConcept(2);
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, source) VALUES (?, ?,"
                        + " 'MANUAL')",
                id,
                manual);
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, hidden_at) VALUES (?, ?,"
                        + " NOW())",
                id,
                hidden);
        doReturn(
                        Optional.of(
                                List.of(
                                        new ExtractedConcept(hidden, null, null, null, null),
                                        new ExtractedConcept(fresh, null, null, null, null))))
                .when(extractor)
                .tryExtract(any(), any(), any());

        rerun(id, userId)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.conceptStatus").value("RUNNING"))
                .andExpect(jsonPath("$.conceptRerunsLeft").value(1));
        await(() -> !"RUNNING".equals(conceptStatus(id)));

        assertThat(conceptStatus(id)).isEqualTo("READY");
        assertThat(analysisRow(id).get("concept_reruns")).isEqualTo(1);
        List<Map<String, Object>> links =
                jdbc.queryForList(
                        "SELECT concept_id, source, hidden_at IS NOT NULL AS hidden FROM"
                                + " analysis_concepts WHERE analysis_id = ? ORDER BY concept_id",
                        id);
        assertThat(links).hasSize(3);
        assertThat(links)
                .anySatisfy(
                        l -> {
                            assertThat(((Number) l.get("concept_id")).longValue())
                                    .isEqualTo(hidden);
                            assertThat(((Number) l.get("hidden")).intValue()).isEqualTo(1);
                        })
                .anySatisfy(
                        l -> {
                            assertThat(((Number) l.get("concept_id")).longValue())
                                    .isEqualTo(manual);
                            assertThat(l.get("source")).isEqualTo("MANUAL");
                        })
                .anySatisfy(
                        l ->
                                assertThat(((Number) l.get("concept_id")).longValue())
                                        .isEqualTo(fresh));
    }

    @Test
    void WP5_AC35_다시_뽑기도_실패하면_FAILED() throws Exception {
        long userId = createUser("wp5ac35b", "JUNIOR");
        long id = doneAnalysis(userId, "EMPTY", 1);
        doReturn(Optional.empty()).when(extractor).tryExtract(any(), any(), any());

        rerun(id, userId)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.conceptRerunsLeft").value(0));
        await(() -> !"RUNNING".equals(conceptStatus(id)));

        assertThat(conceptStatus(id)).isEqualTo("FAILED");
    }

    @Test
    void WP5_AC35_상태_횟수_권한_비상_스위치_검사() throws Exception {
        long userId = createUser("wp5ac35c", "JUNIOR");
        long other = createUser("wp5ac35d", "JUNIOR");
        long ready = doneAnalysis(userId, "READY", 0);
        long running = doneAnalysis(userId, "RUNNING", 1);
        long none = doneAnalysis(userId, null, 0);
        long used = doneAnalysis(userId, "FAILED", 2);
        long failed = doneAnalysis(userId, "FAILED", 0);
        long inProgress = insertAnalysis(userId, "EXPLAINING", null, false, "todo-app");

        for (long id : List.of(ready, running, none)) {
            rerun(id, userId)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_030"));
        }
        rerun(used, userId)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ANALYSIS_029"))
                .andExpect(jsonPath("$.message").value("이 분석의 개념 다시 뽑기 횟수(2회)를 모두 썼습니다."));
        rerun(inProgress, userId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_009"));
        rerun(failed, other)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(false);
        rerun(failed, userId)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("LLM_001"));
        assertThat(conceptStatus(failed)).isEqualTo("FAILED");
        assertThat(analysisRow(failed).get("concept_reruns")).isEqualTo(0);
    }

    @Test
    void WP5_AC35_재시작하면_RUNNING은_FAILED가_된다() {
        long userId = createUser("wp5ac35e", "JUNIOR");
        long id = doneAnalysis(userId, "RUNNING", 1);

        assertThat(rerunService.failInterrupted()).isGreaterThanOrEqualTo(1);

        assertThat(conceptStatus(id)).isEqualTo("FAILED");
    }
}
