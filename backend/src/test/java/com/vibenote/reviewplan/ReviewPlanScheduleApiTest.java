package com.vibenote.reviewplan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-7b 간격 복습 [나중] (docs/specs/WP-7-learning-loop.md AC6 목표일 당김, AC7 날짜 바꾸기, AC8 복습 목록의
 * myLearning). 오늘 = 2026-11-20.
 */
class ReviewPlanScheduleApiTest extends ReviewPlanTestSupport {

    private ResultActions patchPlan(long userId, long planId, String json) throws Exception {
        return mockMvc.perform(
                patch("/api/review-plans/{id}", planId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json));
    }

    private ResultActions grade(long userId, long planId, String grade) throws Exception {
        return mockMvc.perform(
                post("/api/review-plans/{id}/grade", planId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"grade\":\"" + grade + "\"}"));
    }

    private void setTargetDate(long userId, String date) {
        jdbc.update("UPDATE users SET target_date = ? WHERE id = ?", date, userId);
    }

    private void setStep(long planId, int step) {
        jdbc.update("UPDATE review_plans SET step = ? WHERE id = ?", step, planId);
    }

    private String planDate(long planId) {
        return jdbc.queryForObject(
                "SELECT DATE_FORMAT(plan_date, '%Y-%m-%d') FROM review_plans WHERE id = ?",
                String.class, planId);
    }

    // ── AC6 목표일 당김 ──

    @Test
    void WP7_AC6_면접일이_있으면_평가와_미리보기의_다음_날짜를_그_전날로_당긴다() throws Exception {
        long me = createUser("wp7b6a");
        long a = insertConcept("f15-test-wp7b-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-20");
        setStep(plan, 2);
        setTargetDate(me, "2026-11-25");

        mockMvc.perform(
                        get("/api/review-plans/{id}/grade-preview", plan)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetDate").value("2026-11-25"))
                .andExpect(jsonPath("$.dates.AGAIN").value("2026-11-21"))
                .andExpect(jsonPath("$.dates.HARD").value("2026-11-24"))
                .andExpect(jsonPath("$.dates.GOOD").value("2026-11-24"))
                .andExpect(jsonPath("$.dates.EASY").value("2026-11-24"));

        grade(me, plan, "GOOD")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextPlan.planDate").value("2026-11-24"))
                .andExpect(jsonPath("$.nextPlan.step").value(3));
    }

    @Test
    void WP7_AC6_면접일이_내일이거나_지났으면_당기지_않는다() throws Exception {
        long me = createUser("wp7b6b");
        long a = insertConcept("f15-test-wp7b-A", "PUBLISHED");
        long b = insertConcept("f15-test-wp7b-B", "PUBLISHED");
        long pa = insertTodo(me, a, "2026-11-20");
        long pb = insertTodo(me, b, "2026-11-20");
        setStep(pa, 2);
        setStep(pb, 2);

        setTargetDate(me, "2026-11-21");
        grade(me, pa, "GOOD")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextPlan.planDate").value("2026-12-04"));

        setTargetDate(me, "2026-11-19");
        grade(me, pb, "GOOD")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextPlan.planDate").value("2026-12-04"));
    }

    // ── AC7 날짜 바꾸기 ──

    @Test
    void WP7_AC7_TODO_계획의_날짜만_바꾼다() throws Exception {
        long me = createUser("wp7b7a");
        long a = insertConcept("f15-test-wp7b-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-22");
        setStep(plan, 3);

        patchPlan(me, plan, "{\"planDate\":\"2026-11-25\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(plan))
                .andExpect(jsonPath("$.planDate").value("2026-11-25"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.step").value(3))
                .andExpect(jsonPath("$.reason").value("WRONG"))
                .andExpect(jsonPath("$.doneAt").value(nullValue()));
        assertThat(planDate(plan)).isEqualTo("2026-11-25");

        // 오늘과 1년 뒤(경계)도 된다
        patchPlan(me, plan, "{\"planDate\":\"2026-11-20\"}").andExpect(status().isOk());
        patchPlan(me, plan, "{\"planDate\":\"2027-11-20\"}").andExpect(status().isOk());
        assertThat(planDate(plan)).isEqualTo("2027-11-20");
    }

    @Test
    void WP7_AC7_오늘_이전이나_1년_뒤를_넘으면_400() throws Exception {
        long me = createUser("wp7b7b");
        long a = insertConcept("f15-test-wp7b-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-22");

        patchPlan(me, plan, "{\"planDate\":\"2026-11-19\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.planDate").exists());
        patchPlan(me, plan, "{\"planDate\":\"2027-11-21\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        assertThat(planDate(plan)).isEqualTo("2026-11-22");
    }

    @Test
    void WP7_AC7_status와_planDate를_함께_보내거나_둘_다_없으면_400() throws Exception {
        long me = createUser("wp7b7c");
        long a = insertConcept("f15-test-wp7b-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-22");

        patchPlan(me, plan, "{\"status\":\"DONE\",\"planDate\":\"2026-11-25\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        patchPlan(me, plan, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        assertThat(planDate(plan)).isEqualTo("2026-11-22");

        // 기존 상태 변경은 그대로 동작한다
        patchPlan(me, plan, "{\"status\":\"DONE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void WP7_AC7_완료한_계획이면_409_REVIEW_PLAN_002() throws Exception {
        long me = createUser("wp7b7d");
        long a = insertConcept("f15-test-wp7b-A", "PUBLISHED");
        long plan = insertPlan(me, a, "2026-11-19", "DONE", "WRONG", "2026-11-19 09:00:00");

        patchPlan(me, plan, "{\"planDate\":\"2026-11-25\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_PLAN_002"));
        assertThat(planDate(plan)).isEqualTo("2026-11-19");
    }

    @Test
    void WP7_AC7_같은_카드의_그날_계획이_있으면_409_REVIEW_PLAN_409() throws Exception {
        long me = createUser("wp7b7e");
        long a = insertConcept("f15-test-wp7b-A", "PUBLISHED");
        insertPlan(me, a, "2026-11-25", "DONE", "WRONG", "2026-11-19 09:00:00");
        long plan = insertTodo(me, a, "2026-11-22");

        patchPlan(me, plan, "{\"planDate\":\"2026-11-25\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_PLAN_409"));
        assertThat(planDate(plan)).isEqualTo("2026-11-22");
    }

    @Test
    void WP7_AC7_남의_계획이면_404() throws Exception {
        long me = createUser("wp7b7f");
        long other = createUser("wp7b7g");
        long a = insertConcept("f15-test-wp7b-A", "PUBLISHED");
        long plan = insertTodo(other, a, "2026-11-22");

        patchPlan(me, plan, "{\"planDate\":\"2026-11-25\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REVIEW_PLAN_404"));
    }

    // ── AC8 복습 목록 항목의 myLearning ──

    @Test
    void WP7_AC8_복습_목록_항목에_학습함_시각과_다음_복습_날짜가_온다() throws Exception {
        long me = createUser("wp7b8a");
        long a = insertConcept("f15-test-wp7b-A", "PUBLISHED");
        long b = insertConcept("f15-test-wp7b-B", "PUBLISHED");
        // A: 퀴즈 필요 아님. 두 번 완료했고 다음 회차 TODO가 있다 → 학습함, 늦은 완료 시각
        insertPlan(me, a, "2026-11-18", "DONE", "WRONG", "2026-11-18 08:00:00");
        insertPlan(me, a, "2026-11-20", "DONE", "WRONG", "2026-11-20 09:30:00");
        insertTodo(me, a, "2026-11-23");
        // B: TODO만 → 학습함 아님
        insertTodo(me, b, "2026-11-21");

        mockMvc.perform(
                        get("/api/review-plans")
                                .param("from", "2026-11-18")
                                .param("to", "2026-11-24")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.items[?(@.planDate == '2026-11-20')].myLearning.learnedAt")
                                .value("2026-11-20T09:30:00+09:00"))
                .andExpect(
                        jsonPath("$.items[?(@.planDate == '2026-11-20')].myLearning.nextPlanDate")
                                .value("2026-11-23"))
                .andExpect(
                        jsonPath("$.items[?(@.planDate == '2026-11-21')].myLearning.learnedAt")
                                .value((Object) null))
                .andExpect(
                        jsonPath("$.items[?(@.planDate == '2026-11-21')].myLearning.nextPlanDate")
                                .value("2026-11-21"));
    }
}
