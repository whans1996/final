package com.vibenote.concept;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * WP-7b 카드 상세의 {@code myLearning} (docs/specs/WP-7-learning-loop.md AC8). 학습함 정의는 L-1c이고, {@code
 * learnedAt}은 퀴즈 필요면 열 수 있는 문항의 마지막 답들 중 가장 늦은 풀이 시각, 아니면 가장 늦은 복습 완료·정답 시각이다.
 */
@Transactional
class ConceptMyLearningTest extends IntegrationTestBase {

    private static final LocalDateTime T1 = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final LocalDateTime T2 = LocalDateTime.of(2026, 12, 3, 21, 15);

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired UserService userService;

    long u;

    @BeforeEach
    void setUp() {
        u = createUser("wp7b8u");
    }

    @Test
    void WP7_AC8_퀴즈_필요_카드를_학습했으면_마지막_답들_중_가장_늦은_풀이_시각을_준다() throws Exception {
        long card = insertConcept("zml8 quiz-learned");
        long quiz = insertQuiz(insertAnalysis(u));
        long q1 = insertQuestion(quiz, card);
        long q2 = insertQuestion(quiz, card);
        insertAttempt(quiz, u, q1, false, T1.minusDays(1));
        insertAttempt(quiz, u, q1, true, T1);
        insertAttempt(quiz, u, q2, true, T2);
        // 퀴즈 필요 카드는 복습 완료 시각을 쓰지 않는다
        insertPlan(u, card, "2026-12-05", "DONE", LocalDateTime.of(2026, 12, 5, 8, 0));
        long todo = insertPlan(u, card, "2026-12-20", "TODO", null);

        detail(u, card)
                .andExpect(jsonPath("$.myLearning.learnedAt").value("2026-12-03T21:15:00+09:00"))
                .andExpect(jsonPath("$.myLearning.nextPlanId").value(todo))
                .andExpect(jsonPath("$.myLearning.nextPlanDate").value("2026-12-20"));
    }

    @Test
    void WP7_AC8_퀴즈_필요_아님이면_가장_늦은_완료나_정답_시각을_준다() throws Exception {
        long card = insertConcept("zml8 checked");
        insertPlan(u, card, "2026-12-01", "DONE", T1);
        insertPlan(u, card, "2026-12-03", "DONE", T2);

        detail(u, card)
                .andExpect(jsonPath("$.myLearning.learnedAt").value("2026-12-03T21:15:00+09:00"))
                .andExpect(jsonPath("$.myLearning.nextPlanId").value((Object) null))
                .andExpect(jsonPath("$.myLearning.nextPlanDate").value((Object) null));

        // 삭제한 분석에서 맞힌 기록이 더 늦으면 그 시각 (퀴즈 필요 아님)
        long deleted = insertAnalysis(u);
        long quiz = insertQuiz(deleted);
        long q = insertQuestion(quiz, card);
        insertAttempt(quiz, u, q, true, T2.plusHours(1));
        jdbc.update("UPDATE analyses SET deleted_at = ? WHERE id = ?", T2.plusHours(2), deleted);

        detail(u, card)
                .andExpect(jsonPath("$.myLearning.learnedAt").value("2026-12-03T22:15:00+09:00"));
    }

    @Test
    void WP7_AC8_학습함이_아니면_learnedAt은_null이고_TODO_날짜는_준다() throws Exception {
        long card = insertConcept("zml8 wrong");
        long quiz = insertQuiz(insertAnalysis(u));
        long q1 = insertQuestion(quiz, card);
        long q2 = insertQuestion(quiz, card);
        insertAttempt(quiz, u, q1, true, T1);
        insertAttempt(quiz, u, q2, false, T2);
        insertPlan(u, card, "2026-12-08", "TODO", null);

        detail(u, card)
                .andExpect(jsonPath("$.myLearning.learnedAt").value((Object) null))
                .andExpect(jsonPath("$.myLearning.nextPlanDate").value("2026-12-08"));

        long untouched = insertConcept("zml8 untouched");
        detail(u, untouched)
                .andExpect(jsonPath("$.myLearning.learnedAt").value((Object) null))
                .andExpect(jsonPath("$.myLearning.nextPlanDate").value((Object) null));
    }

    @Test
    void WP7_AC8_비회원이면_myLearning은_null이다() throws Exception {
        long card = insertConcept("zml8 guest");

        detail(null, card).andExpect(jsonPath("$.myLearning").value((Object) null));
    }

    private ResultActions detail(Long userId, long id) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/concepts/{id}", id);
        if (userId != null) {
            request.header(
                    "Authorization", "Bearer " + tokenProvider.createAccessToken(userId, "USER"));
        }
        return mockMvc.perform(request).andExpect(status().isOk());
    }

    private long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@wp7b.test", "vibe1234", name, "JUNIOR"));
    }

    private long insertConcept(String name) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'cs', 'JUNIOR', '요약', 'PUBLISHED', 'SEED')",
                name);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long insertAnalysis(long userId) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, created_at) VALUES (?, ?, 'ZIP', 'p', 'p',"
                        + " 'JUNIOR', 'DONE', 100, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                T1.minusDays(2));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long insertQuiz(long analysisId) {
        jdbc.update(
                "INSERT INTO quizzes (analysis_id, created_at) VALUES (?, ?)",
                analysisId,
                T1.minusDays(2));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long insertQuestion(long quizId, long conceptId) {
        jdbc.update(
                "INSERT INTO quiz_questions (quiz_id, concept_id, question, choices, answer_index,"
                        + " explanation) VALUES (?, ?, '질문', '[\"a\", \"b\", \"c\", \"d\"]', 0,"
                        + " '해설')",
                quizId,
                conceptId);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void insertAttempt(
            long quizId, long userId, long questionId, boolean correct, LocalDateTime at) {
        jdbc.update(
                "INSERT INTO quiz_attempts (quiz_id, user_id, score, total, created_at) VALUES (?,"
                        + " ?, ?, 1, ?)",
                quizId,
                userId,
                correct ? 1 : 0,
                at);
        long attemptId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO quiz_answers (attempt_id, question_id, selected_index, is_correct)"
                        + " VALUES (?, ?, ?, ?)",
                attemptId,
                questionId,
                correct ? 0 : 1,
                correct);
    }

    private long insertPlan(
            long userId, long conceptId, String planDate, String status, LocalDateTime doneAt) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via) VALUES (?, ?, ?, ?, 'MANUAL', ?, ?)",
                userId,
                conceptId,
                planDate,
                status,
                doneAt,
                doneAt != null ? "CHECK" : null);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }
}
