package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * FR-1c RAG 넓히기 (docs/specs/FR-1-flow-redesign.md 2.3절 AC29~AC31): 이 분석의 개념 카드·NCS, 질문한 회원 본인의 학습
 * 기록, 남의 공개 분석은 선정 파일만.
 */
class CodeQuestionKnowledgeTest extends AnalysisTestSupport {

    @MockitoSpyBean LlmClient llmClient;

    static final String SERVICE =
            "package shop;\n"
                    + "class OrderService {\n"
                    + "    @Transactional\n"
                    + "    Order save(Order order) {\n"
                    + "        return repository.save(order);\n"
                    + "    }\n"
                    + "}\n";

    /** 이 테스트가 넣은 NCS 단위를 지운다 (NcsUnitSeedTest가 ncs_units 전체 수를 센다) */
    @AfterEach
    void cleanUpNcs() {
        jdbc.update("DELETE FROM concept_ncs_units WHERE ncs_code LIKE 'FR1C-%'");
        jdbc.update("DELETE FROM ncs_units WHERE code LIKE 'FR1C-%'");
    }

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

    long concept(String name, String summary, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'Spring', 'JUNIOR', ?, ?, 'AI')",
                name,
                summary,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    void link(long analysisId, long conceptId) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)",
                analysisId,
                conceptId);
    }

    void ncs(long conceptId, String code, String name) {
        jdbc.update(
                "INSERT INTO ncs_units (code, name, level, definition, large_class, middle_class,"
                        + " small_class, sub_class) VALUES (?, ?, 3, '정의', '대', '중', '소', '세')",
                code,
                name);
        jdbc.update(
                "INSERT INTO concept_ncs_units (concept_id, ncs_code) VALUES (?, ?)",
                conceptId,
                code);
    }

    /** 이 분석 퀴즈에 문항 하나를 만들고 그 회원이 틀리게 푼 기록을 남긴다. */
    void wrongAnswer(long analysisId, long userId, String question) {
        jdbc.update("INSERT IGNORE INTO quizzes (analysis_id) VALUES (?)", analysisId);
        long quiz =
                jdbc.queryForObject(
                        "SELECT id FROM quizzes WHERE analysis_id = ?", Long.class, analysisId);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index)"
                        + " VALUES (?, ?, JSON_ARRAY('가', '나'), 0)",
                quiz,
                question);
        long q = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO quiz_attempts (quiz_id, user_id, score, total) VALUES (?, ?, 0, 1)",
                quiz,
                userId);
        long attempt = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO quiz_answers (attempt_id, question_id, selected_index, is_correct)"
                        + " VALUES (?, ?, 1, FALSE)",
                attempt,
                q);
    }

    long quizQuestion(long analysisId, String question, String explanation) {
        jdbc.update("INSERT IGNORE INTO quizzes (analysis_id) VALUES (?)", analysisId);
        long quiz =
                jdbc.queryForObject(
                        "SELECT id FROM quizzes WHERE analysis_id = ?", Long.class, analysisId);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, question, choices, answer_index, explanation)"
                        + " VALUES (?, ?, JSON_ARRAY('저장과 재고 차감을 한 트랜잭션으로 묶어 함께 되돌린다', '로그만 남긴다'),"
                        + " 0, ?)",
                quiz,
                question,
                explanation);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    static final String LEAK =
            "{\"reply\":\"정답은 저장과 재고 차감을 한 트랜잭션으로 묶어 함께 되돌린다 입니다\",\"hint\":\"h\","
                    + "\"askBack\":\"a?\",\"citations\":[]}";
    static final String CLEAN =
            "{\"reply\":\"save 메서드 위를 먼저 보세요\",\"hint\":\"OrderService 3번 줄\","
                    + "\"askBack\":\"이 어노테이션이 없으면 어떻게 될까요?\",\"citations\":[]}";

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
    void FR1c_AC29_질문과_맞는_카드_최대_2장과_NCS가_출처로_나오고_프롬프트에_들어간다() throws Exception {
        long me = createUser("fr1ckn01", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        file(id, "src/order/OrderService.java", SERVICE, true);
        long tx = concept("FR1c트랜잭션", "여러 저장을 한 단위로 묶어 실패하면 되돌린다", "PUBLISHED");
        ncs(tx, "FR1C-NCS-1", "FR1c 데이터베이스 구현");
        link(id, tx);
        long hidden = concept("FR1c숨긴트랜잭션", "트랜잭션 숨김 카드", "HIDDEN");
        link(id, hidden);
        long other = concept("무관화면카드ZQ", "전혀 다른 화면 이야기", "PUBLISHED");
        link(id, other);

        ask(me, id, "{\"question\":\"Order save의 FR1c트랜잭션은 어디서 거나요?\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.citations[0].kind").value("CODE"))
                .andExpect(
                        jsonPath("$.citations[?(@.kind=='CARD')].conceptId")
                                .value(org.hamcrest.Matchers.contains((int) tx)))
                .andExpect(
                        jsonPath("$.citations[?(@.kind=='NCS')].ref")
                                .value(org.hamcrest.Matchers.contains("FR1c 데이터베이스 구현")));

        assertThat(lastPrompt())
                .contains("<<<CARDS>>>", "FR1c트랜잭션: 여러 저장을", "NCS: FR1c 데이터베이스 구현")
                .doesNotContain("FR1c숨긴트랜잭션", "무관화면카드ZQ")
                .contains("이 개념 카드");
    }

    @Test
    void FR1c_AC29_서랍에_연_카드는_분석에_연결되지_않아도_맨_앞이다() throws Exception {
        long me = createUser("fr1ckn02", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        file(id, "src/order/OrderService.java", SERVICE, true);
        long opened = concept("FR1c열린카드", "서랍에서 연 카드", "PUBLISHED");

        ask(
                        me,
                        id,
                        "{\"question\":\"Order save는 무엇을 하나요?\",\"context\":{\"conceptId\":"
                                + opened
                                + "}}")
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.citations[?(@.kind=='CARD')].ref")
                                .value(org.hamcrest.Matchers.contains("FR1c열린카드")));
    }

    @Test
    void FR1c_AC30_본인_오답만_기록으로_들어가고_남의_오답은_들어가지_않는다() throws Exception {
        long me = createUser("fr1ckn03", "SENIOR");
        long other = createUser("fr1ckn04", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        file(id, "src/order/OrderService.java", SERVICE, true);
        wrongAnswer(id, me, "FR1c 내가 틀린 문항");
        wrongAnswer(id, other, "FR1c 남이 틀린 문항");

        ask(me, id, "{\"question\":\"Order save는 어디서 트랜잭션을 거나요?\"}")
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.citations[?(@.kind=='RECORD')].ref")
                                .value(org.hamcrest.Matchers.contains("내 학습 기록: 틀린 문항 1개")));
        assertThat(lastPrompt())
                .contains("<<<RECORD>>>", "내 수준: 숙련", "틀린 문항: FR1c 내가 틀린 문항")
                .doesNotContain("FR1c 남이 틀린 문항");

        Mockito.clearInvocations(llmClient);
        ask(other, id, "{\"question\":\"Order save는 어디서 트랜잭션을 거나요?\"}")
                .andExpect(status().isCreated());
        assertThat(lastPrompt())
                .contains("내 수준: 입문", "틀린 문항: FR1c 남이 틀린 문항")
                .doesNotContain("FR1c 내가 틀린 문항");
    }

    @Test
    void UX18_AC23_힌트로_되묻기를_켜면_규칙에_힌트_지시가_들어가고_끄면_없다() throws Exception {
        long me = createUser("ux18hint1", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        file(id, "src/order/OrderService.java", SERVICE, true);

        ask(me, id, "{\"question\":\"Order save는 어디서 해요?\",\"context\":{\"hint\":true}}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.context.hint").value(true));
        ask(me, id, "{\"question\":\"Order save는 어디서 해요?\"}").andExpect(status().isCreated());

        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, Mockito.atLeastOnce()).complete(captor.capture());
        List<LlmRequest> qa =
                captor.getAllValues().stream().filter(r -> r.stage() == LlmStage.QA).toList();
        assertThat(qa.getFirst().prompt()).contains("힌트로 되묻기").doesNotContain("{{mode}}");
        assertThat(qa.getLast().prompt()).doesNotContain("힌트로 되묻기", "{{mode}}");
    }

    @Test
    void FR1c_AC33_배우기_방에서_문항을_풀면_QA_COACH로_힌트와_되묻기를_주고_정답은_프롬프트에_없다() throws Exception {
        long me = createUser("fr1ckn07", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        file(id, "src/order/OrderService.java", SERVICE, true);
        long qq = quizQuestion(id, "FR1c save에 붙은 어노테이션의 역할은?", "FR1c 해설: 실패하면 저장 전체를 롤백한다는 뜻이다");

        ask(
                        me,
                        id,
                        "{\"question\":\"Order save 답이"
                                + " 뭐예요?\",\"room\":\"LEARN\",\"context\":{\"quizQuestionId\":"
                                + qq
                                + "}}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.room").value("LEARN"))
                .andExpect(
                        jsonPath("$.answer")
                                .value(org.hamcrest.Matchers.containsString("되물어 볼게요")));

        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, Mockito.atLeastOnce()).complete(captor.capture());
        assertThat(captor.getValue().stage()).isEqualTo(LlmStage.QA_COACH);
        assertThat(captor.getValue().prompt())
                .contains("<<<QUIZ>>>", "FR1c save에 붙은 어노테이션의 역할은?", "file=")
                // 해설은 빼고, 보기는 번호만 붙여 둘 다 같은 모양으로 (어느 쪽이 정답인지 표시 없음, 리뷰)
                .doesNotContain("FR1c 해설")
                .containsSubsequence("1) 저장과 재고 차감을 한 트랜잭션으로 묶어 함께 되돌린다", "2) 로그만 남긴다");
        String quizBlock =
                captor.getValue()
                        .prompt()
                        .substring(captor.getValue().prompt().indexOf("<<<QUIZ>>>"));
        quizBlock = quizBlock.substring(0, quizBlock.indexOf("<<<END QUIZ>>>"));
        assertThat(quizBlock).doesNotContainIgnoringCase("정답").doesNotContain("answer");

        // 다른 방이면 문항이 있어도 기존 QA로 바로 답한다 (AC32)
        Mockito.clearInvocations(llmClient);
        ask(
                        me,
                        id,
                        "{\"question\":\"Order save는"
                                + " 어디서?\",\"room\":\"MAP\",\"context\":{\"quizQuestionId\":"
                                + qq
                                + "}}")
                .andExpect(status().isCreated());
        verify(llmClient).complete(argThat(r -> r != null && r.stage() == LlmStage.QA));
    }

    @Test
    void FR1c_AC34_정답과_겹치면_한_번_다시_만들고_또_겹치면_힌트만_고정_문구() throws Exception {
        long me = createUser("fr1ckn08", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        file(id, "src/order/OrderService.java", SERVICE, true);
        long qq = quizQuestion(id, "FR1c 역할은?", null);
        String body =
                "{\"question\":\"Order save 정답 알려"
                        + " 주세요\",\"room\":\"LEARN\",\"context\":{\"quizQuestionId\":"
                        + qq
                        + "}}";

        doReturn(new LlmResponse(LEAK, "mock", 0, 0), new LlmResponse(CLEAN, "mock", 0, 0))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA_COACH));
        ask(me, id, body)
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.answer")
                                .value(org.hamcrest.Matchers.startsWith("save 메서드 위를 먼저")));
        verify(llmClient, times(2))
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA_COACH));

        Mockito.clearInvocations(llmClient);
        doReturn(new LlmResponse(LEAK, "mock", 0, 0))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA_COACH));
        ask(me, id, body)
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.answer").value(org.hamcrest.Matchers.startsWith("힌트만 드릴게요")));
        verify(llmClient, times(2))
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA_COACH));
        // AC38: 다시 만든 것도 한 질문으로 센다
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_question_usages WHERE user_id = ?",
                                Long.class,
                                me))
                .isEqualTo(2L);
    }

    @Test
    void FR1c_AC31_남의_공개_분석은_맥락으로도_선정_밖_파일을_붙일_수_없다() throws Exception {
        long owner = createUser("fr1ckn05", "JUNIOR");
        long other = createUser("fr1ckn06", "JUNIOR");
        long id = insertAnalysis(owner, "DONE", null, false, "shop");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        file(id, "src/order/OrderService.java", SERVICE, true);
        long secret = file(id, "src/order/OrderSecret.java", "class OrderSecret { order }", false);

        ask(other, id, "{\"question\":\"order\",\"context\":{\"fileId\":" + secret + "}}")
                .andExpect(status().isNotFound());
        ask(other, id, "{\"question\":\"Order save는 어디서 하나요?\"}").andExpect(status().isCreated());
        assertThat(lastPrompt()).contains("OrderService.java").doesNotContain("OrderSecret");
    }

    @Test
    void FR1c_AC31_AC33_남의_공개_분석에서는_문항_번호를_보내도_퀴즈를_프롬프트에_넣지_않고_일반_답으로_리뷰() throws Exception {
        long owner = createUser("fr1ckn07", "JUNIOR");
        long other = createUser("fr1ckn08", "JUNIOR");
        long id = insertAnalysis(owner, "DONE", null, false, "shop");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        file(id, "src/order/OrderService.java", SERVICE, true);
        long qq = quizQuestion(id, "FR1c 남의 문항 본문", "FR1c 남의 해설");

        ask(
                        other,
                        id,
                        "{\"question\":\"Order save는 어디서 하나요?\",\"room\":\"LEARN\","
                                + "\"context\":{\"quizQuestionId\":"
                                + qq
                                + "}}")
                .andExpect(status().isCreated())
                // 코치로 답하지 않았으니 저장한 맥락에 문항이 없다 (화면이 힌트 모드로 보이지 않게)
                .andExpect(jsonPath("$.room").value("LEARN"))
                .andExpect(jsonPath("$.context.quizQuestionId").doesNotExist());
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, Mockito.atLeastOnce()).complete(captor.capture());
        assertThat(captor.getValue().stage()).isEqualTo(LlmStage.QA);
        assertThat(captor.getValue().prompt()).doesNotContain("FR1c 남의 문항 본문", "저장과 재고 차감");
    }

    @Test
    void FR1c_AC29_주인이_숨긴_연결과_공개_전_카드는_서랍에서_열어도_나오지_않는다_리뷰() throws Exception {
        long me = createUser("fr1ckn09", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        file(id, "src/order/OrderService.java", SERVICE, true);
        long hiddenLink = concept("FR1c숨긴연결Order", "Order 저장 이야기", "PUBLISHED");
        link(id, hiddenLink);
        jdbc.update(
                "UPDATE analysis_concepts SET hidden_at = NOW() WHERE analysis_id = ? AND"
                        + " concept_id = ?",
                id,
                hiddenLink);
        long draft = concept("FR1c초안카드Order", "Order 초안 요약", "DRAFT");
        // 분석에 연결됐어도 공개 전(DRAFT)이면 카드 링크·메모·복습이 404라 출처로 내지 않는다 (Codex 리뷰)
        link(id, concept("FR1c연결초안Order", "Order 연결된 초안", "DRAFT"));

        ask(
                        me,
                        id,
                        "{\"question\":\"Order save는 어디서 하나요?\",\"context\":{\"conceptId\":"
                                + draft
                                + "}}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.citations[?(@.kind=='CARD')]").isEmpty());
        assertThat(lastPrompt()).doesNotContain("FR1c숨긴연결Order", "FR1c초안카드Order", "FR1c연결초안Order");
    }

    @Test
    void FR1c_AC33_코드와_안_맞는_질문도_푸는_문항의_근거_줄을_붙여_코치가_답하고_문항_코드를_보여_준다_Codex() throws Exception {
        long me = createUser("fr1ckn13", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        file(id, "src/order/OrderService.java", SERVICE, true);
        long qq = quizQuestion(id, "FR1c 빈칸에 들어갈 어노테이션은?", "FR1c 해설");
        jdbc.update(
                "UPDATE quiz_questions SET type = 'CODE_BLANK', code = 'FR1c코드 ____ Order"
                        + " save(Order order)', evidence = JSON_OBJECT('path',"
                        + " 'src/order/OrderService.java', 'quote', '@Transactional') WHERE id = ?",
                qq);

        // "힌트 주세요"는 파일 어디에도 없는 낱말이라 검색 후보가 비지만, 문항 근거 줄을 고정 후보로 넣는다
        ask(
                        me,
                        id,
                        "{\"question\":\"힌트"
                                + " 주세요\",\"room\":\"LEARN\",\"context\":{\"quizQuestionId\":"
                                + qq
                                + "}}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.citations[0].path").value("src/order/OrderService.java"));

        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, Mockito.atLeastOnce()).complete(captor.capture());
        assertThat(captor.getValue().stage()).isEqualTo(LlmStage.QA_COACH);
        assertThat(captor.getValue().prompt())
                .contains("@Transactional", "FR1c코드 ____ Order save(Order order)")
                .doesNotContain("FR1c 해설");
    }

    @Test
    void FR1c_AC33_흐름_확인_문항이면_그_단계_줄을_붙여_코치가_답한다_Codex() throws Exception {
        long me = createUser("fr1ckn14", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        long fileId = file(id, "src/order/OrderService.java", SERVICE, true);
        jdbc.update(
                "INSERT INTO analysis_flow_units (analysis_id, no, method, path, title, steps,"
                        + " grounded, created_at) VALUES (?, 1, 'POST', '/orders', '주문 만들기', ?, 1,"
                        + " NOW())",
                id,
                "[{\"order\":1,\"fileId\":" + fileId + ",\"startLine\":3,\"endLine\":5}]");
        long unit = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        long qq = quizQuestion(id, "FR1c 이 코드 다음에 실행되는 곳은?", "FR1c 해설");
        jdbc.update(
                "UPDATE quiz_questions SET type = 'PREDICT_NEXT', flow_unit_id = ?, step_order = 1"
                        + " WHERE id = ?",
                unit,
                qq);

        ask(
                        me,
                        id,
                        "{\"question\":\"힌트"
                                + " 주세요\",\"room\":\"LEARN\",\"context\":{\"quizQuestionId\":"
                                + qq
                                + "}}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.citations[0].startLine").value(3));
        verify(llmClient).complete(argThat(r -> r != null && r.stage() == LlmStage.QA_COACH));
    }

    @Test
    void FR1c_AC28_AC30_대화를_다시_불러도_방_맥락이_나오고_kind_없는_예전_출처는_CODE로_읽는다_리뷰() throws Exception {
        long me = createUser("fr1ckn10", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        file(id, "src/order/OrderService.java", SERVICE, true);
        String created =
                ask(
                                me,
                                id,
                                "{\"question\":\"Order save는 어디서 하나요?\",\"room\":\"MAP\","
                                    + "\"context\":{\"room\":\"MAP\",\"nodeId\":\"module:order\"}}")
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        long qid = objectMapper.readTree(created).path("id").asLong();
        // V89 전 질문처럼 kind 없는 출처 JSON
        jdbc.update(
                "UPDATE code_questions SET citations = JSON_ARRAY(JSON_OBJECT('fileId', 1, 'path',"
                        + " 'src/old/Old.java', 'startLine', 2, 'endLine', 3)) WHERE id = ?",
                qid);

        mockMvc.perform(
                        get("/api/analyses/{id}/conversations/{c}", id, qid)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].room").value("MAP"))
                .andExpect(jsonPath("$[0].context.nodeId").value("module:order"))
                .andExpect(jsonPath("$[0].citations[0].kind").value("CODE"))
                .andExpect(jsonPath("$[0].citations[0].path").value("src/old/Old.java"));
    }

    @Test
    void FR1c_AC30_설명을_통과한_흐름이_내_학습_기록으로_들어간다_리뷰() throws Exception {
        long me = createUser("fr1ckn11", "SENIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        file(id, "src/order/OrderService.java", SERVICE, true);
        jdbc.update(
                "INSERT INTO analysis_flow_units (analysis_id, no, method, path, title, steps,"
                    + " grounded, created_at) VALUES (?, 1, 'POST', '/orders', 'FR1c 주문 만들기 흐름',"
                    + " JSON_ARRAY(), 1, NOW())",
                id);
        long unit =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_flow_units WHERE analysis_id = ?", Long.class, id);
        jdbc.update(
                "INSERT INTO self_explanations (user_id, flow_unit_id, text, status, passed,"
                        + " requested_at) VALUES (?, ?, '내 설명', 'DONE', 1, NOW())",
                me,
                unit);

        ask(me, id, "{\"question\":\"Order save는 어디서 하나요?\"}")
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.citations[?(@.kind=='RECORD')].ref")
                                .value(
                                        org.hamcrest.Matchers.contains(
                                                org.hamcrest.Matchers.containsString(
                                                        "설명 통과 흐름 1개"))));
        assertThat(lastPrompt()).contains("- 내 수준: 숙련", "설명 통과 흐름", "FR1c 주문 만들기 흐름");
    }

    @Test
    void FR1c_AC38_코치_답_형식_오류가_두_번이면_QA_502이고_횟수는_차감되지_않는다_리뷰() throws Exception {
        long me = createUser("fr1ckn12", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "shop");
        file(id, "src/order/OrderService.java", SERVICE, true);
        long qq = quizQuestion(id, "FR1c 역할은?", null);
        doReturn(new LlmResponse("not json", "mock", 0, 0))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA_COACH));

        ask(
                        me,
                        id,
                        "{\"question\":\"Order save 힌트 주세요\",\"room\":\"LEARN\","
                                + "\"context\":{\"quizQuestionId\":"
                                + qq
                                + "}}")
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("QA_502"));
        verify(llmClient, times(2))
                .complete(argThat(r -> r != null && r.stage() == LlmStage.QA_COACH));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_question_usages WHERE user_id = ?",
                                Long.class,
                                me))
                .isZero();
    }
}
