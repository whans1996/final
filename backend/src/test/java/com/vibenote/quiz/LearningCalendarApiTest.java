package com.vibenote.quiz;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-7 AC23~AC25: {@code GET /api/users/me/learning-calendar}와 learning-summary의 목표량·연속·면접일 필드. 고정
 * 시각 2026-11-19 17:30 KST. 계산 규칙 자체는 {@code learning.calendar.LearningCalendarTest}가 본다.
 */
class LearningCalendarApiTest extends QuizTestSupport {

    private ResultActions calendar(long userId, String month) throws Exception {
        var req =
                get("/api/users/me/learning-calendar")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId));
        return mockMvc.perform(month == null ? req : req.param("month", month));
    }

    private ResultActions summary(long userId) throws Exception {
        return mockMvc.perform(
                get("/api/users/me/learning-summary")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    /** 11/15 가입, 목표량 2. 11/15 MET, 11/16 0(쉼), 11/17 읽기만(쉼), 11/18 MET, 오늘 11/19 퀴즈 2 + 복습 1. */
    private long learner(String name) {
        long u = createUser(name);
        jdbc.update(
                "UPDATE users SET created_at = '2026-11-15 08:00:00', daily_goal = 2 WHERE id = ?",
                u);
        jdbc.update(
                "INSERT INTO learning_days (user_id, day, quiz_count, review_count, read_count)"
                        + " VALUES (?, '2026-11-15', 2, 0, 0), (?, '2026-11-17', 0, 0, 3),"
                        + " (?, '2026-11-18', 1, 1, 0), (?, '2026-11-19', 2, 1, 1)",
                u,
                u,
                u,
                u);
        return u;
    }

    @Test
    void WP7_AC23_가입일부터_오늘까지_하루_상태와_연속_학습을_준다() throws Exception {
        long u = learner("wp7cal");

        calendar(u, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-11"))
                .andExpect(jsonPath("$.dailyGoal").value(2))
                .andExpect(jsonPath("$.todayCount").value(3))
                .andExpect(jsonPath("$.streak").value(3))
                .andExpect(jsonPath("$.freezesLeft").value(0))
                .andExpect(jsonPath("$.milestone").value(nullValue())) // FR-1g AC83: 3일은 축하하지 않는다
                .andExpect(jsonPath("$.hasPrevious").value(false))
                .andExpect(jsonPath("$.days", hasSize(5)))
                .andExpect(
                        jsonPath("$.days[*].date")
                                .value(
                                        contains(
                                                "2026-11-15",
                                                "2026-11-16",
                                                "2026-11-17",
                                                "2026-11-18",
                                                "2026-11-19")))
                .andExpect(
                        jsonPath("$.days[*].status")
                                .value(contains("MET", "FREEZE", "FREEZE", "MET", "MET")))
                .andExpect(jsonPath("$.days[*].count").value(contains(2, 0, 0, 2, 3)));
    }

    @Test
    void WP7_AC23_가입한_달_전_다음_달_형식이_틀린_달은_400() throws Exception {
        long u = learner("wp7cal400");

        for (String month : new String[] {"2026-10", "2026-12", "2026/11", "11"}) {
            calendar(u, month)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"))
                    .andExpect(jsonPath("$.details.month").isString());
        }
        calendar(u, "2026-11").andExpect(status().isOk());
    }

    private ResultActions heatmap(long userId, String weeks) throws Exception {
        var req =
                get("/api/users/me/learning-heatmap")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId));
        return mockMvc.perform(weeks == null ? req : req.param("weeks", weeks));
    }

    @Test
    void AU1_AC50_히트맵은_12주_전_월요일부터_오늘까지_퀴즈_복습이_있는_날만_준다() throws Exception {
        long u = learner("au1heat");
        // 12주 범위 밖(첫 월요일 2026-08-31 전날)은 빠진다
        jdbc.update(
                "INSERT INTO learning_days (user_id, day, quiz_count, review_count, read_count)"
                        + " VALUES (?, '2026-08-30', 5, 0, 0), (?, '2026-08-31', 1, 0, 0)",
                u,
                u);

        heatmap(u, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-08-31"))
                .andExpect(jsonPath("$.to").value("2026-11-19"))
                .andExpect(
                        jsonPath("$.days[*].date")
                                .value(
                                        contains(
                                                "2026-08-31",
                                                "2026-11-15",
                                                "2026-11-18",
                                                "2026-11-19")))
                .andExpect(jsonPath("$.days[*].quiz").value(contains(1, 2, 1, 2)))
                .andExpect(jsonPath("$.days[*].review").value(contains(0, 0, 1, 1)));

        heatmap(u, "1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-11-16"))
                .andExpect(jsonPath("$.days", hasSize(2)));
    }

    @Test
    void AU1_AC50_히트맵_주_수가_1_26_밖이거나_정수가_아니면_400_로그인_안_했으면_401() throws Exception {
        long u = learner("au1heat400");
        for (String weeks : new String[] {"0", "27", "abc"}) {
            heatmap(u, weeks)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"))
                    .andExpect(jsonPath("$.details.weeks").isString());
        }
        mockMvc.perform(get("/api/users/me/learning-heatmap"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    @Test
    void WP7_AC23_로그인하지_않으면_401() throws Exception {
        mockMvc.perform(get("/api/users/me/learning-calendar"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    @Test
    void WP7_AC27_요약에_오늘_복습_수_목표량_오늘_확인_수_연속이_온다() throws Exception {
        long u = learner("wp7sum");
        long pub = insertConcept("f14-test-wp7sum-pub", "PUBLISHED");
        long hidden = insertConcept("f14-test-wp7sum-hid", "HIDDEN");
        long later = insertConcept("f14-test-wp7sum-later", "PUBLISHED");
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason) VALUES"
                        + " (?, ?, '2026-11-18', 'TODO', 'MANUAL'), (?, ?, '2026-11-19', 'TODO',"
                        + " 'MANUAL'), (?, ?, '2026-11-25', 'TODO', 'MANUAL')",
                u,
                pub,
                u,
                hidden,
                u,
                later);

        summary(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.todayReviewCount").value(1))
                .andExpect(jsonPath("$.dailyGoal").value(2))
                .andExpect(jsonPath("$.todayCount").value(3))
                .andExpect(jsonPath("$.streak").value(3))
                .andExpect(jsonPath("$.milestone").value(nullValue())) // FR-1g AC83: 3일은 축하하지 않는다
                .andExpect(jsonPath("$.targetDate").value(nullValue()))
                .andExpect(jsonPath("$.plansBeforeTarget").value(nullValue()));
    }

    @Test
    void WP7_AC25_면접일이_있으면_그_전날까지_잡힌_복습_수를_주고_지나면_숨긴다() throws Exception {
        long u = learner("wp7target");
        long a = insertConcept("f14-test-wp7t-a", "PUBLISHED");
        long b = insertConcept("f14-test-wp7t-b", "PUBLISHED");
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason) VALUES"
                        + " (?, ?, '2026-11-20', 'TODO', 'MANUAL'), (?, ?, '2026-11-27', 'TODO',"
                        + " 'MANUAL')",
                u,
                a,
                u,
                b);

        mockMvc.perform(
                        patch("/api/users/me")
                                .header(HttpHeaders.AUTHORIZATION, bearer(u))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"targetDate\":\"2026-11-27\"}"))
                .andExpect(status().isOk());
        summary(u)
                .andExpect(jsonPath("$.targetDate").value("2026-11-27"))
                .andExpect(jsonPath("$.plansBeforeTarget").value(1));

        jdbc.update("UPDATE users SET target_date = '2026-11-18' WHERE id = ?", u);
        summary(u)
                .andExpect(jsonPath("$.targetDate").value(nullValue()))
                .andExpect(jsonPath("$.plansBeforeTarget").value(nullValue()));
    }
}
