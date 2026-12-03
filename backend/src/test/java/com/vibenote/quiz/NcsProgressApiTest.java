package com.vibenote.quiz;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** K-2b AC1·AC2: {@code GET /api/users/me/ncs-progress} (docs/specs/K-2b-ncs-learning.md). */
class NcsProgressApiTest extends QuizTestSupport {

    private static final LocalDateTime T = LocalDateTime.of(2026, 11, 18, 9, 0, 0);

    @AfterEach
    void cleanUpNcs() {
        jdbc.update("DELETE FROM concept_ncs_units WHERE ncs_code LIKE 'K2BT%'");
        jdbc.update("DELETE FROM ncs_units WHERE code LIKE 'K2BT%'");
    }

    private void insertNcsUnit(String code, String name, String subClass) {
        jdbc.update(
                "INSERT INTO ncs_units (code, name, level, definition, large_class, middle_class,"
                        + " small_class, sub_class) VALUES (?, ?, 3, '정의', '정보통신', '정보기술',"
                        + " '정보기술개발', ?)",
                code,
                name,
                subClass);
    }

    private void link(String code, long... conceptIds) {
        for (long id : conceptIds) {
            jdbc.update(
                    "INSERT INTO concept_ncs_units (concept_id, ncs_code) VALUES (?, ?)", id, code);
        }
    }

    private void checkDone(long userId, long conceptId) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via) VALUES (?, ?, '2026-11-18', 'DONE', 'MANUAL', ?, 'CHECK')",
                userId,
                conceptId,
                T);
    }

    private ResultActions progress(long userId) throws Exception {
        return mockMvc.perform(
                get("/api/users/me/ncs-progress")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    @Test
    void AC1_만난_능력단위마다_학습함_읽음_오답_노트와_진척을_준다() throws Exception {
        long u = createUser("k2b1u");
        long a = insertConcept("f14-test-k2b1-a", "PUBLISHED");
        long b = insertConcept("f14-test-k2b1-b", "PUBLISHED");
        long c = insertConcept("f14-test-k2b1-c", "PUBLISHED");
        long d = insertConcept("f14-test-k2b1-d", "PUBLISHED");
        long e = insertConcept("f14-test-k2b1-e", "PUBLISHED");
        long f = insertConcept("f14-test-k2b1-f", "PUBLISHED");
        long x = insertConcept("f14-test-k2b1-x", "DRAFT");
        insertNcsUnit("K2BT_N1", "서버프로그램 구현", "응용SW엔지니어링");
        insertNcsUnit("K2BT_N2", "화면 구현", "응용SW엔지니어링");
        insertNcsUnit("K2BT_N3", "SQL활용", "DB엔지니어링");
        link("K2BT_N1", a, b, c, d, x);
        link("K2BT_N2", c, e);
        link("K2BT_N3", f);

        // a 정답 → 학습함, d 두 문항 오답 → 오답 노트 2, c 문항은 안 풀고 체크만 → 읽음
        long analysis = insertAnalysis(u, "분석", "p");
        long quiz = insertQuiz(analysis);
        List<Long> qs = insertQuestions(quiz, new int[] {0, 0, 0, 0}, a, c, d, d);
        insertAttempt(quiz, u, T, List.of(qs.get(0), qs.get(2), qs.get(3)), 0, 1, 1);
        checkDone(u, c);
        // x는 퀴즈 필요가 아니고 체크로 학습함이지만 DRAFT라 세지 않는다
        checkDone(u, x);

        progress(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].code").value(contains("K2BT_N2", "K2BT_N1")))
                .andExpect(jsonPath("$[0].name").value("화면 구현"))
                .andExpect(jsonPath("$[0].level").value(3))
                .andExpect(jsonPath("$[0].subClass").value("응용SW엔지니어링"))
                .andExpect(jsonPath("$[0].conceptCount").value(2))
                .andExpect(jsonPath("$[0].learnedCount").value(0))
                .andExpect(jsonPath("$[0].readCount").value(1))
                .andExpect(jsonPath("$[0].wrongNoteCount").value(0))
                .andExpect(jsonPath("$[0].progress").value(0))
                .andExpect(jsonPath("$[1].conceptCount").value(4))
                .andExpect(jsonPath("$[1].learnedCount").value(1))
                .andExpect(jsonPath("$[1].readCount").value(1))
                .andExpect(jsonPath("$[1].wrongNoteCount").value(2))
                .andExpect(jsonPath("$[1].progress").value(25));
    }

    @Test
    void AC2_진척이_같으면_오답_많은_것_그다음_코드_순이다() throws Exception {
        long u = createUser("k2b2u");
        long a = insertConcept("f14-test-k2b2-a", "PUBLISHED");
        long b = insertConcept("f14-test-k2b2-b", "PUBLISHED");
        long c = insertConcept("f14-test-k2b2-c", "PUBLISHED");
        insertNcsUnit("K2BT_Z", "가", "응용SW엔지니어링");
        insertNcsUnit("K2BT_Y", "나", "응용SW엔지니어링");
        insertNcsUnit("K2BT_X", "다", "응용SW엔지니어링");
        link("K2BT_Z", a);
        link("K2BT_Y", b);
        link("K2BT_X", c);
        long quiz = insertQuiz(insertAnalysis(u, "분석", "p"));
        List<Long> qs = insertQuestions(quiz, new int[] {0, 0, 0}, a, b, c);
        // a 오답(진척 0, 오답 1), b 오답(0, 1), c 안 풀었지만 퀴즈 필요(0, 0)
        insertAttempt(quiz, u, T, List.of(qs.get(0), qs.get(1)), 1, 1);

        progress(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code").value(contains("K2BT_Y", "K2BT_Z", "K2BT_X")));
    }

    @Test
    void AC2_만난_능력단위가_없으면_빈_목록이고_남의_기록은_섞이지_않는다() throws Exception {
        long u = createUser("k2b2e");
        long other = createUser("k2b2o");
        long a = insertConcept("f14-test-k2b2e-a", "PUBLISHED");
        insertNcsUnit("K2BT_N1", "서버프로그램 구현", "응용SW엔지니어링");
        link("K2BT_N1", a);
        long quiz = insertQuiz(insertAnalysis(other, "남의 분석", "p"));
        List<Long> qs = insertQuestions(quiz, new int[] {0}, a);
        insertAttempt(quiz, other, T, qs, 0);

        progress(u).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        progress(other)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].progress").value(100));
    }

    @Test
    void AC2_로그인하지_않으면_401() throws Exception {
        mockMvc.perform(get("/api/users/me/ncs-progress"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }
}
