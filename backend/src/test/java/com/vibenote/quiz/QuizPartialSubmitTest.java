package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** WP-7 AC16: 틀린 문항만 다시 풀기 {@code partial} 제출 (docs/specs/WP-7-learning-loop.md 2.3, U3). */
class QuizPartialSubmitTest extends QuizTestSupport {

    /** {@code answers}: [questionId, selectedIndex] 반복. */
    private ResultActions submit(long userId, long quizId, Boolean partial, long... answers)
            throws Exception {
        StringBuilder body = new StringBuilder("{\"answers\": [");
        for (int i = 0; i < answers.length; i += 2) {
            if (i > 0) {
                body.append(',');
            }
            body.append(
                    "{\"questionId\": %d, \"selectedIndex\": %d}"
                            .formatted(answers[i], answers[i + 1]));
        }
        body.append(']');
        if (partial != null) {
            body.append(", \"partial\": ").append(partial);
        }
        return mockMvc.perform(
                post("/api/quizzes/{quizId}/attempts", quizId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.append('}').toString()));
    }

    @Test
    void WP7_AC16_partial이면_보낸_문항만_채점해_total이_그_수인_풀이로_저장한다() throws Exception {
        long u = createUser("partial");
        long c1 = insertConcept("f14-test-part-1", "PUBLISHED");
        long c2 = insertConcept("f14-test-part-2", "PUBLISHED");
        long analysis = insertAnalysis(u, false);
        long quiz = insertQuiz(analysis);
        List<Long> q = insertQuestions(quiz, new int[] {0, 1, 2, 3}, c1, c2, c1, c2);
        // 처음 풀이: 2·3·4번 틀림
        submit(u, quiz, null, q.get(0), 0, q.get(1), 0, q.get(2), 0, q.get(3), 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(1));

        submit(u, quiz, true, q.get(1), 1, q.get(2), 0, q.get(3), 3)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(2))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.results", hasSize(3)))
                .andExpect(jsonPath("$.results[0].questionId").value(q.get(1)));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT total FROM quiz_attempts WHERE user_id = ? ORDER BY id DESC"
                                        + " LIMIT 1",
                                Integer.class,
                                u))
                .isEqualTo(3);
        // 맞힌 문항(2·4번)은 오답 노트에서 빠지고 3번만 남는다
        mockMvc.perform(
                        get("/api/users/me/wrong-notes")
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1));
    }

    @Test
    void WP7_AC16_partial이_아니면_모든_문항이_필요하다() throws Exception {
        long u = createUser("partial400");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0});

        submit(u, quiz, null, q.get(0), 0)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("QUIZ_400"));
        submit(u, quiz, false, q.get(0), 0)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("QUIZ_400"));
    }

    @Test
    void WP7_AC16_partial이어도_없는_문항이나_같은_문항_두_번은_400() throws Exception {
        long u = createUser("partialbad");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0});

        submit(u, quiz, true, q.get(0), 0, 999_999L, 0)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("QUIZ_400"));
        submit(u, quiz, true, q.get(0), 0, q.get(0), 1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("QUIZ_400"));
        assertThat(count("quiz_attempts", "user_id = ?", u)).isZero();
    }

    @org.springframework.beans.factory.annotation.Autowired com.vibenote.team.TeamMapper teamMapper;

    @Test
    void WP7_AC16_partial_풀이는_지난_풀이와_팀_최근_풀이에서_빠진다() throws Exception {
        long owner = createUser("partialteam");
        long analysis = insertAnalysis(owner, false);
        long quiz = insertQuiz(analysis);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0, 0});
        long team = insertTeam(owner);
        share(team, analysis);
        submit(owner, quiz, null, q.get(0), 0, q.get(1), 0, q.get(2), 1, q.get(3), 1)
                .andExpect(status().isCreated());

        submit(owner, quiz, true, q.get(2), 0, q.get(3), 0).andExpect(status().isCreated());

        assertThat(count("quiz_attempts", "quiz_id = ? AND partial", quiz)).isEqualTo(1);
        mockMvc.perform(
                        get("/api/analyses/{id}/quiz", analysis)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(jsonPath("$.lastAttempt.score").value(2))
                .andExpect(jsonPath("$.lastAttempt.total").value(4));
        assertThat(teamMapper.findLatestAnswers(team, quiz))
                .hasSize(4)
                .allMatch(a -> a.total() == 4);
    }
}
