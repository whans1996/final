package com.vibenote.reviewplan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** WP-7b 복습 여러 장 담기 (docs/specs/WP-7-learning-loop.md AC29, U11). 오늘 = 2026-11-20. */
class ReviewPlanBulkApiTest extends ReviewPlanTestSupport {

    private ResultActions bulk(long userId, String json) throws Exception {
        return mockMvc.perform(
                post("/api/review-plans/bulk")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json));
    }

    private Map<String, Object> todoOf(long userId, long conceptId) {
        return jdbc.queryForMap(
                "SELECT DATE_FORMAT(plan_date, '%Y-%m-%d') AS plan_date, reason, step FROM"
                        + " review_plans WHERE user_id = ? AND concept_id = ? AND status = 'TODO'",
                userId, conceptId);
    }

    @Test
    void WP7_AC29_고른_카드마다_담고_이미_있거나_비공개면_결과로_알린다() throws Exception {
        long me = createUser("wp7b29a");
        long a = insertConcept("f15-test-wp7b29-A", "PUBLISHED");
        long b = insertConcept("f15-test-wp7b29-B", "PUBLISHED");
        long c = insertConcept("f15-test-wp7b29-C", "PUBLISHED");
        long draft = insertConcept("f15-test-wp7b29-D", "DRAFT");
        insertTodo(me, b, "2026-11-25");
        // C는 내일 완료한 행이 있어 그다음 빈 날(11-22)에 들어간다
        insertPlan(me, c, "2026-11-21", "DONE", "WRONG", "2026-11-19 09:00:00");

        bulk(me, "{\"conceptIds\":[" + a + "," + b + "," + c + "," + draft + "," + a + "]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results", hasSize(4)))
                .andExpect(jsonPath("$.results[0].conceptId").value(a))
                .andExpect(jsonPath("$.results[0].action").value("ADDED"))
                .andExpect(jsonPath("$.results[0].planDate").value("2026-11-21"))
                .andExpect(jsonPath("$.results[1].conceptId").value(b))
                .andExpect(jsonPath("$.results[1].action").value("ALREADY_PLANNED"))
                .andExpect(jsonPath("$.results[1].planDate").value("2026-11-25"))
                .andExpect(jsonPath("$.results[2].conceptId").value(c))
                .andExpect(jsonPath("$.results[2].action").value("ADDED"))
                .andExpect(jsonPath("$.results[2].planDate").value("2026-11-22"))
                .andExpect(jsonPath("$.results[3].conceptId").value(draft))
                .andExpect(jsonPath("$.results[3].action").value("NOT_PUBLISHED"))
                .andExpect(jsonPath("$.results[3].planDate").value((Object) null));

        assertThat(todoOf(me, a))
                .containsEntry("plan_date", "2026-11-21")
                .containsEntry("reason", "MANUAL");
        assertThat(((Number) todoOf(me, a).get("step")).intValue()).isZero();
        assertThat(todoOf(me, b)).containsEntry("plan_date", "2026-11-25");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id = ? AND"
                                        + " concept_id = ?",
                                Integer.class,
                                me,
                                draft))
                .isZero();
    }

    @Test
    void WP7_AC29_비었거나_50개를_넘으면_400() throws Exception {
        long me = createUser("wp7b29b");
        String fiftyOne =
                LongStream.rangeClosed(1, 51)
                        .mapToObj(Long::toString)
                        .collect(Collectors.joining(","));

        bulk(me, "{\"conceptIds\":[]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        bulk(me, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        bulk(me, "{\"conceptIds\":[" + fiftyOne + "]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.conceptIds").exists());
        assertThat(countPlans(me)).isZero();
    }

    @Test
    void WP7_AC29_토큰이_없으면_401() throws Exception {
        mockMvc.perform(
                        post("/api/review-plans/bulk")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"conceptIds\":[1]}"))
                .andExpect(status().isUnauthorized());
    }
}
