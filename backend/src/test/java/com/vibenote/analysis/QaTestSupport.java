package com.vibenote.analysis;

import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import com.vibenote.analysis.qa.CodeQuestionSaveService;
import com.vibenote.common.TestBlobs;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-15 대화 테스트 공용 (WP-11 {@code CodeQuestionControllerTest}와 같은 분석 모양). mock LLM, spy로 프롬프트를 본다.
 */
abstract class QaTestSupport extends AnalysisTestSupport {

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

    ResultActions ask(long userId, long analysisId, String question, Long conversationId)
            throws Exception {
        String body =
                "{\"question\":\""
                        + question
                        + "\""
                        + (conversationId == null ? "" : ",\"conversationId\":" + conversationId)
                        + "}";
        return mockMvc.perform(
                post("/api/analyses/{id}/questions", analysisId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    /** 물어서 받은 conversationId. */
    long askOk(long userId, long analysisId, String question, Long conversationId)
            throws Exception {
        String json =
                ask(userId, analysisId, question, conversationId)
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return ((Number) JsonPath.read(json, "$.conversationId")).longValue();
    }

    long usages(long userId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM code_question_usages WHERE user_id = ?", Long.class, userId);
    }

    /** 이번 테스트에서 공급자 체인에 보낸 QA 프롬프트들 (보낸 순). */
    List<String> qaPrompts() {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, Mockito.atLeast(0)).complete(captor.capture());
        return captor.getAllValues().stream()
                .filter(r -> r.stage() == LlmStage.QA)
                .map(LlmRequest::prompt)
                .toList();
    }

    String lastQaPrompt() {
        List<String> prompts = qaPrompts();
        return prompts.get(prompts.size() - 1);
    }

    /** 프롬프트의 {@code <<<HISTORY>>>} … {@code <<<END HISTORY>>>} 안. */
    static String history(String prompt) {
        // 규칙 문장에도 구분자 이름이 나오므로 "이전 대화" 절 뒤에서 찾는다
        int section = prompt.indexOf("## 이전 대화");
        int start = prompt.indexOf("<<<HISTORY>>>", section);
        int end = prompt.indexOf("<<<END HISTORY>>>", start);
        return prompt.substring(start + "<<<HISTORY>>>".length(), end).strip();
    }

    static LlmResponse response(String json) {
        return new LlmResponse(json, "mock", 0, 0);
    }
}
