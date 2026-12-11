package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * L-1c AC3~AC7: 제출 결과의 문항별 복습 처리 {@code review}와 정답이면 복습 완료 (docs/specs/L-1c-loop-close.md). 고정 시각
 * 2026-11-19 17:30, "내일" = 11-20.
 */
class QuizAttemptReviewTest extends QuizTestSupport {

    private ResultActions submit(long userId, long quizId, long... pairs) throws Exception {
        StringBuilder body = new StringBuilder("{\"answers\": [");
        for (int i = 0; i < pairs.length; i += 2) {
            if (i > 0) {
                body.append(',');
            }
            body.append(
                    "{\"questionId\": %d, \"selectedIndex\": %d}"
                            .formatted(pairs[i], pairs[i + 1]));
        }
        return mockMvc.perform(
                post("/api/quizzes/{quizId}/attempts", quizId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.append("]}").toString()));
    }

    private long plan(long userId, long conceptId, String date, String status) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via) VALUES (?, ?, ?, ?, 'MANUAL', IF(? = 'DONE', NOW(), NULL),"
                        + " IF(? = 'DONE', 'CHECK', NULL))",
                userId,
                conceptId,
                date,
                status,
                status,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private Map<String, Object> planRow(long planId) {
        return jdbc.queryForMap(
                "SELECT status, done_via, done_at FROM review_plans WHERE id = ?", planId);
    }

    @Test
    void AC3_이번_풀이로_학습함이_되면_그_개념의_TODO가_퀴즈로_완료된다() throws Exception {
        long u = createUser("l1c3u");
        long a = insertConcept("f14-test-l1c3-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0}, a, a);
        long planId = plan(u, a, "2026-11-25", "TODO");

        submit(u, quiz, q.get(0), 0, q.get(1), 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("COMPLETED"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-25"))
                .andExpect(jsonPath("$.results[1].review.action").value("COMPLETED"))
                .andExpect(jsonPath("$.reviewAdded", hasSize(0)));

        Map<String, Object> row = planRow(planId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("done_via")).isEqualTo("QUIZ");
        assertThat(row.get("done_at")).isEqualTo(FIXED_NOW);
    }

    @Test
    void 이슈464_AC7_같은_날_틀린_뒤_다시_맞히면_TODO를_끝내지_않고_내일_다시_확인으로_둔다() throws Exception {
        long u = createUser("l1c464u");
        long a = insertConcept("f14-test-464-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);
        long planId = plan(u, a, "2026-11-19", "TODO"); // 오늘 날짜 계획

        submit(u, quiz, q.get(0), 1).andExpect(status().isCreated());
        // 해설을 본 직후 같은 날 다시 맞힘: 인출 연습이 아니라 완료하지 않고 내일(빈 날)로 옮긴다
        submit(u, quiz, q.get(0), 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("RECHECK"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-20"))
                .andExpect(jsonPath("$.results[0].review.grade").value(nullValue()));

        Map<String, Object> row = planRow(planId);
        assertThat(row.get("status")).isEqualTo("TODO");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT DATE_FORMAT(plan_date, '%Y-%m-%d') FROM review_plans WHERE"
                                        + " id = ?",
                                String.class, planId))
                .isEqualTo("2026-11-20");
    }

    @Test
    void 이슈464_AC7_다른_날_틀린_것이면_지금처럼_완료한다() throws Exception {
        long u = createUser("l1c464v");
        long a = insertConcept("f14-test-464-b", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);
        long planId = plan(u, a, "2026-11-19", "TODO");
        submit(u, quiz, q.get(0), 1).andExpect(status().isCreated());
        jdbc.update(
                "UPDATE quiz_attempts SET created_at = created_at - INTERVAL 1 DAY WHERE user_id ="
                        + " ?",
                u);

        submit(u, quiz, q.get(0), 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("COMPLETED"));
        assertThat(planRow(planId).get("status")).isEqualTo("DONE");
    }

    @Test
    void K2b_AC9_능력단위로_담은_NCS_TODO도_정답으로_학습함이_되면_퀴즈로_완료된다() throws Exception {
        long u = createUser("k2b9u");
        long a = insertConcept("f14-test-k2b9-a", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);
        long planId = plan(u, a, "2026-11-25", "TODO");
        jdbc.update("UPDATE review_plans SET reason = 'NCS' WHERE id = ?", planId);

        submit(u, quiz, q.get(0), 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("COMPLETED"));

        Map<String, Object> row = planRow(planId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("done_via")).isEqualTo("QUIZ");
    }

    @Test
    void AC3_체크로_읽음이던_카드가_학습함이_되면_체크_계획이_퀴즈_완료로_바뀌고_review는_null이다() throws Exception {
        long u = createUser("l1c3c");
        long a = insertConcept("f14-test-l1c3-checked", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);
        long planId = plan(u, a, "2026-11-18", "DONE");
        Object doneAt = planRow(planId).get("done_at");

        submit(u, quiz, q.get(0), 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review").value(nullValue()));

        Map<String, Object> row = planRow(planId);
        assertThat(row.get("done_via")).isEqualTo("QUIZ");
        assertThat(row.get("done_at")).isEqualTo(doneAt); // 완료 시각은 그대로
    }

    @Test
    void AC3_다른_문항이_오답_노트에_남아_있으면_TODO는_그대로이고_review는_null이다() throws Exception {
        long u = createUser("l1c3b");
        long a = insertConcept("f14-test-l1c3b-a", "PUBLISHED");
        long otherQuiz = insertQuiz(insertAnalysis(u, false));
        List<Long> other = insertQuestions(otherQuiz, new int[] {0}, a);
        insertAttempt(otherQuiz, u, LocalDateTime.of(2026, 11, 18, 9, 0), other, 1);
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);
        long planId = plan(u, a, "2026-11-25", "TODO");

        submit(u, quiz, q.get(0), 0)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].correct").value(true))
                .andExpect(jsonPath("$.results[0].review").value(nullValue()));

        assertThat(planRow(planId).get("status")).isEqualTo("TODO");
    }

    @Test
    void AC4_오답은_내일부터_그_카드의_계획이_없는_가장_이른_날에_넣는다() throws Exception {
        long u = createUser("l1c4u");
        long fresh = insertConcept("f14-test-l1c4-fresh", "PUBLISHED");
        long doneTomorrow = insertConcept("f14-test-l1c4-done", "PUBLISHED");
        plan(u, doneTomorrow, "2026-11-20", "DONE");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0}, fresh, doneTomorrow, fresh);

        submit(u, quiz, q.get(0), 1, q.get(1), 1, q.get(2), 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("ADDED"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-20"))
                .andExpect(jsonPath("$.results[1].review.action").value("ADDED"))
                .andExpect(jsonPath("$.results[1].review.planDate").value("2026-11-21"))
                // 같은 개념의 두 번째 오답도 같은 결과
                .andExpect(jsonPath("$.results[2].review.action").value("ADDED"))
                .andExpect(jsonPath("$.results[2].review.planDate").value("2026-11-20"))
                .andExpect(jsonPath("$.reviewAdded", hasSize(2)))
                .andExpect(
                        jsonPath("$.reviewAdded[0].conceptId")
                                .value(Math.min(fresh, doneTomorrow)));

        assertThat(
                        count(
                                "review_plans",
                                "user_id = ? AND concept_id = ? AND status = 'TODO' AND plan_date ="
                                        + " '2026-11-21' AND reason = 'WRONG'",
                                u,
                                doneTomorrow))
                .isEqualTo(1);
    }

    @Test
    void AC5_TODO가_이미_있으면_넣지_않고_그_날짜를_알린다() throws Exception {
        long u = createUser("l1c5u");
        long a = insertConcept("f14-test-l1c5-a", "PUBLISHED");
        plan(u, a, "2026-11-25", "TODO");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, a);

        submit(u, quiz, q.get(0), 2)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].review.action").value("ALREADY_PLANNED"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-25"))
                .andExpect(jsonPath("$.reviewAdded", hasSize(0)));

        assertThat(count("review_plans", "user_id = ? AND concept_id = ?", u, a)).isEqualTo(1);
    }

    @Test
    void AC6_검수_중_카드는_복습에_넣고_카드가_없거나_숨김이면_넣지_않는다() throws Exception {
        long u = createUser("l1c6u");
        long draft = insertConcept("f14-test-l1c6-draft", "DRAFT");
        long hidden = insertConcept("f14-test-l1c6-hidden", "HIDDEN");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0}, draft, hidden, null);

        submit(u, quiz, q.get(0), 1, q.get(1), 1, q.get(2), 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.results[0].concept").value(nullValue()))
                .andExpect(jsonPath("$.results[0].review.action").value("CARD_PENDING"))
                .andExpect(jsonPath("$.results[0].review.planDate").value("2026-11-20"))
                .andExpect(jsonPath("$.results[1].review.action").value("NO_CARD"))
                .andExpect(jsonPath("$.results[1].review.planDate").value(nullValue()))
                .andExpect(jsonPath("$.results[2].review.action").value("NO_CARD"))
                .andExpect(jsonPath("$.reviewAdded", hasSize(0)));

        assertThat(
                        count(
                                "review_plans",
                                "user_id = ? AND concept_id = ? AND status = 'TODO' AND plan_date ="
                                        + " '2026-11-20'",
                                u,
                                draft))
                .isEqualTo(1);
        assertThat(count("review_plans", "user_id = ? AND concept_id = ?", u, hidden)).isZero();
        // 공개되기 전에는 복습 목록에 보이지 않는다 (F-15)
        mockMvc.perform(get("/api/review-plans").header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void AC7_복습_처리가_없는_정답과_지난_풀이_상세의_review는_null이다() throws Exception {
        long u = createUser("l1c7u");
        long a = insertConcept("f14-test-l1c7-a", "PUBLISHED");
        long b = insertConcept("f14-test-l1c7-b", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0}, a, b);

        String body =
                submit(u, quiz, q.get(0), 0, q.get(1), 1)
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.results[0].review").value(nullValue()))
                        .andExpect(jsonPath("$.results[1].review.action").value("ADDED"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        long attemptId = objectMapper.readTree(body).get("attemptId").asLong();

        mockMvc.perform(
                        get("/api/quizzes/{quizId}/attempts/{attemptId}", quiz, attemptId)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].review").value(nullValue()))
                .andExpect(jsonPath("$.results[1].review").value(nullValue()));
    }
}
