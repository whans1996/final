package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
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
                        + " VALUES (?, 'Spring', 'JUNIOR', ?, ?, 'SEED')",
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
                .doesNotContain("FR1c 해설", "정답 보기: ");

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
}
