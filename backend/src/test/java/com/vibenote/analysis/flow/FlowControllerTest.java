package com.vibenote.analysis.flow;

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

/** F-07 AC8~AC10 (+ AC1 202 응답): POST·GET /api/analyses/{id}/flows. 생성기는 가짜로 둔다. */
class FlowControllerTest extends FlowTestSupport {

    @MockitoBean FlowGenerator generator;

    /** WP-2b: 비상 스위치·하루 상한을 테스트마다 바꾼다. 기본은 쓸 수 있음. */
    @MockitoBean com.vibenote.llm.LlmBudget llmBudget;

    @BeforeEach
    void llmAvailable() {
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(true);
    }

    private static final List<String> APIS = List.of("POST /api/todos", "ANY /api/todos/x");

    private ResultActions postFlows(long userId, long analysisId, String body) throws Exception {
        return mockMvc.perform(
                post("/api/analyses/{id}/flows", analysisId)
                        .header("Authorization", bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    private static String body(String... apis) {
        StringBuilder items = new StringBuilder();
        for (String api : apis) {
            String[] parts = api.split(" ", 2);
            items.append(items.isEmpty() ? "" : ",")
                    .append("{\"method\":\"%s\",\"path\":\"%s\"}".formatted(parts[0], parts[1]));
        }
        return "{\"endpoints\":[" + items + "]}";
    }

    @Test
    void AC1_DONE_분석에_흐름을_요청하면_202와_PENDING을_받는다() throws Exception {
        long userId = createUser("ctl1");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);

        postFlows(userId, analysisId, body("POST /api/todos"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].method").value("POST"))
                .andExpect(jsonPath("$[0].path").value("/api/todos"))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].errorCode").isEmpty())
                .andExpect(jsonPath("$[0].summary").isEmpty())
                .andExpect(jsonPath("$[0].steps").isEmpty())
                .andExpect(
                        jsonPath("$[0].createdAt").value(org.hamcrest.Matchers.endsWith("+09:00")));
    }

    @Test
    void F26b_AC9_선별_밖_controller의_API도_흐름을_요청할_수_있다() throws Exception {
        long userId = createUser("ctl26b");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        addUnselectedAdmin(analysisId);

        postFlows(userId, analysisId, body("POST /api/admin/notices"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$[0].path").value("/api/admin/notices"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    void AC8_endpoints_개수_중복_빈_값이면_COMMON_400() throws Exception {
        long userId = createUser("ctl2");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);

        for (String body :
                List.of(
                        "{\"endpoints\":[]}",
                        "{}",
                        body("POST /a", "POST /b", "POST /c", "POST /d"),
                        "{\"endpoints\":[{\"method\":\"\",\"path\":\"/api/todos\"}]}",
                        "{\"endpoints\":[{\"method\":\"POST\"}]}",
                        "{\"endpoints\":[null]}")) {
            postFlows(userId, analysisId, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"))
                    .andExpect(jsonPath("$.details").isMap());
        }
        postFlows(userId, analysisId, body("POST /api/todos", "POST /api/todos"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.endpoints").value(FlowService.DUPLICATE_ENDPOINT));
    }

    @Test
    void AC8_개요_apis에_없는_API는_ANALYSIS_002() throws Exception {
        long userId = createUser("ctl3");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);

        for (String api : List.of("GET /api/todos", "post /api/todos", "GET /api/todos/x")) {
            postFlows(userId, analysisId, body(api))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_002"));
        }
        postFlows(userId, analysisId, body("ANY /api/todos/x")).andExpect(status().isAccepted());
    }

    @Test
    void AC9_DONE이_아니면_409_남의_것_없는_것_삭제된_것은_404_토큰_없으면_401() throws Exception {
        long userId = createUser("ctl4");
        long other = createUser("ctl4o");
        long running = analysis(userId, "EXPLAINING", "JUNIOR", APIS);
        long failed = analysis(userId, "FAILED", "JUNIOR", APIS);
        long others = analysis(other, "DONE", "JUNIOR", APIS);
        long deleted = analysis(userId, "DONE", "JUNIOR", APIS);
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);

        for (long id : List.of(running, failed)) {
            postFlows(userId, id, body("POST /api/todos"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_409"));
        }
        for (long id : List.of(others, deleted, 999_999_999L)) {
            postFlows(userId, id, body("POST /api/todos"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        }
        mockMvc.perform(
                        post("/api/analyses/{id}/flows", running)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body("POST /api/todos")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    @Test
    void AC10_흐름_목록은_id순이고_DONE이_아니면_summary_steps가_null() throws Exception {
        long userId = createUser("ctl5");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        long done = insertFlow(analysisId, "POST /api/todos", "DONE", null);
        long failed = insertFlow(analysisId, "ANY /api/todos/x", "FAILED", "LLM_503");

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", analysisId)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(done))
                .andExpect(jsonPath("$[0].status").value("DONE"))
                .andExpect(jsonPath("$[0].summary").value("요약"))
                .andExpect(jsonPath("$[0].steps[0].no").value(1))
                .andExpect(jsonPath("$[0].steps[0].title").value("t"))
                .andExpect(jsonPath("$[1].id").value(failed))
                .andExpect(jsonPath("$[1].method").value("ANY"))
                .andExpect(jsonPath("$[1].path").value("/api/todos/x"))
                .andExpect(jsonPath("$[1].status").value("FAILED"))
                .andExpect(jsonPath("$[1].errorCode").value("LLM_503"))
                .andExpect(jsonPath("$[1].errorMessage").value("AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요."))
                .andExpect(jsonPath("$[1].summary").isEmpty())
                .andExpect(jsonPath("$[1].steps").isEmpty());
    }

    @Test
    void AC10_흐름이_없거나_진행_중이면_빈_배열_권한은_404_401() throws Exception {
        long userId = createUser("ctl6");
        long other = createUser("ctl6o");
        long running = analysis(userId, "SELECTING", "JUNIOR", APIS);
        long others = analysis(other, "DONE", "JUNIOR", APIS);

        mockMvc.perform(
                        get("/api/analyses/{id}/flows", running)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(
                        get("/api/analyses/{id}/flows", others)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        // WP-1 AC4: 공개 GET이라 토큰이 없으면 볼 수 없는 분석은 404다
        mockMvc.perform(get("/api/analyses/{id}/flows", running))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }

    // ── WP-2 AC23 (R24): FAILED 다시 시도 상한 ──

    @Test
    void WP2_AC23_FAILED_흐름은_3번까지_다시_시도하고_4번째는_429_ANALYSIS_019() throws Exception {
        long userId = createUser("wp2ac23");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        long failed = insertFlow(analysisId, "POST /api/todos", "FAILED", "LLM_503");
        jdbc.update("UPDATE analysis_flows SET retry_count = 2 WHERE id = ?", failed);

        postFlows(userId, analysisId, body("POST /api/todos")).andExpect(status().isAccepted());
        org.assertj.core.api.Assertions.assertThat(
                        jdbc.queryForObject(
                                "SELECT retry_count FROM analysis_flows WHERE id = ?",
                                Integer.class,
                                failed))
                .isEqualTo(3);

        jdbc.update("UPDATE analysis_flows SET status = 'FAILED' WHERE id = ?", failed);
        postFlows(userId, analysisId, body("POST /api/todos"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ANALYSIS_019"))
                .andExpect(jsonPath("$.message").value("이 실행 흐름의 다시 시도 횟수(3회)를 모두 썼습니다."));
    }

    // ── WP-2b (#383): 비상 스위치·하루 상한이면 FAILED 다시 시도도 접수에서 거절 ──

    @Test
    void WP2b_비상_스위치면_FAILED_흐름_다시_시도는_503_LLM_001이고_retry_count가_그대로() throws Exception {
        long userId = createUser("wp2b");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        long failed = insertFlow(analysisId, "POST /api/todos", "FAILED", "LLM_503");
        jdbc.update("UPDATE analysis_flows SET retry_count = 1 WHERE id = ?", failed);
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(false);

        // 다시 시도와 새 흐름을 함께 요청해도 요청 전체를 거절한다 (새 행도 만들지 않는다)
        postFlows(userId, analysisId, body("POST /api/todos", "ANY /api/todos/x"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("LLM_001"))
                .andExpect(jsonPath("$.message").value("AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요."));

        java.util.Map<String, Object> row =
                jdbc.queryForMap(
                        "SELECT status, retry_count FROM analysis_flows WHERE id = ?", failed);
        org.assertj.core.api.Assertions.assertThat(row.get("status")).isEqualTo("FAILED");
        org.assertj.core.api.Assertions.assertThat(((Number) row.get("retry_count")).intValue())
                .isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analysis_flows WHERE analysis_id = ?",
                                Integer.class,
                                analysisId))
                .isEqualTo(1);
        // 앞 테스트가 실행기에 넘긴 흐름이 늦게 돌 수 있어 이 흐름만 본다 (UC-1: 시작 시각 기록이 생성 앞에 붙음)
        org.mockito.Mockito.verify(generator, org.mockito.Mockito.never()).generate(failed);
    }

    // ── #458 회원 하루 흐름 한도 (ai-limits.flow 기본 20) ──

    private void fillFlowRequests(long userId, long analysisId, int count) {
        for (int i = 0; i < count; i++) {
            // 지운 흐름의 기록 (flow_id가 가리키는 행이 없다)
            jdbc.update(
                    "INSERT INTO flow_requests (user_id, analysis_id, flow_id, created_at)"
                            + " VALUES (?, ?, ?, NOW())",
                    userId,
                    analysisId,
                    // 흐름마다 한 행(V62 유일 키): 회원마다 겹치지 않는 가짜 id
                    900_000_000L + userId * 1_000 + i);
        }
    }

    private int flowCount(long analysisId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM analysis_flows WHERE analysis_id = ?",
                Integer.class,
                analysisId);
    }

    @Test
    void 이슈458_AC1_지운_흐름까지_하루_한도를_넘으면_429_ANALYSIS_032이고_행이_생기지_않는다() throws Exception {
        long userId = createUser("lim458a");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        fillFlowRequests(userId, analysisId, 19);

        // 남은 1회에 새 흐름 2개는 요청 전체를 거절한다
        postFlows(userId, analysisId, body("POST /api/todos", "ANY /api/todos/x"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ANALYSIS_032"))
                .andExpect(jsonPath("$.message").value("오늘 실행 흐름 생성 횟수(20회)를 모두 썼습니다."));
        org.assertj.core.api.Assertions.assertThat(flowCount(analysisId)).isZero();

        // 1개는 받고 기록이 남는다. 지우고 다시 만들어도 다시 센다
        postFlows(userId, analysisId, body("POST /api/todos")).andExpect(status().isAccepted());
        long flowId =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_flows WHERE analysis_id = ?",
                        Long.class,
                        analysisId);
        jdbc.update("UPDATE analysis_flows SET status = 'DONE' WHERE id = ?", flowId);
        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                                        "/api/analyses/{id}/flows/{flowId}", analysisId, flowId)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isNoContent());
        postFlows(userId, analysisId, body("POST /api/todos"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ANALYSIS_032"));
    }

    @Test
    void 이슈458_AC1_FAILED_흐름은_세지_않고_다시_시도하면_다시_센다() throws Exception {
        long userId = createUser("lim458b");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        fillFlowRequests(userId, analysisId, 18);
        // 기록 없는 FAILED 흐름 (V61 전에 만든 것)
        long old = insertFlow(analysisId, "POST /api/todos", "FAILED", "LLM_503");
        long other = createUser("lim458b2");
        long otherAnalysis = analysis(other, "DONE", "JUNIOR", APIS);
        // 기록 있는 FAILED 흐름은 세지 않는다 (다른 회원 것은 애초에 세지 않는다)
        long failed = insertFlow(analysisId, "ANY /api/todos/x", "FAILED", "LLM_503");
        jdbc.update(
                "INSERT INTO flow_requests (user_id, analysis_id, flow_id, created_at)"
                        + " VALUES (?, ?, ?, NOW())",
                userId,
                analysisId,
                failed);
        fillFlowRequests(other, otherAnalysis, 5);

        // 18회 썼고 다시 시도 2개는 다시 센다: 20회까지라 받는다
        postFlows(userId, analysisId, body("POST /api/todos", "ANY /api/todos/x"))
                .andExpect(status().isAccepted());
        org.assertj.core.api.Assertions.assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM flow_requests WHERE flow_id = ?",
                                Integer.class,
                                old))
                .isEqualTo(1);
        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                                        "/api/users/me/ai-usage")
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.kind == 'FLOW')].used").value(20))
                .andExpect(jsonPath("$.items[?(@.kind == 'FLOW')].limit").value(20));
    }

    @Test
    void 이슈458_AC2_비상_스위치면_새_흐름도_503_LLM_001이고_행이_생기지_않는다() throws Exception {
        // #383의 "처음 만들기는 막지 않는다"를 #458(12-11 사용자 결정)이 바꿨다
        long userId = createUser("lim458c");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(false);

        postFlows(userId, analysisId, body("POST /api/todos"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("LLM_001"));
        org.assertj.core.api.Assertions.assertThat(flowCount(analysisId)).isZero();
        org.assertj.core.api.Assertions.assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM flow_requests WHERE user_id = ?",
                                Integer.class,
                                userId))
                .isZero();
    }

    @Test
    void 이슈458_어제_만든_FAILED_흐름을_오늘_다시_시도하면_오늘_사용량에_든다() throws Exception {
        long userId = createUser("lim458d");
        long analysisId = analysis(userId, "DONE", "JUNIOR", APIS);
        long failed = insertFlow(analysisId, "POST /api/todos", "FAILED", "LLM_503");
        jdbc.update(
                "INSERT INTO flow_requests (user_id, analysis_id, flow_id, created_at)"
                        + " VALUES (?, ?, ?, NOW() - INTERVAL 1 DAY)",
                userId,
                analysisId,
                failed);

        postFlows(userId, analysisId, body("POST /api/todos")).andExpect(status().isAccepted());

        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                                        "/api/users/me/ai-usage")
                                .header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$.items[?(@.kind == 'FLOW')].used").value(1));
        org.assertj.core.api.Assertions.assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM flow_requests WHERE flow_id = ?",
                                Integer.class,
                                failed))
                .isEqualTo(1);
    }

    @Test
    void 이슈458_다른_회원_둘이_동시에_흐름을_만들어도_교착_없이_모두_접수된다() throws Exception {
        long a = createUser("lim458e");
        long b = createUser("lim458f");
        long analysisA = analysis(a, "DONE", "JUNIOR", APIS);
        long analysisB = analysis(b, "DONE", "JUNIOR", APIS);
        java.util.concurrent.CyclicBarrier start = new java.util.concurrent.CyclicBarrier(2);
        java.util.concurrent.ExecutorService pool =
                java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            java.util.List<java.util.concurrent.Future<Integer>> results =
                    new java.util.ArrayList<>();
            for (long[] pair : new long[][] {{a, analysisA}, {b, analysisB}}) {
                results.add(
                        pool.submit(
                                () -> {
                                    start.await();
                                    return postFlows(
                                                    pair[0],
                                                    pair[1],
                                                    body("POST /api/todos", "ANY /api/todos/x"))
                                            .andReturn()
                                            .getResponse()
                                            .getStatus();
                                }));
            }
            for (java.util.concurrent.Future<Integer> r : results) {
                org.assertj.core.api.Assertions.assertThat(
                                r.get(30, java.util.concurrent.TimeUnit.SECONDS))
                        .isEqualTo(202);
            }
        } finally {
            pool.shutdownNow();
        }
        org.assertj.core.api.Assertions.assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM flow_requests WHERE user_id IN (?, ?)",
                                Integer.class,
                                a,
                                b))
                .isEqualTo(4);
    }
}
