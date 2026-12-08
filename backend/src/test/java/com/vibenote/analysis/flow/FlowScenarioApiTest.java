package com.vibenote.analysis.flow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-5 AC23(시나리오)·AC24(흐름 상한 6)·AC27(흐름 삭제): POST·GET·DELETE /api/analyses/{id}/flows. 생성기는 가짜로 둔다.
 */
class FlowScenarioApiTest extends FlowTestSupport {

    @MockitoBean FlowGenerator generator;

    @MockitoBean com.vibenote.llm.LlmBudget llmBudget;

    @BeforeEach
    void llmAvailable() {
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(true);
    }

    private static final List<String> APIS =
            List.of(
                    "GET /api/todos",
                    "POST /api/todos",
                    "PATCH /api/todos/{id}",
                    "DELETE /api/todos/{id}");

    private ResultActions postFlows(long userId, long analysisId, String endpoints)
            throws Exception {
        return mockMvc.perform(
                post("/api/analyses/{id}/flows", analysisId)
                        .header("Authorization", bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"endpoints\":[" + endpoints + "]}"));
    }

    private ResultActions deleteFlow(long userId, long analysisId, long flowId) throws Exception {
        return mockMvc.perform(
                delete("/api/analyses/{id}/flows/{flowId}", analysisId, flowId)
                        .header("Authorization", bearer(userId)));
    }

    @Test
    void WP5_AC23_FAILURE_시나리오는_같은_API의_NORMAL과_따로_PENDING으로_생긴다() throws Exception {
        long userId = createUser("sc1");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        long normal = insertFlow(analysisId, "POST /api/todos", "DONE", null);

        postFlows(
                        userId,
                        analysisId,
                        "{\"method\":\"POST\",\"path\":\"/api/todos\",\"scenario\":\"FAILURE\"}")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(normal))
                .andExpect(jsonPath("$[0].scenario").value("NORMAL"))
                .andExpect(jsonPath("$[1].scenario").value("FAILURE"))
                .andExpect(jsonPath("$[1].status").value("PENDING"));

        List<java.util.Map<String, Object>> rows = flowRows(analysisId);
        assertThat(rows).extracting(r -> r.get("scenario")).containsExactly("NORMAL", "FAILURE");
        verify(generator, timeout(2000)).generate(((Number) rows.get(1).get("id")).longValue());
    }

    @Test
    void WP5_AC23_시나리오를_빼면_NORMAL이고_같은_API_같은_시나리오는_캐시다() throws Exception {
        long userId = createUser("sc2");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        insertFlow(analysisId, "POST /api/todos", "FAILURE", "DONE", null);

        postFlows(userId, analysisId, "{\"method\":\"POST\",\"path\":\"/api/todos\"}")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$[1].scenario").value("NORMAL"));
        postFlows(
                        userId,
                        analysisId,
                        "{\"method\":\"POST\",\"path\":\"/api/todos\",\"scenario\":\"FAILURE\"}")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.length()").value(2));
        assertThat(flowRows(analysisId)).hasSize(2);

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", analysisId)
                                .header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$[0].scenario").value("FAILURE"))
                .andExpect(jsonPath("$[1].scenario").value("NORMAL"));
    }

    @Test
    void WP5_AC23_한_요청에_같은_API_같은_시나리오가_두_번이면_COMMON_400_다른_시나리오는_받는다() throws Exception {
        long userId = createUser("sc3");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);

        postFlows(
                        userId,
                        analysisId,
                        "{\"method\":\"POST\",\"path\":\"/api/todos\"},"
                            + "{\"method\":\"POST\",\"path\":\"/api/todos\",\"scenario\":\"NORMAL\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        postFlows(
                        userId,
                        analysisId,
                        "{\"method\":\"POST\",\"path\":\"/api/todos\"},"
                            + "{\"method\":\"POST\",\"path\":\"/api/todos\",\"scenario\":\"FAILURE\"}")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void WP5_AC23_모르는_시나리오는_COMMON_400() throws Exception {
        long userId = createUser("sc4");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);

        postFlows(
                        userId,
                        analysisId,
                        "{\"method\":\"POST\",\"path\":\"/api/todos\",\"scenario\":\"WEIRD\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        assertThat(flowRows(analysisId)).isEmpty();
    }

    @Test
    void WP5_AC24_FAILED가_아닌_흐름이_6개면_7번째는_ANALYSIS_003() throws Exception {
        long userId = createUser("sc5");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        insertFlow(analysisId, "GET /api/todos", "NORMAL", "DONE", null);
        insertFlow(analysisId, "GET /api/todos", "FAILURE", "DONE", null);
        insertFlow(analysisId, "POST /api/todos", "NORMAL", "PENDING", null);
        insertFlow(analysisId, "POST /api/todos", "FAILURE", "DONE", null);
        insertFlow(analysisId, "PATCH /api/todos/{id}", "NORMAL", "DONE", null);
        insertFlow(analysisId, "DELETE /api/todos/{id}", "NORMAL", "FAILED", "LLM_502");

        // FAILED는 세지 않으므로 6번째는 된다
        postFlows(
                        userId,
                        analysisId,
                        "{\"method\":\"PATCH\",\"path\":\"/api/todos/{id}\",\"scenario\":\"FAILURE\"}")
                .andExpect(status().isAccepted());
        postFlows(
                        userId,
                        analysisId,
                        "{\"method\":\"DELETE\",\"path\":\"/api/todos/{id}\",\"scenario\":\"FAILURE\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ANALYSIS_003"))
                .andExpect(jsonPath("$.message").value("실행 흐름은 분석 하나에 6개까지 만들 수 있습니다."));
        assertThat(flowRows(analysisId)).hasSize(7);
    }

    @Test
    void WP5_AC27_DONE_FAILED_흐름을_지우면_204이고_다른_수준_설명도_지워지며_상한_칸이_빈다() throws Exception {
        long userId = createUser("sc6");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        long done = insertFlow(analysisId, "POST /api/todos", "DONE", null);
        long failed = insertFlow(analysisId, "GET /api/todos", "FAILED", "LLM_502");
        long kept = insertFlow(analysisId, "PATCH /api/todos/{id}", "DONE", null);
        for (long target : List.of(done, kept)) {
            jdbc.update(
                    "INSERT INTO analysis_level_explanations (analysis_id, level, target_type,"
                            + " target_id, content, created_at) VALUES (?, 'SENIOR', 'FLOW', ?, ?,"
                            + " NOW())",
                    analysisId,
                    target,
                    "{\"summary\":\"s\",\"steps\":[{\"title\":\"t\",\"description\":\"d\"}]}");
        }

        for (long target : List.of(done, kept)) {
            jdbc.update(
                    "INSERT INTO explanation_notes (analysis_id, level, target_type, target_id,"
                            + " field, edited_text, updated_at) VALUES (?, 'JUNIOR', 'FLOW', ?,"
                            + " 'summary', '고친 글', NOW())",
                    analysisId,
                    target);
        }

        deleteFlow(userId, analysisId, done).andExpect(status().isNoContent());
        deleteFlow(userId, analysisId, failed).andExpect(status().isNoContent());

        assertThat(
                        jdbc.queryForList(
                                "SELECT target_id FROM explanation_notes WHERE analysis_id = ?",
                                Long.class,
                                analysisId))
                .as("지운 흐름의 고친 글·메모도 지운다")
                .containsExactly(kept);

        assertThat(flowRows(analysisId)).extracting(r -> r.get("id")).containsExactly(kept);
        assertThat(
                        jdbc.queryForList(
                                "SELECT target_id FROM analysis_level_explanations WHERE"
                                        + " analysis_id = ?",
                                Long.class,
                                analysisId))
                .containsExactly(kept);
    }

    @Test
    void WP5_AC27_PENDING_흐름은_409_ANALYSIS_027이고_그대로다() throws Exception {
        long userId = createUser("sc7");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        long pending = insertFlow(analysisId, "POST /api/todos", "PENDING", null);

        deleteFlow(userId, analysisId, pending)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_027"));
        assertThat(flowRows(analysisId)).hasSize(1);
    }

    @Test
    void WP5_AC27_남의_분석은_ANALYSIS_404_다른_분석의_흐름이나_없는_흐름은_ANALYSIS_028() throws Exception {
        long userId = createUser("sc8");
        long other = createUser("sc8o");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        long otherAnalysis = analysis(other, "DONE", "JUNIOR", APIS);
        long mine = insertFlow(analysisId, "POST /api/todos", "DONE", null);
        long theirs = insertFlow(otherAnalysis, "POST /api/todos", "DONE", null);

        deleteFlow(other, analysisId, mine)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        deleteFlow(userId, analysisId, theirs)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_028"));
        deleteFlow(userId, analysisId, 999_999_999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_028"));
        mockMvc.perform(delete("/api/analyses/{id}/flows/{flowId}", analysisId, mine))
                .andExpect(status().isUnauthorized());
        assertThat(flowRows(analysisId)).hasSize(1);
        assertThat(flowRows(otherAnalysis)).hasSize(1);
    }
}
