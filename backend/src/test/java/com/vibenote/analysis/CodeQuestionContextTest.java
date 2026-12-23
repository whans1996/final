package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.sample.SampleFlowFiles;
import com.vibenote.common.TestBlobs;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * FR-1c 서랍 묻기의 방·맥락 (docs/specs/FR-1-flow-redesign.md 0.2절, 2.3절 AC28). 맥락의 파일·줄과 흐름 단계 조각이 검색 조각 맨
 * 앞에 들어가고, 질문에 방·맥락이 남는다.
 */
class CodeQuestionContextTest extends AnalysisTestSupport {

    @MockitoBean SampleFlowFiles sampleFlowFiles;
    @MockitoSpyBean LlmClient llmClient;

    static final String SERVICE =
            "package shop;\n"
                    + "class OrderService {\n"
                    + "    @Transactional\n"
                    + "    Order save(Order order) {\n"
                    + "        return repository.save(order);\n"
                    + "    }\n"
                    + "}\n";

    static final String CONTROLLER =
            "package shop;\n"
                    + "class OrderController {\n"
                    + "    @PostMapping(\"/orders\")\n"
                    + "    Order create(Order order) { return service.save(order); }\n"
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

    long flowUnit(long analysisId, String stepsJson) {
        jdbc.update(
                "INSERT INTO analysis_flow_units (analysis_id, no, method, path, title, steps,"
                        + " grounded, created_at) VALUES (?, 1, 'POST', '/orders', '주문 만들기', ?,"
                        + " 1, ?)",
                analysisId,
                stepsJson,
                LocalDateTime.now());
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    ResultActions ask(long userId, long id, String body) throws Exception {
        return mockMvc.perform(
                post("/api/analyses/{id}/questions", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    String lastPrompt() {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, Mockito.atLeastOnce()).complete(captor.capture());
        return captor.getValue().prompt();
    }

    @Test
    void FR1c_AC28_맥락의_파일_줄과_흐름_단계가_검색_조각_맨_앞이고_방과_맥락이_저장된다() throws Exception {
        long me = createUser("fr1cqa01", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        long service = file(id, "src/order/OrderService.java", SERVICE, true);
        long controller = file(id, "src/order/OrderController.java", CONTROLLER, true);
        long unit =
                flowUnit(
                        id,
                        "[{\"order\":1,\"fileId\":"
                                + controller
                                + ",\"startLine\":3,\"endLine\":4},"
                                + "{\"order\":2,\"fileId\":"
                                + service
                                + ",\"startLine\":3,\"endLine\":5}]");

        ask(
                        me,
                        id,
                        "{\"question\":\"zebra\",\"room\":\"MAP\",\"context\":{\"room\":\"MAP\","
                                + "\"fileId\":"
                                + controller
                                + ",\"startLine\":2,\"endLine\":3,\"nodeId\":\"module:order\","
                                + "\"flowUnitId\":"
                                + unit
                                + ",\"stepOrder\":2}}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.room").value("MAP"))
                .andExpect(jsonPath("$.context.flowUnitId").value(unit))
                .andExpect(jsonPath("$.context.nodeId").value("module:order"));

        String prompt = lastPrompt();
        assertThat(prompt)
                .contains("<<<CHUNK 1 path=src/order/OrderController.java lines=2-3>>>")
                .contains("<<<CHUNK 2 path=src/order/OrderService.java lines=3-5>>>");
        assertThat(
                        jdbc.queryForMap(
                                "SELECT room, file_id, start_line,"
                                        + " JSON_EXTRACT(context, '$.flowUnitId') AS unit,"
                                        + " JSON_UNQUOTE(JSON_EXTRACT(context, '$.nodeId')) AS node"
                                        + " FROM code_questions WHERE analysis_id = ?",
                                id))
                .containsEntry("room", "MAP")
                .containsEntry("file_id", controller)
                .containsEntry("start_line", 2)
                .containsEntry("node", "module:order");
    }

    @Test
    void FR1c_AC28_없는_흐름_단계는_건너뛰고_방_없는_예전_요청도_그대로_받는다() throws Exception {
        long me = createUser("fr1cqa02", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        long service = file(id, "src/order/OrderService.java", SERVICE, true);
        long unit =
                flowUnit(
                        id,
                        "[{\"order\":1,\"fileId\":" + service + ",\"startLine\":3,\"endLine\":5}]");

        ask(
                        me,
                        id,
                        "{\"question\":\"zebra\",\"room\":\"LEARN\",\"context\":{\"flowUnitId\":"
                                + unit
                                + ",\"stepOrder\":9}}")
                .andExpect(status().isCreated());
        ask(
                        me,
                        id,
                        "{\"question\":\"zebra\",\"context\":{\"flowUnitId\":"
                                + (unit + 1000)
                                + ",\"stepOrder\":1}}")
                .andExpect(status().isCreated());
        ask(me, id, "{\"question\":\"Order 저장은 어디서 하나요?\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.room").doesNotExist());
    }

    @Test
    void FR1c_AC28_맥락의_줄_범위가_틀리거나_모르는_방이면_400() throws Exception {
        long me = createUser("fr1cqa03", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        long service = file(id, "src/order/OrderService.java", SERVICE, true);

        ask(
                        me,
                        id,
                        "{\"question\":\"order\",\"context\":{\"fileId\":"
                                + service
                                + ",\"startLine\":5,\"endLine\":3}}")
                .andExpect(status().isBadRequest());
        ask(me, id, "{\"question\":\"order\",\"room\":\"KITCHEN\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void UX17_AC42_공식_샘플의_흐름이_연_파일은_남도_줄을_골라_물을_수_있다() throws Exception {
        long owner = createUser("ux17qa01", "BEGINNER");
        long other = createUser("ux17qa02", "BEGINNER");
        long id = insertAnalysis(owner, "DONE", null, false, "shop");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        long opened = file(id, "src/order/OrderService.java", SERVICE, false);
        long hidden = file(id, "src/order/OrderController.java", CONTROLLER, false);
        long unit =
                flowUnit(
                        id,
                        "[{\"order\":1,\"fileId\":" + opened + ",\"startLine\":3,\"endLine\":5}]");
        given(sampleFlowFiles.openFileIds(id)).willReturn(Set.of(opened));

        ask(other, id, "{\"question\":\"zebra\",\"fileId\":" + opened + "}")
                .andExpect(status().isCreated());
        assertThat(lastPrompt()).contains("path=src/order/OrderService.java");
        ask(
                        other,
                        id,
                        "{\"question\":\"zebra\",\"room\":\"LEARN\",\"context\":{\"flowUnitId\":"
                                + unit
                                + ",\"stepOrder\":1}}")
                .andExpect(status().isCreated());
        assertThat(lastPrompt()).contains("path=src/order/OrderService.java lines=3-5");
        ask(other, id, "{\"question\":\"zebra\",\"fileId\":" + hidden + "}")
                .andExpect(status().isNotFound());
    }
}
