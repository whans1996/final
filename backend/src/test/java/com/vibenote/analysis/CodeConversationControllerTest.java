package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** WP-15 대화 목록·조회·삭제 (docs/specs/WP-15-spring-ai-chat.md AC13·AC14, V59). */
class CodeConversationControllerTest extends QaTestSupport {

    ResultActions list(Long userId, long analysisId, String query) throws Exception {
        var request = get("/api/analyses/{id}/conversations" + query, analysisId);
        if (userId != null) request.header(HttpHeaders.AUTHORIZATION, bearer(userId));
        return mockMvc.perform(request);
    }

    ResultActions one(long userId, long analysisId, long cid) throws Exception {
        return mockMvc.perform(
                get("/api/analyses/{id}/conversations/{cid}", analysisId, cid)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    ResultActions remove(Long userId, long analysisId, long cid) throws Exception {
        var request = delete("/api/analyses/{id}/conversations/{cid}", analysisId, cid);
        if (userId != null) request.header(HttpHeaders.AUTHORIZATION, bearer(userId));
        return mockMvc.perform(request);
    }

    void at(long cid, LocalDateTime time) {
        jdbc.update("UPDATE code_questions SET created_at = ? WHERE thread_id = ?", time, cid);
    }

    @Test
    void AC13_내_대화만_마지막_질문_최신순으로_제목_턴_수와_함께_받는다() throws Exception {
        long me = createUser("wp15v1", "BEGINNER");
        long stranger = createUser("wp15v2", "BEGINNER");
        long id = sample(me);
        long older = askOk(me, id, "Order 첫 대화", null);
        askOk(me, id, "Order 첫 대화 이어서", older);
        long newer = askOk(me, id, "Order 둘째 대화", null);
        askOk(stranger, id, "Order 남의 대화", null);
        at(older, LocalDateTime.of(2026, 12, 11, 9, 0));
        at(newer, LocalDateTime.of(2026, 12, 11, 10, 0));

        list(me, id, "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(
                        jsonPath("$.items[*].conversationId", contains((int) newer, (int) older)))
                .andExpect(jsonPath("$.items[0].title").value("Order 둘째 대화"))
                .andExpect(jsonPath("$.items[0].turns").value(1))
                .andExpect(jsonPath("$.items[1].title").value("Order 첫 대화"))
                .andExpect(jsonPath("$.items[1].turns").value(2))
                .andExpect(jsonPath("$.items[0].lastAskedAt").value("2026-12-11T10:00:00"));

        list(me, id, "?page=2&size=1")
                .andExpect(jsonPath("$.items[*].conversationId", contains((int) older)));
    }

    @Test
    void AC13_V59_전_질문은_각자_1턴_대화이고_DONE_턴_없는_대화는_빠진다() throws Exception {
        long me = createUser("wp15v3", "BEGINNER");
        long id = sample(me);
        // V59 UPDATE가 채운 옛 행 모양: thread_id = id
        for (String q : new String[] {"옛 질문 1", "옛 질문 2"}) {
            jdbc.update(
                    "INSERT INTO code_questions (analysis_id, user_id, question, status, found,"
                            + " answer) VALUES (?, ?, ?, 'DONE', TRUE, '답')",
                    id,
                    me,
                    q);
            jdbc.update(
                    "UPDATE code_questions SET thread_id = id WHERE thread_id IS NULL AND user_id ="
                            + " ?",
                    me);
        }
        jdbc.update(
                "INSERT INTO code_questions (analysis_id, user_id, question, status) VALUES (?, ?,"
                        + " '실패', 'FAILED')",
                id,
                me);
        jdbc.update(
                "UPDATE code_questions SET thread_id = id WHERE thread_id IS NULL AND user_id = ?",
                me);

        list(me, id, "")
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[0].turns").value(1))
                .andExpect(jsonPath("$.items[1].turns").value(1));
        // 기존 질문 목록 항목에 conversationId가 더해진다
        mockMvc.perform(
                        get("/api/analyses/{id}/questions", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.items[0].conversationId").isNumber())
                .andExpect(jsonPath("$.items[0].question").exists());
    }

    @Test
    void AC13_비회원은_401_볼_수_없는_분석은_404() throws Exception {
        long me = createUser("wp15v4", "BEGINNER");
        long id = sample(me);
        long hidden = insertAnalysis(me, "DONE", null, false, "private");
        long stranger = createUser("wp15v5", "BEGINNER");

        list(null, id, "").andExpect(status().isUnauthorized());
        list(stranger, hidden, "")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }

    @Test
    void AC14_대화의_DONE_턴을_오래된_순으로_받고_남의_없는_대화는_404() throws Exception {
        long me = createUser("wp15v6", "BEGINNER");
        long stranger = createUser("wp15v7", "BEGINNER");
        long id = sample(me);
        long cid = askOk(me, id, "Order 하나", null);
        askOk(me, id, "Order 둘", cid);
        long theirs = askOk(stranger, id, "Order 남", null);

        one(me, id, cid)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].question").value("Order 하나"))
                .andExpect(jsonPath("$[1].question").value("Order 둘"))
                .andExpect(jsonPath("$[1].conversationId").value(cid))
                .andExpect(jsonPath("$[0].citations").isArray());
        one(me, id, theirs).andExpect(status().isNotFound());
        one(me, id, 999_999_999L).andExpect(status().isNotFound());
    }

    @Test
    void AC14_대화를_지우면_FAILED까지_모두_지우고_하루_사용_기록은_남는다() throws Exception {
        long me = createUser("wp15v8", "BEGINNER");
        long stranger = createUser("wp15v9", "BEGINNER");
        long id = sample(me);
        long cid = askOk(me, id, "Order 하나", null);
        askOk(me, id, "Order 둘", cid);
        jdbc.update(
                "INSERT INTO code_questions (analysis_id, user_id, thread_id, question, status)"
                        + " VALUES (?, ?, ?, '실패한 턴', 'FAILED')",
                id,
                me,
                cid);
        long keep = askOk(me, id, "Order 남길 대화", null);
        long theirs = askOk(stranger, id, "Order 남", null);

        remove(null, id, cid).andExpect(status().isUnauthorized());
        remove(me, id, theirs).andExpect(status().isNotFound());
        remove(me, id, cid).andExpect(status().isNoContent());

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_questions WHERE thread_id = ?",
                                Long.class,
                                cid))
                .isZero();
        assertThat(usages(me)).isEqualTo(3);
        one(me, id, keep).andExpect(status().isOk());
        remove(me, id, cid).andExpect(status().isNotFound());
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_questions WHERE thread_id = ?",
                                Long.class,
                                theirs))
                .isEqualTo(1);
    }

    @Test
    void AC14_답을_기다리는_턴이_있으면_409로_지우지_않는다() throws Exception {
        long me = createUser("wp15v10", "BEGINNER");
        long id = sample(me);
        long cid = askOk(me, id, "Order 하나", null);
        jdbc.update(
                "INSERT INTO code_questions (analysis_id, user_id, thread_id, question, status)"
                        + " VALUES (?, ?, ?, '기다리는 턴', 'PENDING')",
                id,
                me,
                cid);

        remove(me, id, cid)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QA_409"));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_questions WHERE thread_id = ?",
                                Long.class,
                                cid))
                .isEqualTo(2);
    }

    @Test
    void AC14_비밀_링크로_연_비공개_분석의_내_대화는_토큰으로_보고_지운다() throws Exception {
        long owner = createUser("wp15v11", "BEGINNER");
        long viewer = createUser("wp15v12", "BEGINNER");
        long id = sample(owner);
        jdbc.update("UPDATE analyses SET is_public = FALSE WHERE id = ?", id);
        String token =
                JsonPath.read(
                        mockMvc.perform(
                                        post("/api/analyses/{id}/share-links", id)
                                                .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content("{\"expiresInDays\":7}"))
                                .andExpect(status().isCreated())
                                .andReturn()
                                .getResponse()
                                .getContentAsString(),
                        "$.token");
        String answer =
                mockMvc.perform(
                                post("/api/analyses/{id}/questions", id)
                                        .header(HttpHeaders.AUTHORIZATION, bearer(viewer))
                                        .header("X-Share-Token", token)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"question\":\"order 저장\"}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        long cid = ((Number) JsonPath.read(answer, "$.conversationId")).longValue();

        remove(viewer, id, cid).andExpect(status().isNotFound());
        mockMvc.perform(
                        get("/api/analyses/{id}/conversations/{cid}", id, cid)
                                .header(HttpHeaders.AUTHORIZATION, bearer(viewer))
                                .header("X-Share-Token", token))
                .andExpect(status().isOk());
        mockMvc.perform(
                        delete("/api/analyses/{id}/conversations/{cid}", id, cid)
                                .header(HttpHeaders.AUTHORIZATION, bearer(viewer))
                                .header("X-Share-Token", token))
                .andExpect(status().isNoContent());
    }

    /** 앞 질문의 코드만 많은 대화에서 주제를 바꿔 물으면 이번 질문의 코드가 근거 자리를 얻는다 (배포 점검 12-23). */
    @Test
    void UX17_AC36_대화_중에_주제를_바꿔_물어도_이번_질문의_코드가_근거에_든다() throws Exception {
        long me = createUser("ux17qa1", "BEGINNER");
        long id = sample(me);
        for (int i = 1; i <= 9; i++) {
            file(id, "src/order/OrderSave" + i + "Service.java", SERVICE + "// " + i, true);
        }
        file(
                id,
                "src/auth/AuthService.java",
                "class AuthService { void signup(Request r) {"
                        + " users.add(passwordEncoder.encode(r.password())); } }",
                true);
        long cid = askOk(me, id, "OrderService에서 주문 저장은 어디서 트랜잭션을 거나요?", null);

        ask(me, id, "가입할 때 비밀번호는 어떻게 저장해?", cid);
        assertThat(lastQaPrompt()).contains("src/auth/AuthService.java");

        // 이어지는 질문은 그대로 앞 질문의 코드를 찾는다 (WP-15 AC10)
        long other = askOk(me, id, "OrderService에서 주문 저장은 어디서 트랜잭션을 거나요?", null);
        ask(me, id, "그럼 롤백은 언제 되나요?", other);
        assertThat(lastQaPrompt()).contains("OrderService.java");
    }
}
