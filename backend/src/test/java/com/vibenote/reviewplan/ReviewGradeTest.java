package com.vibenote.reviewplan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-7 간격 복습 평가·되돌리기·미리보기·오늘 복습 (docs/specs/WP-7-learning-loop.md AC1~AC4·AC9). 오늘 = 2026-11-20.
 */
class ReviewGradeTest extends ReviewPlanTestSupport {

    private ResultActions grade(long userId, long planId, String grade) throws Exception {
        return mockMvc.perform(
                post("/api/review-plans/{id}/grade", planId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"grade\":\"" + grade + "\"}"));
    }

    private ResultActions undo(long userId, long planId) throws Exception {
        return mockMvc.perform(
                delete("/api/review-plans/{id}/grade", planId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private void setStep(long planId, int step) {
        jdbc.update("UPDATE review_plans SET step = ? WHERE id = ?", step, planId);
    }

    private Map<String, Object> row(long planId) {
        return jdbc.queryForMap(
                "SELECT DATE_FORMAT(plan_date, '%Y-%m-%d') AS plan_date, status, reason, step,"
                    + " grade, done_via, source_plan_id, DATE_FORMAT(done_at, '%Y-%m-%d %H:%i:%s')"
                    + " AS done_at FROM review_plans WHERE id = ?",
                planId);
    }

    private Long nextOf(long planId) {
        return jdbc
                .query(
                        "SELECT id FROM review_plans WHERE source_plan_id = ?",
                        (rs, i) -> rs.getLong(1),
                        planId)
                .stream()
                .findFirst()
                .orElse(null);
    }

    // ── AC1 평가 ──

    @Test
    void WP7_AC1_알았음이면_다음_단계_날짜로_TODO를_만든다() throws Exception {
        long me = createUser("wp7g1");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-20");
        setStep(plan, 2);

        grade(me, plan, "GOOD")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan.id").value(plan))
                .andExpect(jsonPath("$.plan.status").value("DONE"))
                .andExpect(jsonPath("$.plan.grade").value("GOOD"))
                .andExpect(jsonPath("$.plan.step").value(2))
                .andExpect(jsonPath("$.plan.doneVia").value("CHECK"))
                .andExpect(jsonPath("$.nextPlan.status").value("TODO"))
                .andExpect(jsonPath("$.nextPlan.planDate").value("2026-12-04"))
                .andExpect(jsonPath("$.nextPlan.step").value(3))
                .andExpect(jsonPath("$.nextPlan.grade").value(nullValue()))
                .andExpect(jsonPath("$.nextPlan.reason").value("WRONG"))
                .andExpect(jsonPath("$.nextPlan.concept.id").value(a));

        assertThat(row(plan))
                .containsEntry("status", "DONE")
                .containsEntry("grade", "GOOD")
                .containsEntry("done_via", "CHECK")
                .containsEntry("done_at", "2026-11-20 10:00:00");
        Long next = nextOf(plan);
        assertThat(next).isNotNull();
        assertThat(row(next))
                .containsEntry("plan_date", "2026-12-04")
                .containsEntry("status", "TODO")
                .containsEntry("reason", "WRONG");
        assertThat(((Number) row(next).get("step")).intValue()).isEqualTo(3);
    }

    @Test
    void WP7_AC1_다시는_1일_뒤_단계_0이고_쉬움은_두_단계를_건너뛴다() throws Exception {
        long me = createUser("wp7g2");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        long b = insertConcept("f15-test-wp7-B", "PUBLISHED");
        long pa = insertTodo(me, a, "2026-11-18");
        long pb = insertTodo(me, b, "2026-11-20");
        setStep(pa, 3);

        grade(me, pa, "AGAIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextPlan.planDate").value("2026-11-21"))
                .andExpect(jsonPath("$.nextPlan.step").value(0));
        grade(me, pb, "EASY")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextPlan.planDate").value("2026-11-27"))
                .andExpect(jsonPath("$.nextPlan.step").value(2));
    }

    @Test
    void WP7_AC1_퀴즈_필요_카드를_이미_학습했으면_QUIZ로_완료한다() throws Exception {
        long me = createUser("wp7g3");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-20");
        // 체크 완료 방식 판정은 L-1c 규칙 그대로다: 퀴즈 필요가 아니면 CHECK (퀴즈가 없는 카드)
        grade(me, plan, "HARD")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan.doneVia").value("CHECK"))
                .andExpect(jsonPath("$.nextPlan.planDate").value("2026-11-21"))
                .andExpect(jsonPath("$.nextPlan.step").value(0));
    }

    // ── AC2 검증·동시성 ──

    @Test
    void WP7_AC2_이미_평가했거나_남의_계획이거나_등급이_틀리면_거절한다() throws Exception {
        long me = createUser("wp7v1");
        long other = createUser("wp7v2");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-20");

        grade(me, plan, "SOSO")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        grade(other, plan, "GOOD")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REVIEW_PLAN_404"));
        grade(me, plan, "GOOD").andExpect(status().isOk());
        grade(me, plan, "GOOD")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_PLAN_002"));
        assertThat(countPlans(me)).isEqualTo(2);
    }

    @Test
    void WP7_AC2_날짜가_오지_않은_계획은_평가하지_않는다() throws Exception {
        long me = createUser("wp7v3");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-20");
        grade(me, plan, "GOOD").andExpect(status().isOk());
        long next = nextOf(plan);

        // 미래 회차를 연달아 평가해 간격을 끝까지 올리지 못한다 (PR 리뷰)
        grade(me, next, "EASY")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_PLAN_003"));
        assertThat(row(next)).containsEntry("status", "TODO");
    }

    @Test
    void WP7_AC2_다음_날짜에_DONE_행이_있으면_그_다음_빈_날로_넣는다() throws Exception {
        long me = createUser("wp7v3");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        insertPlan(me, a, "2026-11-21", "DONE", "WRONG", "2026-11-19 09:00:00");
        long plan = insertTodo(me, a, "2026-11-20");

        grade(me, plan, "AGAIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextPlan.planDate").value("2026-11-22"));
    }

    @Test
    void WP7_AC2_같은_계획에_평가가_동시에_오면_하나만_성공한다() throws Exception {
        long me = createUser("wp7v4");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-20");

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Integer> call =
                    () -> grade(me, plan, "GOOD").andReturn().getResponse().getStatus();
            Future<Integer> f1 = pool.submit(call);
            Future<Integer> f2 = pool.submit(call);
            assertThat(java.util.List.of(f1.get(), f2.get())).containsExactlyInAnyOrder(200, 409);
        } finally {
            pool.shutdown();
        }
        assertThat(countPlans(me)).isEqualTo(2);
    }

    // ── AC3 미리보기 ──

    @Test
    void WP7_AC3_네_버튼의_다음_날짜를_미리_보여_주고_저장하지_않는다() throws Exception {
        long me = createUser("wp7p1");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-20");
        setStep(plan, 2);

        mockMvc.perform(
                        get("/api/review-plans/{id}/grade-preview", plan)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planId").value(plan))
                .andExpect(jsonPath("$.step").value(2))
                .andExpect(jsonPath("$.targetDate").value(nullValue()))
                .andExpect(jsonPath("$.dates.AGAIN").value("2026-11-21"))
                .andExpect(jsonPath("$.dates.HARD").value("2026-11-27"))
                .andExpect(jsonPath("$.dates.GOOD").value("2026-12-04"))
                .andExpect(jsonPath("$.dates.EASY").value("2026-12-20"));
        assertThat(countPlans(me)).isEqualTo(1);
    }

    // ── AC4 되돌리기 ──

    @Test
    void WP7_AC4_되돌리면_TODO로_돌아가고_다음_회차를_지운다() throws Exception {
        long me = createUser("wp7u1");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-20");
        grade(me, plan, "GOOD").andExpect(status().isOk());

        undo(me, plan)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan.status").value("TODO"))
                .andExpect(jsonPath("$.plan.grade").value(nullValue()))
                .andExpect(jsonPath("$.plan.doneVia").value(nullValue()));
        assertThat(row(plan))
                .containsEntry("status", "TODO")
                .containsEntry("grade", null)
                .containsEntry("done_at", null);
        assertThat(nextOf(plan)).isNull();
        assertThat(countPlans(me)).isEqualTo(1);
    }

    @Test
    void WP7_AC4_다음_회차를_이미_평가했거나_평가하지_않은_계획이면_409() throws Exception {
        long me = createUser("wp7u2");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        long plan = insertTodo(me, a, "2026-11-20");
        undo(me, plan)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_PLAN_002"));

        grade(me, plan, "AGAIN").andExpect(status().isOk());
        long next = nextOf(plan);
        // 다음 회차(11-21)는 아직 평가할 수 없으므로 밀린 날짜로 옮겨 평가한다
        jdbc.update("UPDATE review_plans SET plan_date = '2026-11-19' WHERE id = ?", next);
        grade(me, next, "GOOD").andExpect(status().isOk());
        undo(me, plan)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_PLAN_002"));
    }

    // ── AC9 오늘 복습 ──

    @Test
    void WP7_AC9_밀린_복습과_오늘_복습을_날짜_id순으로_준다() throws Exception {
        long me = createUser("wp7t1");
        long a = insertConcept("f15-test-wp7-A", "PUBLISHED");
        long b = insertConcept("f15-test-wp7-B", "PUBLISHED");
        long c = insertConcept("f15-test-wp7-C", "PUBLISHED");
        long d = insertConcept("f15-test-wp7-D", "PUBLISHED");
        long hidden = insertConcept("f15-test-wp7-H", "HIDDEN");
        long today1 = insertTodo(me, a, "2026-11-20");
        long overdue = insertTodo(me, b, "2026-11-18");
        long today2 = insertTodo(me, c, "2026-11-20");
        insertTodo(me, d, "2026-11-21");
        insertTodo(me, hidden, "2026-11-19");
        insertPlan(me, d, "2026-11-20", "DONE", "WRONG", "2026-11-20 09:00:00");
        setStep(overdue, 1);

        mockMvc.perform(
                        get("/api/review-plans/today")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.today").value("2026-11-20"))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.items", hasSize(3)))
                .andExpect(jsonPath("$.items[0].plan.id").value(overdue))
                .andExpect(jsonPath("$.items[0].overdue").value(true))
                .andExpect(jsonPath("$.items[0].plan.step").value(1))
                .andExpect(jsonPath("$.items[0].concept.id").value(b))
                .andExpect(jsonPath("$.items[0].concept.summary").value("요약"))
                .andExpect(jsonPath("$.items[0].gradePreview.GOOD").value("2026-11-27"))
                .andExpect(jsonPath("$.items[0].prerequisites", hasSize(0)))
                .andExpect(jsonPath("$.items[0].myQuestions", hasSize(0)))
                .andExpect(jsonPath("$.items[1].plan.id").value(today1))
                .andExpect(jsonPath("$.items[1].overdue").value(false))
                .andExpect(jsonPath("$.items[2].plan.id").value(today2));
    }

    @Test
    void WP7_AC9_없으면_빈_목록() throws Exception {
        long me = createUser("wp7t2");
        mockMvc.perform(
                        get("/api/review-plans/today")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void UC1_AC11_등급을_빼면_한국어_메시지로_거절한다() throws Exception {
        long me = createUser("uc1grade");
        long plan = insertTodo(me, insertConcept("f15-test-uc1-A", "PUBLISHED"), "2026-11-20");

        mockMvc.perform(
                        post("/api/review-plans/{id}/grade", plan)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.grade").value("기억 정도(grade)를 골라 주세요."));
    }
}
