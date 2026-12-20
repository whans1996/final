package com.vibenote.quiz;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** L-1c AC11: {@code GET /api/users/me/learning-summary} (docs/specs/L-1c-loop-close.md). */
class LearningSummaryApiTest extends QuizTestSupport {

    private static final LocalDateTime T = LocalDateTime.of(2026, 11, 18, 9, 0, 0);

    private ResultActions summary(long userId) throws Exception {
        return mockMvc.perform(
                get("/api/users/me/learning-summary")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    @Test
    void AC11_학습함_읽음_오답_노트_정답률과_안_푼_내_퀴즈_최신순_3개를_준다() throws Exception {
        long u = createUser("l1c11u");
        long other = createUser("l1c11o");
        long learned = insertConcept("f14-test-l1c11-learned", "PUBLISHED");
        long read = insertConcept("f14-test-l1c11-read", "PUBLISHED");
        long weak = insertConcept("f14-test-l1c11-weak", "PUBLISHED");

        // 푼 퀴즈: learned 정답, weak 오답 → 정답률 50%, 오답 노트 1
        long solved = insertAnalysis(u, "푼 분석", "p");
        long solvedQuiz = insertQuiz(solved);
        List<Long> sq = insertQuestions(solvedQuiz, new int[] {0, 0}, learned, weak);
        insertAttempt(solvedQuiz, u, T, sq, 0, 1);

        // 안 푼 퀴즈 4개 (read 문항 + 체크 → 읽음). 분석 id가 클수록 최근으로 본다 (같은 생성 시각)
        long first = insertAnalysis(u, "첫째", "p");
        insertQuestions(insertQuiz(first), new int[] {0, 0}, read, null);
        long second = insertAnalysis(u, null, "프로젝트 이름");
        insertQuestions(insertQuiz(second), new int[] {0});
        long third = insertAnalysis(u, " ", " ");
        insertQuestions(insertQuiz(third), new int[] {0});
        long fourth = insertAnalysis(u, "넷째", "p");
        long fourthQuiz = insertQuiz(fourth);
        insertQuestions(fourthQuiz, new int[] {0, 0, 0});
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via) VALUES (?, ?, '2026-11-18', 'DONE', 'WRONG', ?, 'CHECK')",
                u,
                read,
                T);

        // 세지 않는 것: 삭제한 분석, 문항 없는 퀴즈, 다른 회원의 분석, 다른 회원만 푼 내 퀴즈는 센다
        insertQuestions(insertQuiz(insertAnalysis(u, true)), new int[] {0});
        insertQuiz(insertAnalysis(u, "문항 없음", "p"));
        insertQuestions(insertQuiz(insertAnalysis(other, false)), new int[] {0});
        List<Long> fq =
                jdbc.queryForList(
                        "SELECT id FROM quiz_questions WHERE quiz_id = ?", Long.class, fourthQuiz);
        insertAttempt(fourthQuiz, other, T, fq, 0, 0, 0);

        summary(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learnedCount").value(1))
                .andExpect(jsonPath("$.readCount").value(1))
                .andExpect(jsonPath("$.wrongNoteCount").value(1))
                .andExpect(jsonPath("$.quizAccuracy").value(50))
                .andExpect(jsonPath("$.continueTotal").value(4))
                .andExpect(jsonPath("$.continueQuizzes", hasSize(3)))
                .andExpect(
                        jsonPath("$.continueQuizzes[*].analysisId")
                                .value(contains((int) fourth, (int) third, (int) second)))
                .andExpect(jsonPath("$.continueQuizzes[0].analysisTitle").value("넷째"))
                .andExpect(jsonPath("$.continueQuizzes[0].quizId").value(fourthQuiz))
                .andExpect(jsonPath("$.continueQuizzes[0].questionCount").value(3))
                .andExpect(
                        jsonPath("$.continueQuizzes[0].analysisCreatedAt")
                                .value("2026-11-19T16:30:00+09:00"))
                .andExpect(jsonPath("$.continueQuizzes[1].analysisTitle").value("제목 없는 분석"))
                .andExpect(jsonPath("$.continueQuizzes[2].analysisTitle").value("프로젝트 이름"));
    }

    @Test
    void AC11_기록이_없으면_0과_null과_빈_목록이다() throws Exception {
        long u = createUser("l1c11e");

        summary(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learnedCount").value(0))
                .andExpect(jsonPath("$.readCount").value(0))
                .andExpect(jsonPath("$.wrongNoteCount").value(0))
                .andExpect(jsonPath("$.quizAccuracy").value(nullValue()))
                .andExpect(jsonPath("$.continueQuizzes", hasSize(0)))
                .andExpect(jsonPath("$.continueTotal").value(0));
    }

    @Test
    void UX7_AC19_AC20_오늘_다음으로_잡힌_복습_날짜와_그날_장_수를_주고_없으면_null이다() throws Exception {
        long u = createUser("ux7nr");
        summary(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextReview").value(nullValue()));

        long a = insertConcept("ux7nr-a", "PUBLISHED");
        long b = insertConcept("ux7nr-b", "PUBLISHED");
        long c = insertConcept("ux7nr-c", "PUBLISHED");
        long hidden = insertConcept("ux7nr-h", "HIDDEN");
        // 이 테스트의 오늘은 고정 시계(QuizTestSupport)다
        java.time.LocalDate today = java.time.LocalDate.now(clock);
        String plan =
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason) VALUES"
                        + " (?, ?, ?, 'TODO', 'MANUAL')";
        jdbc.update(plan, u, a, today); // 오늘 것은 "다음"이 아니다
        jdbc.update(plan, u, b, today.plusDays(2));
        jdbc.update(plan, u, c, today.plusDays(2));
        jdbc.update(plan, u, hidden, today.plusDays(2)); // 숨긴 카드는 세지 않는다
        long d = insertConcept("ux7nr-d", "PUBLISHED");
        jdbc.update(plan, u, d, today.plusDays(5));
        String expected = today.plusDays(2).toString();

        summary(u)
                .andExpect(jsonPath("$.nextReview.date").value(expected))
                .andExpect(jsonPath("$.nextReview.count").value(2));
    }

    @Test
    void AC11_로그인하지_않으면_401() throws Exception {
        mockMvc.perform(get("/api/users/me/learning-summary"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    @Test
    void WP7_AC26_기록이_없는_회원은_처음_시작_세_단계가_모두_거짓이다() throws Exception {
        long u = createUser("wp7on0");

        summary(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onboarding.analyzed").value(false))
                .andExpect(jsonPath("$.onboarding.quizzed").value(false))
                .andExpect(jsonPath("$.onboarding.reviewed").value(false));
    }

    @Test
    void WP7_AC26_분석_1개_퀴즈_풀이_1개_복습_계획_1개로_단계를_판정하고_지운_분석도_센다() throws Exception {
        long u = createUser("wp7on1");
        long c = insertConcept("f14-test-wp7on1", "PUBLISHED");
        long analysis = insertAnalysis(u, true);
        long quiz = insertQuiz(analysis);
        List<Long> q = insertQuestions(quiz, new int[] {0}, c);
        insertAttempt(quiz, u, T, q, 0);
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason) VALUES"
                        + " (?, ?, '2026-11-20', 'TODO', 'MANUAL')",
                u,
                c);

        summary(u)
                .andExpect(jsonPath("$.onboarding.analyzed").value(true))
                .andExpect(jsonPath("$.onboarding.quizzed").value(true))
                .andExpect(jsonPath("$.onboarding.reviewed").value(true));
    }

    @Test
    void 이슈466_AC4_첫_분석이_FAILED이거나_진행_중이면_분석_요청_단계는_미완료다() throws Exception {
        long u = createUser("i466on");
        long failed = insertAnalysis(u, false);
        jdbc.update("UPDATE analyses SET status = 'FAILED', progress = 0 WHERE id = ?", failed);
        long running = insertAnalysis(u, false);
        jdbc.update(
                "UPDATE analyses SET status = 'EXPLAINING', progress = 40 WHERE id = ?", running);

        summary(u).andExpect(jsonPath("$.onboarding.analyzed").value(false));

        insertAnalysis(u, false);
        summary(u).andExpect(jsonPath("$.onboarding.analyzed").value(true));
    }
}
