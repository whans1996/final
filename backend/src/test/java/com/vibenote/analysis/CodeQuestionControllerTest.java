package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vibenote.analysis.qa.CodeQuestionSaveService;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmBudgetExceededException;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * WP-11 K2 코드 Q&A (docs/specs/WP-11-qa-search.md AC18~AC22, AC25~AC29). mock LLM, 범위 밖 출처는 spy로
 * 바꾼다.
 */
class CodeQuestionControllerTest extends AnalysisTestSupport {

    @MockitoSpyBean LlmClient llmClient;
    @MockitoSpyBean CodeQuestionSaveService saveService;

    static final String SERVICE =
            "package shop;\n"
                    + "class OrderService {\n"
                    + "    @Transactional\n"
                    + "    Order save(Order order) {\n"
                    + "        return repository.save(order);\n"
                    + "    }\n"
                    + "}\n";

    long file(long analysisId, String path, String content, boolean selected) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, ?, 'service', SHA2(?, 256), ?)",
                analysisId,
                path,
                TestBlobs.put(jdbc, content),
                selected);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** 공개 DONE 분석: 선정 OrderService, 선정 밖 SecretConfig(경로·내용에 order). */
    long sample(long owner) {
        long id = insertAnalysis(owner, "DONE", null, false, "shop");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        file(id, "src/order/OrderService.java", SERVICE, true);
        file(
                id,
                "src/config/OrderSecretConfig.java",
                "class OrderSecretConfig { order hidden }",
                false);
        return id;
    }

    ResultActions ask(Long userId, long id, String body) throws Exception {
        MockHttpServletRequestBuilder request =
                post("/api/analyses/{id}/questions", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body);
        if (userId != null) request.header(HttpHeaders.AUTHORIZATION, bearer(userId));
        return mockMvc.perform(request);
    }

    ResultActions ask(Long userId, long id) throws Exception {
        return ask(userId, id, "{\"question\":\"Order 저장은 어디서 트랜잭션을 거나요?\"}");
    }

    String lastPrompt() {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, Mockito.atLeastOnce()).complete(captor.capture());
        return captor.getValue().prompt();
    }

    static LlmResponse response(String json) {
        return new LlmResponse(json, "mock", 0, 0);
    }

    @Test
    void AC18_질문하면_201과_출처가_붙은_답을_받고_저장된다() throws Exception {
        long me = createUser("wp11qa1", "BEGINNER");
        long id = sample(me);

        String json =
                ask(me, id)
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.id").isNumber())
                        .andExpect(jsonPath("$.question").value("Order 저장은 어디서 트랜잭션을 거나요?"))
                        .andExpect(jsonPath("$.found").value(true))
                        .andExpect(jsonPath("$.answer").isString())
                        .andExpect(jsonPath("$.citations[0].fileId").isNumber())
                        .andExpect(
                                jsonPath("$.citations[0].path")
                                        .value("src/order/OrderService.java"))
                        .andExpect(jsonPath("$.citations[0].startLine").value(1))
                        .andExpect(jsonPath("$.citations[0].endLine").value(5))
                        .andExpect(jsonPath("$.createdAt").exists())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        long qid = ((Number) JsonPath.read(json, "$.id")).longValue();

        Map<String, Object> row =
                jdbc.queryForMap("SELECT * FROM code_questions WHERE id = ?", qid);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("user_id")).isEqualTo(me);
        assertThat((String) row.get("citations")).contains("src/order/OrderService.java");
    }

    @Test
    void AC19_주인은_선정_밖_파일까지_후보로_쓰고_줄_번호_붙은_조각을_넣는다() throws Exception {
        long me = createUser("wp11qa2", "BEGINNER");
        long id = sample(me);

        ask(me, id).andExpect(status().isCreated());

        String prompt = lastPrompt();
        assertThat(prompt)
                .contains("<<<CHUNK 1 path=src/order/OrderService.java lines=1-7>>>")
                .contains("3|     @Transactional")
                .contains("src/config/OrderSecretConfig.java");
    }

    @Test
    void AC20_주인이_아니면_선정_파일_조각만_쓰고_질문은_질문한_회원_것이다() throws Exception {
        long me = createUser("wp11qa3", "BEGINNER");
        long other = createUser("wp11qa4", "BEGINNER");
        long id = sample(me);

        ask(other, id)
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.citations[*].path")
                                .value(contains("src/order/OrderService.java")));

        String prompt = lastPrompt();
        assertThat(prompt)
                .contains("src/order/OrderService.java")
                .doesNotContain("OrderSecretConfig");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_questions WHERE analysis_id = ? AND"
                                        + " user_id = ?",
                                Long.class,
                                id,
                                other))
                .isEqualTo(1L);
        // 주인 목록에는 남의 질문이 보이지 않는다 (AC29)
        mockMvc.perform(
                        get("/api/analyses/{id}/questions", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void AC20_비밀_링크로는_비공개_분석의_선정_파일만_쓴다() throws Exception {
        long me = createUser("wp11qa5", "BEGINNER");
        long other = createUser("wp11qa6", "BEGINNER");
        long id = sample(me);
        jdbc.update("UPDATE analyses SET is_public = FALSE WHERE id = ?", id);
        String json =
                mockMvc.perform(
                                post("/api/analyses/{id}/share-links", id)
                                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"expiresInDays\":7}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String token = JsonPath.read(json, "$.token");

        ask(other, id)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(
                        post("/api/analyses/{id}/questions", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(other))
                                .header("X-Share-Token", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"question\":\"order 저장\"}"))
                .andExpect(status().isCreated());
        assertThat(lastPrompt()).doesNotContain("OrderSecretConfig");
    }

    @Test
    void AC21_조각_밖_출처는_버리고_남은_출처가_없으면_found_false() throws Exception {
        long me = createUser("wp11qa7", "BEGINNER");
        long id = sample(me);
        doReturn(
                        response(
                                "{\"found\":true,\"answer\":\"여기입니다 [1] 그리고 [9]\","
                                    + "\"citations\":[{\"chunk\":1,\"startLine\":3,\"endLine\":4},"
                                    + "{\"chunk\":1,\"startLine\":5,\"endLine\":99},"
                                    + "{\"chunk\":9,\"startLine\":1,\"endLine\":2}]}"))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA));

        ask(me, id)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.citations.length()").value(1))
                .andExpect(jsonPath("$.citations[0].startLine").value(3))
                .andExpect(jsonPath("$.answer").value("여기입니다 [1] 그리고"));

        doReturn(
                        response(
                                "{\"found\":true,\"answer\":\"지어낸 답 [1]\","
                                    + "\"citations\":[{\"chunk\":1,\"startLine\":50,\"endLine\":60}]}"))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA));
        ask(me, id)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.found").value(false))
                .andExpect(jsonPath("$.citations.length()").value(0))
                .andExpect(
                        jsonPath("$.answer")
                                .value("이 분석의 코드에서 근거를 찾지 못했어요. 질문을 파일·함수 이름으로 좁혀 보세요."));
    }

    @Test
    void AC22_LLM이_found_false면_안내_문구이고_후보가_없으면_LLM을_부르지_않는다() throws Exception {
        long me = createUser("wp11qa8", "BEGINNER");
        long id = sample(me);
        doReturn(response("{\"found\":false,\"answer\":\"\",\"citations\":[]}"))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA));
        ask(me, id).andExpect(jsonPath("$.found").value(false));
        Mockito.clearInvocations(llmClient);

        ask(me, id, "{\"question\":\"zebra quantum\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.found").value(false))
                .andExpect(jsonPath("$.citations.length()").value(0));
        verify(llmClient, never()).complete(argThat(r -> r != null && r.stage() == LlmStage.QA));
    }

    @Test
    void AC25_하루_20회를_쓰면_429이고_LLM_실패는_세지_않으며_지운_질문은_센다() throws Exception {
        long me = createUser("wp11qa9", "BEGINNER");
        long id = sample(me);
        for (int i = 0; i < 19; i++) {
            jdbc.update(
                    "INSERT INTO code_question_usages (user_id, question_id, requested_at) VALUES"
                            + " (?, NULL, NOW())",
                    me);
        }
        // LLM 실패는 세지 않는다 (AC28)
        doThrow(new BusinessException(ErrorCode.LLM_503))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA));
        ask(me, id)
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("QA_502"));
        Mockito.reset(llmClient);

        ask(me, id).andExpect(status().isCreated());
        ask(me, id)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("QA_429"))
                .andExpect(jsonPath("$.message").value("오늘 코드 질문 횟수(20회)를 모두 썼습니다"));

        mockMvc.perform(get("/api/users/me/ai-usage").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.items[?(@.kind == 'QA')].used").value(contains(20)))
                .andExpect(jsonPath("$.items[?(@.kind == 'QA')].remaining").value(contains(0)));
    }

    @Test
    void AC26_검증_비회원_남의_비공개_지운_진행_중() throws Exception {
        long me = createUser("wp11qa10", "BEGINNER");
        long other = createUser("wp11qa11", "BEGINNER");
        long id = sample(me);

        ask(me, id, "{\"question\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        ask(me, id, "{\"question\":\"" + "가".repeat(501) + "\"}")
                .andExpect(status().isBadRequest());
        ask(me, id, "{\"question\":\"q\",\"presetKey\":\"nope\"}")
                .andExpect(status().isBadRequest());
        ask(null, id)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));

        jdbc.update("UPDATE analyses SET is_public = FALSE WHERE id = ?", id);
        ask(other, id)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));

        long running = insertAnalysis(me, "EXPLAINING", null, false, "run");
        ask(me, running)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_031"));

        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", id);
        ask(me, id).andExpect(status().isNotFound());
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_question_usages WHERE user_id = ?",
                                Long.class,
                                me))
                .isZero();
    }

    @Test
    void AC27_붙인_파일_줄_범위가_후보_맨_앞이고_볼_수_없는_파일은_404_범위가_틀리면_400() throws Exception {
        long me = createUser("wp11qa12", "BEGINNER");
        long other = createUser("wp11qa13", "BEGINNER");
        long id = sample(me);
        long secret =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_files WHERE analysis_id = ? AND path LIKE"
                                + " '%Secret%'",
                        Long.class, id);
        long service =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_files WHERE analysis_id = ? AND path LIKE"
                                + " '%OrderService%'",
                        Long.class, id);

        ask(
                        me,
                        id,
                        "{\"question\":\"zebra\",\"fileId\":"
                                + service
                                + ",\"startLine\":3,\"endLine\":5}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.citations[0].startLine").value(3));
        assertThat(lastPrompt())
                .contains("<<<CHUNK 1 path=src/order/OrderService.java lines=3-5>>>");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT start_line FROM code_questions WHERE analysis_id = ? AND"
                                        + " file_id = ?",
                                Integer.class,
                                id,
                                service))
                .isEqualTo(3);

        ask(other, id, "{\"question\":\"order\",\"fileId\":" + secret + "}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        ask(
                        me,
                        id,
                        "{\"question\":\"order\",\"fileId\":"
                                + service
                                + ",\"startLine\":5,\"endLine\":3}")
                .andExpect(status().isBadRequest());
        ask(
                        me,
                        id,
                        "{\"question\":\"order\",\"fileId\":"
                                + service
                                + ",\"startLine\":1,\"endLine\":99}")
                .andExpect(status().isBadRequest());
        ask(me, id, "{\"question\":\"order\",\"startLine\":1,\"endLine\":2}")
                .andExpect(status().isBadRequest());
    }

    long usages(long userId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM code_question_usages WHERE user_id = ?", Long.class, userId);
    }

    @Test
    void AC25_답을_만드는_중_하루_상한에_걸리면_503_LLM_001이고_횟수를_세지_않는다() throws Exception {
        long me = createUser("wp11qa20", "BEGINNER");
        long id = sample(me);
        doThrow(new LlmBudgetExceededException())
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA));

        ask(me, id)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("LLM_001"));
        assertThat(usages(me)).isZero();
    }

    @Test
    void AC28_답을_받은_뒤_저장이_실패해도_FAILED이고_횟수를_세지_않는다() throws Exception {
        long me = createUser("wp11qa21", "BEGINNER");
        long id = sample(me);
        doThrow(new IllegalStateException("저장 실패"))
                .when(saveService)
                .complete(any(), anyBoolean(), any(), any());

        ask(me, id).andExpect(status().isInternalServerError());
        assertThat(
                        jdbc.queryForObject(
                                "SELECT status FROM code_questions WHERE user_id = ?",
                                String.class,
                                me))
                .isEqualTo("FAILED");
        assertThat(usages(me)).isZero();
    }

    @Test
    void AC27_줄_범위_없이_빈_파일을_붙여도_201이다() throws Exception {
        long me = createUser("wp11qa22", "BEGINNER");
        long id = sample(me);
        long empty = file(id, "src/order/Empty.java", "", true);

        ask(me, id, "{\"question\":\"order 저장\",\"fileId\":" + empty + "}")
                .andExpect(status().isCreated());
    }

    @Test
    void AC28_LLM_형식_오류가_두_번이면_502이고_FAILED로_남아_목록에_없다() throws Exception {
        long me = createUser("wp11qa14", "BEGINNER");
        long id = sample(me);
        doReturn(response("not json"))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA));

        ask(me, id)
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("QA_502"))
                .andExpect(jsonPath("$.message").value("답을 만들지 못했어요. 횟수는 차감되지 않았어요"));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT status FROM code_questions WHERE user_id = ?",
                                String.class,
                                me))
                .isEqualTo("FAILED");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_question_usages WHERE user_id = ?",
                                Long.class,
                                me))
                .isZero();
        mockMvc.perform(
                        get("/api/analyses/{id}/questions", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void AC29_내_질문만_최신순으로_받고_분석을_지우면_질문이_지워지며_횟수는_남는다() throws Exception {
        long me = createUser("wp11qa15", "BEGINNER");
        long id = sample(me);
        ask(me, id, "{\"question\":\"order 첫 질문\"}").andExpect(status().isCreated());
        ask(me, id, "{\"question\":\"order 둘째 질문\",\"presetKey\":\"storage\"}")
                .andExpect(status().isCreated());

        mockMvc.perform(
                        get("/api/analyses/{id}/questions", id)
                                .param("page", "1")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[0].question").value("order 둘째 질문"))
                .andExpect(jsonPath("$.items[0].presetKey").value("storage"))
                .andExpect(jsonPath("$.items[1].question").value("order 첫 질문"));
        mockMvc.perform(get("/api/analyses/{id}/questions", id))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                                        "/api/analyses/{id}", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_questions WHERE analysis_id = ?",
                                Long.class,
                                id))
                .isZero();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_question_usages WHERE user_id = ?",
                                Long.class,
                                me))
                .isEqualTo(2L);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
        "entry, 이 프로젝트는 어디서 시작하나요?",
        "storage, 데이터는 어디에 저장되나요?",
        "errors, 오류는 어떻게 처리하나요?"
    })
    void AU1_AC14_추천_질문은_검색_근거가_비어도_진입점_선별_파일로_답한다(String preset, String text) throws Exception {
        long me = createUser("au1qa" + preset, "BEGINNER");
        long id = sample(me);

        ask(me, id, "{\"question\":\"" + text + "\",\"presetKey\":\"" + preset + "\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.citations[0].path").value("src/order/OrderService.java"));
    }

    @Test
    void AU1_AC14_개요형_질문은_미리_정한_질문이_아니어도_진입점으로_답하고_무관한_질문은_그대로다() throws Exception {
        long me = createUser("au1qa4", "BEGINNER");
        long id = sample(me);

        ask(me, id, "{\"question\":\"이 프로젝트 전체 흐름은?\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.found").value(true));
        ask(me, id, "{\"question\":\"zebra quantum\"}").andExpect(jsonPath("$.found").value(false));
    }
}
