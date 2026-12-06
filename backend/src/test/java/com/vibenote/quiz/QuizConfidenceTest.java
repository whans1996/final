package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-7 AC5: 퀴즈 답의 확신 체크와 간격 복습 (docs/specs/WP-7-learning-loop.md). 고정 시각 2026-11-19 17:30, "내일" =
 * 11-20.
 */
class QuizConfidenceTest extends QuizTestSupport {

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

    private long todo(long userId, long conceptId, String date, int step) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, step)"
                        + " VALUES (?, ?, ?, 'TODO', 'MANUAL', ?)",
                userId,
                conceptId,
                date,
                step);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private Map<String, Object> planRow(long planId) {
        return jdbc.queryForMap(
                "SELECT DATE_FORMAT(plan_date, '%Y-%m-%d') AS plan_date, status, step, grade,"
                        + " done_via FROM review_plans WHERE id = ?",
                planId);
    }

    private List<Map<String, Object>> todos(long userId, long conceptId) {
        return jdbc.queryForList(
                "SELECT id, DATE_FORMAT(plan_date, '%Y-%m-%d') AS plan_date, step, source_plan_id"
                    + " FROM review_plans WHERE user_id = ? AND concept_id = ? AND status = 'TODO'",
                userId, conceptId);
    }

    @Test
    void WP7_AC5_확신하고_틀리면_TODO를_내일_단계_0으로_당긴다() throws Exception {
        long u = createUser("wp7c1");
        long a = insertConcept("f14-test-wp7c1-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);
        long plan = todo(u, a, "2026-11-30", 3);

        submit(u, quiz, q.get(0), 1, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("RESET"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-20"));

        assertThat(planRow(plan))
                .containsEntry("plan_date", "2026-11-20")
                .containsEntry("status", "TODO");
        assertThat(((Number) planRow(plan).get("step")).intValue()).isZero();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT confident FROM quiz_answers WHERE question_id = ?",
                                Boolean.class,
                                q.get(0)))
                .isTrue();
    }

    @Test
    void WP7_AC5_확신_없이_틀리면_지금처럼_이미_있음이다() throws Exception {
        long u = createUser("wp7c2");
        long a = insertConcept("f14-test-wp7c2-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);
        long plan = todo(u, a, "2026-11-30", 3);

        submit(u, quiz, q.get(0), 1, 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("ALREADY_PLANNED"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-30"));
        assertThat(planRow(plan)).containsEntry("plan_date", "2026-11-30");
        assertThat(((Number) planRow(plan).get("step")).intValue()).isEqualTo(3);
    }

    @Test
    void WP7_AC5_확신하고_틀렸는데_TODO가_없으면_내일_새로_넣는다() throws Exception {
        long u = createUser("wp7c3");
        long a = insertConcept("f14-test-wp7c3-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);

        submit(u, quiz, q.get(0), 2, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("ADDED"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-20"));
        assertThat(todos(u, a)).hasSize(1);
    }

    @Test
    void WP7_AC5_확신하고_맞혀_학습함이_되면_알았음으로_다음_회차를_만든다() throws Exception {
        long u = createUser("wp7c4");
        long a = insertConcept("f14-test-wp7c4-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0}, a, a);
        long plan = todo(u, a, "2026-11-19", 1);

        submit(u, quiz, q.get(0), 0, 1, q.get(1), 0, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("COMPLETED"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-19"))
                .andExpect(jsonPath("$.results[0].review.grade").value("GOOD"))
                .andExpect(jsonPath("$.results[0].review.nextPlanDate").value("2026-11-26"));

        assertThat(planRow(plan))
                .containsEntry("status", "DONE")
                .containsEntry("grade", "GOOD")
                .containsEntry("done_via", "QUIZ");
        List<Map<String, Object>> next = todos(u, a);
        assertThat(next).hasSize(1);
        assertThat(next.get(0)).containsEntry("plan_date", "2026-11-26");
        assertThat(((Number) next.get(0).get("step")).intValue()).isEqualTo(2);
        assertThat(((Number) next.get(0).get("source_plan_id")).longValue()).isEqualTo(plan);
    }

    @Test
    void WP7_AC5_같은_퀴즈를_다시_맞혀도_날짜가_오지_않은_다음_회차는_끝내지_않는다() throws Exception {
        long u = createUser("wp7c7");
        long a = insertConcept("f14-test-wp7c7-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);
        todo(u, a, "2026-11-19", 1);

        submit(u, quiz, q.get(0), 0, 1)
                .andExpect(jsonPath("$.results[0].review.action").value("COMPLETED"))
                .andExpect(jsonPath("$.results[0].review.nextPlanDate").value("2026-11-26"));
        // "다시 풀기"로 또 맞혀도 11-26 회차는 그날이 오기 전에는 그대로 (간격·복습 챌린지가 연달아 오르지 않는다, PR 리뷰)
        submit(u, quiz, q.get(0), 0, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review").value(nullValue()));
        List<Map<String, Object>> next = todos(u, a);
        assertThat(next).hasSize(1);
        assertThat(next.get(0)).containsEntry("plan_date", "2026-11-26");
        assertThat(((Number) next.get(0).get("step")).intValue()).isEqualTo(2);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id = ? AND status ="
                                        + " 'DONE'",
                                Integer.class,
                                u))
                .isEqualTo(1);
    }

    @Test
    void WP7_AC5_평가한_원래_계획을_지워도_날짜가_오지_않은_다음_회차는_퀴즈로_끝내지_않는다() throws Exception {
        long u = createUser("wp7c8");
        long a = insertConcept("f14-test-wp7c8-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);
        long plan = todo(u, a, "2026-11-19", 1);
        submit(u, quiz, q.get(0), 0, 1)
                .andExpect(jsonPath("$.results[0].review.nextPlanDate").value("2026-11-26"));

        // 완료 기록을 지우면 다음 회차의 source_plan_id가 NULL이 된다 (Codex 리뷰)
        mockMvc.perform(
                        delete("/api/review-plans/{id}", plan)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isNoContent());
        submit(u, quiz, q.get(0), 0, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review").value(nullValue()));
        List<Map<String, Object>> next = todos(u, a);
        assertThat(next).hasSize(1);
        assertThat(next.get(0)).containsEntry("plan_date", "2026-11-26");
        assertThat(((Number) next.get(0).get("step")).intValue()).isEqualTo(2);
    }

    @Test
    void WP7_AC5_확신_오답으로_당길_때_옮길_계획_자신의_날짜는_빈_날로_본다() throws Exception {
        long u = createUser("wp7c9");
        long a = insertConcept("f14-test-wp7c9-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);
        todo(u, a, "2026-11-20", 0);
        // 확신 없이 맞혀 내일 계획이 DONE, 어려움의 다음 회차는 내일이 차 있어 모레(11-21)
        submit(u, quiz, q.get(0), 0, 0)
                .andExpect(jsonPath("$.results[0].review.nextPlanDate").value("2026-11-21"));

        // 확신하고 틀리면 내일(DONE이 있음) 다음 빈 날 = 자기 날짜 11-21에 둔다. 11-22로 미루지 않는다 (Codex 리뷰)
        submit(u, quiz, q.get(0), 1, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-21"));
        List<Map<String, Object>> next = todos(u, a);
        assertThat(next).hasSize(1);
        assertThat(next.get(0)).containsEntry("plan_date", "2026-11-21");
        assertThat(((Number) next.get(0).get("step")).intValue()).isZero();
    }

    @Test
    void WP7_AC5_확신_없는_정답이_섞이면_어려움으로_평가한다() throws Exception {
        long u = createUser("wp7c5");
        long a = insertConcept("f14-test-wp7c5-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0}, a, a);
        long plan = todo(u, a, "2026-11-19", 1);

        submit(u, quiz, q.get(0), 0, 1, q.get(1), 0, 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[1].review.grade").value("HARD"))
                .andExpect(jsonPath("$.results[1].review.nextPlanDate").value("2026-11-22"));
        assertThat(planRow(plan)).containsEntry("grade", "HARD");
    }

    @Test
    void WP7_AC5_confident를_생략하면_false다() throws Exception {
        long u = createUser("wp7c6");
        long a = insertConcept("f14-test-wp7c6-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);

        mockMvc.perform(
                        post("/api/quizzes/{quizId}/attempts", quiz)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"answers\":[{\"questionId\":%d,\"selectedIndex\":1}]}"
                                                .formatted(q.get(0))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("ADDED"))
                .andExpect(jsonPath("$.results[0].review.grade").value(nullValue()));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT confident FROM quiz_answers WHERE question_id = ?",
                                Boolean.class,
                                q.get(0)))
                .isFalse();
    }
}
