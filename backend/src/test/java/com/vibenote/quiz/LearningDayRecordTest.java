package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-7 AC22: 하루 학습 기록 {@code learning_days} upsert (docs/specs/WP-7-learning-loop.md 2.4). 고정 시각
 * 2026-11-19 17:30 KST, 기록 날짜 = 11-19.
 */
class LearningDayRecordTest extends QuizTestSupport {

    private static final String TODAY = "2026-11-19";

    /** {@code answers}: [questionId, selectedIndex, confident(0·1)] 반복. */
    private ResultActions submit(long userId, long quizId, long... answers) throws Exception {
        StringBuilder body = new StringBuilder("{\"answers\": [");
        for (int i = 0; i < answers.length; i += 3) {
            if (i > 0) {
                body.append(',');
            }
            body.append(
                    "{\"questionId\": %d, \"selectedIndex\": %d, \"confident\": %b}"
                            .formatted(answers[i], answers[i + 1], answers[i + 2] == 1));
        }
        return mockMvc.perform(
                post("/api/quizzes/{quizId}/attempts", quizId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.append("]}").toString()));
    }

    private long todo(long userId, long conceptId, String date) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, step)"
                        + " VALUES (?, ?, ?, 'TODO', 'MANUAL', 0)",
                userId,
                conceptId,
                date);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private ResultActions grade(long userId, long planId) throws Exception {
        return mockMvc.perform(
                post("/api/review-plans/{id}/grade", planId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"grade\":\"GOOD\"}"));
    }

    private ResultActions openCard(long userId, long conceptId) throws Exception {
        return mockMvc.perform(
                get("/api/concepts/{id}", conceptId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private List<Map<String, Object>> days(long userId) {
        return jdbc.queryForList(
                "SELECT DATE_FORMAT(day, '%Y-%m-%d') AS day, quiz_count, review_count, read_count"
                        + " FROM learning_days WHERE user_id = ?",
                userId);
    }

    @Test
    void WP7_AC22_퀴즈_4문항_복습_평가_1개_카드_2장_읽기가_한_행으로_쌓인다() throws Exception {
        long u = createUser("learner");
        long cardA = insertConcept("f14-test-day-a", "PUBLISHED");
        long cardB = insertConcept("f14-test-day-b", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0, 0});
        long plan = todo(u, cardB, TODAY);

        submit(u, quiz, q.get(0), 0, 0, q.get(1), 1, 0, q.get(2), 0, 1, q.get(3), 2, 0)
                .andExpect(status().isCreated());
        grade(u, plan).andExpect(status().isOk());
        openCard(u, cardA).andExpect(status().isOk());
        openCard(u, cardA).andExpect(status().isOk()); // 같은 카드 같은 날은 1번
        openCard(u, cardB).andExpect(status().isOk());

        assertThat(days(u))
                .containsExactly(
                        Map.of("day", TODAY, "quiz_count", 4, "review_count", 1, "read_count", 2));
    }

    @Test
    void WP7_AC22_평가를_되돌리면_복습_수에서_뺀다() throws Exception {
        long u = createUser("learner");
        long card = insertConcept("f14-test-day-undo", "PUBLISHED");
        long plan = todo(u, card, TODAY);

        grade(u, plan).andExpect(status().isOk());
        mockMvc.perform(
                        delete("/api/review-plans/{id}/grade", plan)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk());

        assertThat(days(u)).hasSize(1);
        assertThat(days(u).getFirst()).containsEntry("review_count", 0);
    }

    @Test
    void 이슈464_AC1_같은_퀴즈를_같은_날_다시_풀어도_문항마다_한_번만_센다() throws Exception {
        long u = createUser("learner");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0});

        submit(u, quiz, q.get(0), 0, 0, q.get(1), 1, 0, q.get(2), 0, 0)
                .andExpect(status().isCreated());
        submit(u, quiz, q.get(0), 0, 0, q.get(1), 0, 0, q.get(2), 0, 0)
                .andExpect(status().isCreated());

        assertThat(days(u).getFirst()).containsEntry("quiz_count", 3);
    }

    @Test
    void 이슈464_AC2_퀴즈_정답으로_끝낸_복습은_복습_수에_다시_더하지_않는다() throws Exception {
        long u = createUser("learner");
        long card = insertConcept("f14-test-day-quiz", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {1}, card);
        todo(u, card, TODAY);

        submit(u, quiz, q.get(0), 1, 1).andExpect(status().isCreated());

        // 같은 답이 퀴즈 수에 이미 들어가 하루 목표(퀴즈 + 복습)를 두 번 채우지 않는다
        assertThat(days(u).getFirst())
                .containsEntry("quiz_count", 1)
                .containsEntry("review_count", 0)
                .containsEntry("read_count", 0);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id = ? AND status ="
                                        + " 'DONE' AND done_via = 'QUIZ'",
                                Integer.class,
                                u))
                .isEqualTo(1);
    }

    @Test
    void 이슈464_AC2_퀴즈로_끝낸_복습을_되돌려도_다른_복습_수를_빼지_않는다() throws Exception {
        long u = createUser("learner");
        long graded = insertConcept("f14-test-day-g", "PUBLISHED");
        long card = insertConcept("f14-test-day-q", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {1}, card);
        grade(u, todo(u, graded, TODAY)).andExpect(status().isOk());
        long quizPlan = todo(u, card, TODAY);
        submit(u, quiz, q.get(0), 1, 1).andExpect(status().isCreated());

        mockMvc.perform(
                        delete("/api/review-plans/{id}/grade", quizPlan)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk());

        assertThat(days(u).getFirst()).containsEntry("review_count", 1);
    }

    @Test
    void 이슈464_AC2_리뷰_퀴즈로_학습한_카드를_복습에서_평가하고_되돌리면_복습_수가_돌아온다() throws Exception {
        long u = createUser("learner");
        long card = insertConcept("f14-test-day-qg", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {1}, card);
        submit(u, quiz, q.get(0), 1, 1).andExpect(status().isCreated()); // TODO 없이 학습함
        long plan = todo(u, card, TODAY);

        // 학습함인 카드라 평가 완료 방식은 QUIZ지만, 복습 화면에서 한 평가라 복습 수에 든다
        grade(u, plan).andExpect(status().isOk());
        assertThat(days(u).getFirst()).containsEntry("review_count", 1);

        mockMvc.perform(
                        delete("/api/review-plans/{id}/grade", plan)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk());

        assertThat(days(u).getFirst()).containsEntry("review_count", 0);
    }

    @Test
    void WP7_AC22_비회원이_카드를_열면_기록하지_않는다() throws Exception {
        long card = insertConcept("f14-test-day-anon", "PUBLISHED");

        mockMvc.perform(get("/api/concepts/{id}", card)).andExpect(status().isOk());

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM learning_reads WHERE concept_id = ?",
                                Integer.class,
                                card))
                .isZero();
    }
}
