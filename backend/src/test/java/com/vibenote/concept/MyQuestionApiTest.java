package com.vibenote.concept;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** WP-7b 내 문항 (docs/specs/WP-7-learning-loop.md AC13, I5). */
@Transactional
class MyQuestionApiTest extends IntegrationTestBase {

    private static final String OX =
            "{\"type\":\"OX\",\"question\":\"JWT는 서버에 세션을 저장한다.\",\"choices\":[\"맞다\",\"아니다\"],"
                    + "\"answerIndex\":1,\"explanation\":\"서명으로 검증하므로 저장하지 않는다.\"}";
    private static final String MCQ =
            "{\"type\":\"MCQ\",\"question\":\"JWT 서명 검증에 필요한 것은?\",\"choices\":[\"비밀 키\",\"세션 ID\","
                    + "\"쿠키\",\"CSRF 토큰\"],\"answerIndex\":0,\"explanation\":null}";

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired UserService userService;

    private long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@wp7b.test", "vibe1234", name, "JUNIOR"));
    }

    private String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    private long insertConcept(String name, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, body, status, source)"
                        + " VALUES (?, 'cs', 'JUNIOR', '요약', '본문', ?, 'SEED')",
                name,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private ResultActions create(long userId, long conceptId, String json) throws Exception {
        return mockMvc.perform(
                post("/api/concepts/{id}/my-questions", conceptId)
                        .header("Authorization", bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json));
    }

    private long createdId(long userId, long conceptId, String json) throws Exception {
        String body =
                create(userId, conceptId, json)
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(body).get("id").asLong();
    }

    private ResultActions list(long userId, long conceptId) throws Exception {
        return mockMvc.perform(
                get("/api/concepts/{id}/my-questions", conceptId)
                        .header("Authorization", bearer(userId)));
    }

    @Test
    void WP7_AC13_만들고_내_것만_목록으로_보고_고치고_지운다() throws Exception {
        long me = createUser("wp7b13a");
        long other = createUser("wp7b13b");
        long card = insertConcept("zmq JWT", "PUBLISHED");

        create(me, card, OX)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("OX"))
                .andExpect(jsonPath("$.choices", hasSize(2)))
                .andExpect(jsonPath("$.answerIndex").value(1))
                .andExpect(jsonPath("$.explanation").value("서명으로 검증하므로 저장하지 않는다."));
        long mcq = createdId(me, card, MCQ);
        createdId(other, card, OX);

        list(me, card)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[1].id").value(mcq))
                .andExpect(jsonPath("$.items[1].choices", hasSize(4)));

        mockMvc.perform(
                        put("/api/concepts/{id}/my-questions/{qid}", card, mcq)
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(MCQ.replace("\"answerIndex\":0", "\"answerIndex\":2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(mcq))
                .andExpect(jsonPath("$.answerIndex").value(2));

        mockMvc.perform(
                        delete("/api/concepts/{id}/my-questions/{qid}", card, mcq)
                                .header("Authorization", bearer(me)))
                .andExpect(status().isNoContent());
        list(me, card).andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    void WP7_AC13_남의_문항은_404_QUIZ_404이고_비공개_카드는_404_CONCEPT_404() throws Exception {
        long me = createUser("wp7b13c");
        long other = createUser("wp7b13d");
        long card = insertConcept("zmq JWT", "PUBLISHED");
        long draft = insertConcept("zmq 초안", "DRAFT");
        long others = createdId(other, card, OX);

        mockMvc.perform(
                        put("/api/concepts/{id}/my-questions/{qid}", card, others)
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(OX))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUIZ_404"));
        mockMvc.perform(
                        delete("/api/concepts/{id}/my-questions/{qid}", card, others)
                                .header("Authorization", bearer(me)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUIZ_404"));
        create(me, draft, OX)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CONCEPT_404"));
        mockMvc.perform(get("/api/concepts/{id}/my-questions", card))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void WP7_AC13_유형별_선지_수_질문_길이_정답_위치가_맞지_않으면_400() throws Exception {
        long me = createUser("wp7b13e");
        long card = insertConcept("zmq JWT", "PUBLISHED");

        for (String bad :
                new String[] {
                    OX.replace("[\"맞다\",\"아니다\"]", "[\"맞다\",\"아니다\",\"모른다\",\"글쎄\"]"),
                    MCQ.replace(",\"CSRF 토큰\"", ""),
                    OX.replace("JWT는 서버에 세션을 저장한다.", "짧음"),
                    OX.replace("\"answerIndex\":1", "\"answerIndex\":2"),
                    OX.replace("\"type\":\"OX\"", "\"type\":\"CODE_BLANK\""),
                    MCQ.replace("\"쿠키\"", "\" \""),
                }) {
            create(me, card, bad)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"));
        }
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM user_questions WHERE user_id = ?",
                                Integer.class,
                                me))
                .isZero();
    }

    @Test
    void WP7_AC13_카드마다_20개까지이고_넘으면_409_CONCEPT_005() throws Exception {
        long me = createUser("wp7b13f");
        long card = insertConcept("zmq JWT", "PUBLISHED");
        for (int i = 0; i < 20; i++) {
            create(me, card, OX).andExpect(status().isCreated());
        }

        create(me, card, OX)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCEPT_005"));
    }

    @Test
    void WP7_AC13_오늘_복습_항목에_그_카드의_내_문항이_온다() throws Exception {
        long me = createUser("wp7b13g");
        long card = insertConcept("zmq JWT", "PUBLISHED");
        long q = createdId(me, card, OX);
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason) VALUES"
                        + " (?, ?, ?, 'TODO', 'WRONG')",
                me,
                card,
                LocalDate.now(ZoneId.of("Asia/Seoul")));

        mockMvc.perform(get("/api/review-plans/today").header("Authorization", bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].myQuestions", hasSize(1)))
                .andExpect(jsonPath("$.items[0].myQuestions[0].id").value(q))
                .andExpect(jsonPath("$.items[0].myQuestions[0].answerIndex").value(1));
    }

    @Test
    void WP7_AC13_탈퇴하면_그_회원의_내_문항을_지운다() throws Exception {
        long me = createUser("wp7b13h");
        long other = createUser("wp7b13i");
        long card = insertConcept("zmq JWT", "PUBLISHED");
        createdId(me, card, OX);
        createdId(me, card, MCQ);
        createdId(other, card, OX);

        mockMvc.perform(
                        delete("/api/users/me")
                                .header("Authorization", bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"password\":\"vibe1234\"}"))
                .andExpect(status().isNoContent());

        assertThat(count(me)).isZero();
        assertThat(count(other)).isEqualTo(1);
    }

    private int count(long userId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM user_questions WHERE user_id = ?", Integer.class, userId);
    }
}
