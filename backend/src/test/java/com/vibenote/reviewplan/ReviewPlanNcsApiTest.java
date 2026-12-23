package com.vibenote.reviewplan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestProjects;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * K-2b AC5~AC7·AC9: {@code POST /api/review-plans/ncs-units/{code}}
 * (docs/specs/K-2b-ncs-learning.md). 오늘은 2026-11-20, 내일은 11-21이다.
 */
class ReviewPlanNcsApiTest extends ReviewPlanTestSupport {

    private static final String UNIT = "K2BT_RP";

    @AfterEach
    void cleanUpNcs() {
        jdbc.update("DELETE FROM concept_ncs_units WHERE ncs_code LIKE 'K2BT%'");
        jdbc.update("DELETE FROM ncs_units WHERE code LIKE 'K2BT%'");
    }

    private void insertUnit(String code) {
        jdbc.update(
                "INSERT INTO ncs_units (code, name, level, definition, large_class, middle_class,"
                        + " small_class, sub_class) VALUES (?, '화면 구현', 3, '정의', '정보통신',"
                        + " '정보기술', '정보기술개발', '응용SW엔지니어링')",
                code);
    }

    /** 능력단위에 연결된 카드. 순서는 wish_count로 정한다 (이름은 {@code f15-test-}로 시작해야 정리된다). */
    private long card(String name, String difficulty, int wishCount, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source,"
                        + " wish_count, avg_rating) VALUES (?, 'vue', ?, '요약', ?, 'SEED', ?, 4.0)",
                "f15-test-k2b-" + name,
                difficulty,
                status,
                wishCount);
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO concept_ncs_units (concept_id, ncs_code) VALUES (?, ?)", id, UNIT);
        return id;
    }

    private ResultActions add(long userId, String code, String body) throws Exception {
        MockHttpServletRequestBuilder request =
                post("/api/review-plans/ncs-units/{code}", code)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    @Test
    void AC5_학습함과_계획_있는_카드를_건너뛰고_내_수준_먼저_최대_5장을_NCS_TODO로_넣는다() throws Exception {
        long u = createUser("k2b5"); // JUNIOR
        insertUnit(UNIT);
        long j1 = card("j1", "JUNIOR", 90, "PUBLISHED");
        long j2 = card("j2", "JUNIOR", 80, "PUBLISHED");
        long j3 = card("j3", "JUNIOR", 70, "PUBLISHED");
        long j4 = card("j4", "JUNIOR", 60, "PUBLISHED");
        long b1 = card("b1", "BEGINNER", 50, "PUBLISHED");
        long s1 = card("s1", "SENIOR", 40, "PUBLISHED");
        long b2 = card("b2", "BEGINNER", 30, "PUBLISHED");
        long s2 = card("s2", "SENIOR", 20, "PUBLISHED");
        long b3 = card("b3", "BEGINNER", 10, "PUBLISHED");
        // j1: 퀴즈 필요가 아닌 카드를 복습 완료 → 학습함. b1: 다른 날짜에 TODO
        insertPlan(u, j1, "2026-11-19", "DONE", "MANUAL", "2026-11-19 09:00:00");
        insertTodo(u, b1, "2026-11-25");

        add(u, UNIT, "{\"planDate\":\"2026-11-22\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.added", hasSize(5)))
                .andExpect(
                        jsonPath("$.added[*].concept.id")
                                .value(contains((int) j2, (int) j3, (int) j4, (int) s1, (int) b2)))
                .andExpect(jsonPath("$.added[0].planDate").value("2026-11-22"))
                .andExpect(jsonPath("$.added[0].status").value("TODO"))
                .andExpect(jsonPath("$.added[0].reason").value("NCS"))
                .andExpect(jsonPath("$.skippedLearned").value(1))
                .andExpect(jsonPath("$.skippedPlanned").value(1))
                .andExpect(jsonPath("$.remaining").value(2));

        // AC9: 목록에 사유 NCS로 보인다
        mockMvc.perform(
                        get("/api/review-plans?from=2026-11-22&to=2026-11-22")
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(5)))
                .andExpect(jsonPath("$.items[0].reason").value("NCS"));

        // 다시 보내면 남은 2장, 본문을 생략하면 내일
        add(u, UNIT, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.added[*].concept.id").value(contains((int) s2, (int) b3)))
                .andExpect(jsonPath("$.added[0].planDate").value("2026-11-21"))
                .andExpect(jsonPath("$.skippedLearned").value(1))
                .andExpect(jsonPath("$.skippedPlanned").value(6))
                .andExpect(jsonPath("$.remaining").value(0));
        assertThat(countPlans(u)).isEqualTo(9);
    }

    @Test
    void AC6_담을_카드가_없으면_빈_목록이고_같은_날_완료_계획은_계획_있음으로_센다() throws Exception {
        long u = createUser("k2b6");
        insertUnit(UNIT);
        long learned = card("learned", "JUNIOR", 9, "PUBLISHED");
        long planned = card("planned", "JUNIOR", 8, "PUBLISHED");
        long readSameDay = card("read", "JUNIOR", 7, "PUBLISHED");
        card("draft", "JUNIOR", 6, "DRAFT");
        card("hidden", "JUNIOR", 5, "HIDDEN");
        insertPlan(u, learned, "2026-11-19", "DONE", "MANUAL", "2026-11-19 09:00:00");
        insertTodo(u, planned, "2026-11-30");
        // readSameDay: 내 분석에 문항이 있어 퀴즈 필요인데 11-22 계획을 미리 체크 → 읽음(학습함 아님)
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, created_at) VALUES (?, ?, 'ZIP', 'p', 'p',"
                        + " 'JUNIOR', 'DONE', 100, '2026-11-19 09:00:00')",
                u,
                TestProjects.zip(jdbc, u));
        long analysis = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO quizzes (analysis_id, created_at) VALUES (?, '2026-11-19 09:00:00')",
                analysis);
        long quiz = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices, answer_index,"
                        + " explanation) VALUES (?, ?, '질문', '[\"a\",\"b\",\"c\",\"d\"]', 0, '해설')",
                quiz,
                readSameDay);
        long done =
                insertPlan(u, readSameDay, "2026-11-22", "DONE", "MANUAL", "2026-11-20 09:00:00");
        jdbc.update("UPDATE review_plans SET done_via = 'CHECK' WHERE id = ?", done);
        int before = countPlans(u);

        add(u, UNIT, "{\"planDate\":\"2026-11-22\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.added", hasSize(0)))
                .andExpect(jsonPath("$.skippedLearned").value(1))
                .andExpect(jsonPath("$.skippedPlanned").value(2))
                .andExpect(jsonPath("$.remaining").value(0));
        assertThat(countPlans(u)).isEqualTo(before);
    }

    @Test
    void AC7_없는_능력단위는_404_날짜가_범위_밖이면_400_비로그인은_401() throws Exception {
        long u = createUser("k2b7");
        insertUnit(UNIT);
        card("a", "JUNIOR", 1, "PUBLISHED");

        add(u, "K2BT_NONE", null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NCS_404"));
        add(u, UNIT, "{\"planDate\":\"2026-11-19\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.planDate").exists());
        add(u, UNIT, "{\"planDate\":\"2027-11-21\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        mockMvc.perform(post("/api/review-plans/ncs-units/{code}", UNIT))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
        assertThat(countPlans(u)).isZero();
    }

    @Test
    void AC7_탈퇴한_회원의_남은_토큰이면_401이고_저장하지_않는다() throws Exception {
        long u = createUser("k2b7w");
        insertUnit(UNIT);
        card("a", "JUNIOR", 1, "PUBLISHED");
        jdbc.update("UPDATE users SET status = 'WITHDRAWN', withdrawn_at = NOW() WHERE id = ?", u);

        add(u, UNIT, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
        assertThat(countPlans(u)).isZero();
    }

    @Test
    void AC9_NCS_계획도_체크_되돌림_삭제가_된다() throws Exception {
        long u = createUser("k2b9");
        insertUnit(UNIT);
        card("a", "JUNIOR", 1, "PUBLISHED");
        add(u, UNIT, null).andExpect(status().isOk());
        long planId =
                jdbc.queryForObject(
                        "SELECT id FROM review_plans WHERE user_id = ? AND reason = 'NCS'",
                        Long.class,
                        u);

        mockMvc.perform(
                        patch("/api/review-plans/{id}", planId)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.reason").value("NCS"));
        mockMvc.perform(
                        patch("/api/review-plans/{id}", planId)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"status\":\"TODO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TODO"));
        mockMvc.perform(
                        delete("/api/review-plans/{id}", planId)
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isNoContent());
        assertThat(countPlans(u)).isZero();
    }
}
