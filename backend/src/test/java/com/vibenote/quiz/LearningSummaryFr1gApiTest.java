package com.vibenote.quiz;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/**
 * FR-1g 대시보드: {@code GET /api/users/me/learning-summary}에 더한 필드 (docs/specs/FR-1-flow-redesign.md
 * 2.7절 AC78~AC84). 오늘은 고정 시계 2026-11-19 17:30(KST)이고 "최근 14일"은 11-06 00:00부터다.
 */
class LearningSummaryFr1gApiTest extends QuizTestSupport {

    private ResultActions summary(long userId) throws Exception {
        return mockMvc.perform(
                get("/api/users/me/learning-summary")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private long insertFlowUnit(long analysisId, int no) {
        jdbc.update(
                "INSERT INTO analysis_flow_units (analysis_id, no, method, path, title, steps,"
                        + " grounded, created_at) VALUES (?, ?, 'GET', ?, ?, '[]', 1, ?)",
                analysisId,
                no,
                "/api/flow/" + no,
                "흐름 " + no,
                FIXED_NOW.minusHours(1));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** 흐름 대상 내 말로 설명 (DONE). {@code passed}가 null이면 아직 판정 전이다. */
    private void explainFlow(
            long userId, long analysisId, long unitId, Boolean passed, boolean deleted) {
        jdbc.update(
                "INSERT INTO self_explanations (user_id, concept_id, analysis_id, flow_unit_id,"
                    + " level, text, status, passed, requested_at, completed_at, deleted_at) VALUES"
                    + " (?, NULL, ?, ?, 'JUNIOR', ?, 'DONE', ?, ?, ?, IF(?, NOW(), NULL))",
                userId,
                analysisId,
                unitId,
                deleted ? null : "이 흐름은 요청을 받아 서비스로 넘깁니다",
                passed,
                FIXED_NOW.minusHours(2),
                FIXED_NOW.minusHours(2),
                deleted);
    }

    private void review(long userId, long conceptId, String grade, LocalDateTime doneAt) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via, grade) VALUES (?, ?, ?, 'DONE', 'MANUAL', ?, 'CHECK', ?)",
                userId,
                conceptId,
                doneAt.toLocalDate(),
                doneAt,
                grade);
    }

    @Test
    void AC78_AC81_설명_통과한_흐름_단원을_한_번씩_세고_목표는_5다() throws Exception {
        long u = createUser("fr1g78u");
        long other = createUser("fr1g78o");
        long a = insertAnalysis(u, "내 분석", "p");
        long gone = insertAnalysis(u, true);
        long u1 = insertFlowUnit(a, 1);
        long u2 = insertFlowUnit(a, 2);
        long u3 = insertFlowUnit(a, 3);
        long u4 = insertFlowUnit(a, 4);
        long g1 = insertFlowUnit(gone, 1);

        explainFlow(u, a, u1, true, false);
        explainFlow(u, a, u1, true, false); // 같은 단원 두 번 통과 → 한 번
        explainFlow(u, a, u2, false, false); // 통과 못 함
        explainFlow(u, a, u3, true, false);
        explainFlow(u, a, u4, null, false); // 판정 전
        explainFlow(u, gone, g1, true, false); // 지운 분석
        explainFlow(other, a, u2, true, false); // 다른 회원의 통과

        summary(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.explainableFlows.explained").value(2))
                .andExpect(jsonPath("$.explainableFlows.goal").value(5))
                // 기존 필드는 그대로 (AC81)
                .andExpect(jsonPath("$.learnedCount").value(0))
                .andExpect(jsonPath("$.streak").value(0));
    }

    @Test
    void AC78_지운_설명도_통과한_사실은_센다() throws Exception {
        long u = createUser("fr1g78d");
        long a = insertAnalysis(u, "내 분석", "p");
        explainFlow(u, a, insertFlowUnit(a, 1), true, true);

        summary(u).andExpect(jsonPath("$.explainableFlows.explained").value(1));
    }

    @Test
    void AC79_5개를_채우면_다음_목표는_10이다() throws Exception {
        long u = createUser("fr1g79u");
        long a = insertAnalysis(u, "내 분석", "p");
        for (int no = 1; no <= 5; no++) {
            explainFlow(u, a, insertFlowUnit(a, no), true, false);
        }

        summary(u)
                .andExpect(jsonPath("$.explainableFlows.explained").value(5))
                .andExpect(jsonPath("$.explainableFlows.goal").value(10));
    }

    @Test
    void AC80_AC81_최근_14일_퀴즈_정답률과_복습_유지율() throws Exception {
        long u = createUser("fr1g80u");
        long c1 = insertConcept("f14-test-fr1g80-a", "PUBLISHED");
        long c2 = insertConcept("f14-test-fr1g80-b", "PUBLISHED");
        long c3 = insertConcept("f14-test-fr1g80-c", "PUBLISHED");
        long c4 = insertConcept("f14-test-fr1g80-d", "PUBLISHED");
        long c5 = insertConcept("f14-test-fr1g80-e", "PUBLISHED");

        long a = insertAnalysis(u, "퀴즈 분석", "p");
        long quiz = insertQuiz(a);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0, 0});
        // 14일 밖: 2/2 정답 → 전체 정답률에만
        insertAttempt(quiz, u, FIXED_NOW.minusDays(20), q.subList(0, 2), 0, 0);
        // 14일 안: 1/4 → 25%
        insertAttempt(quiz, u, FIXED_NOW.minusDays(3), q, 0, 1, 1, 1);

        // 복습: 14일 안 GOOD·EASY·AGAIN → 2/3 = 67%, 14일 밖 HARD·평가 없는 체크·퀴즈 자동 완료는 세지 않는다
        review(u, c1, "GOOD", FIXED_NOW.minusDays(2));
        review(u, c2, "EASY", FIXED_NOW.minusDays(1));
        review(u, c3, "AGAIN", FIXED_NOW.minusDays(1));
        review(u, c4, "HARD", FIXED_NOW.minusDays(30));
        review(u, c5, null, FIXED_NOW.minusDays(1));
        // 퀴즈 정답으로 자동 완료된 복습은 grade가 있어도 4버튼 평가가 아니다 (review_counted = FALSE, Codex)
        review(
                u,
                insertConcept("f14-test-fr1g80-quiz", "PUBLISHED"),
                "HARD",
                FIXED_NOW.minusDays(1));
        jdbc.update(
                "UPDATE review_plans SET review_counted = FALSE, done_via = 'QUIZ' WHERE user_id ="
                        + " ? AND grade = 'HARD' AND done_at > ?",
                u,
                FIXED_NOW.minusDays(14));

        summary(u)
                .andExpect(jsonPath("$.quizAccuracy").value(50))
                .andExpect(jsonPath("$.quizAccuracy14d").value(25))
                .andExpect(jsonPath("$.reviewRetention14d").value(67));
    }

    @Test
    void AC80_14일_경계는_11월_6일_0시부터이고_그_전_1초는_빠진다() throws Exception {
        long u = createUser("fr1g80b");
        long a = insertAnalysis(u, "경계", "p");
        long quiz = insertQuiz(a);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0});
        LocalDateTime start = LocalDateTime.of(2026, 11, 6, 0, 0, 0);
        insertAttempt(quiz, u, start, q.subList(0, 1), 0); // 안: 1/1
        insertAttempt(quiz, u, start.minusSeconds(1), q.subList(1, 2), 1); // 밖: 0/1
        review(u, insertConcept("f14-test-fr1g80b-in", "PUBLISHED"), "AGAIN", start);
        review(
                u,
                insertConcept("f14-test-fr1g80b-out", "PUBLISHED"),
                "GOOD",
                start.minusSeconds(1));

        summary(u)
                .andExpect(jsonPath("$.quizAccuracy14d").value(100))
                .andExpect(jsonPath("$.reviewRetention14d").value(0));
    }

    @Test
    void AC84_지운_분석의_설명_통과도_첫_여정_칸은_채운_채로_둔다() throws Exception {
        long u = createUser("fr1g84d");
        long gone = insertAnalysis(u, true);
        explainFlow(u, gone, insertFlowUnit(gone, 1), true, false);

        summary(u)
                .andExpect(jsonPath("$.explainableFlows.explained").value(0))
                .andExpect(jsonPath("$.onboarding.flowExplained").value(true));
    }

    @Test
    void AC80_AC82_기록이_없으면_보조_지표는_null이고_흐름은_0_5_쉼은_2개다() throws Exception {
        long u = createUser("fr1g80e");

        summary(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.explainableFlows.explained").value(0))
                .andExpect(jsonPath("$.explainableFlows.goal").value(5))
                .andExpect(jsonPath("$.quizAccuracy14d").value(nullValue()))
                .andExpect(jsonPath("$.reviewRetention14d").value(nullValue()))
                .andExpect(jsonPath("$.freezesLeft").value(2))
                .andExpect(jsonPath("$.onboarding.flowRead").value(false))
                .andExpect(jsonPath("$.onboarding.flowExplained").value(false))
                .andExpect(jsonPath("$.onboarding.reviewDone").value(false));
    }

    @Test
    void AC84_첫_여정_단계_흐름_읽음_설명_통과_복습_하나() throws Exception {
        long u = createUser("fr1g84u");
        long a = insertAnalysis(u, "내 분석", "p");
        long unit = insertFlowUnit(a, 1);
        jdbc.update(
                "INSERT INTO flow_unit_reads (user_id, flow_unit_id, read_at) VALUES (?, ?, ?)",
                u,
                unit,
                FIXED_NOW.minusHours(1));
        explainFlow(u, a, unit, true, false);
        review(u, insertConcept("f14-test-fr1g84", "PUBLISHED"), "GOOD", FIXED_NOW.minusHours(1));

        summary(u)
                .andExpect(jsonPath("$.onboarding.analyzed").value(true))
                .andExpect(jsonPath("$.onboarding.flowRead").value(true))
                .andExpect(jsonPath("$.onboarding.flowExplained").value(true))
                .andExpect(jsonPath("$.onboarding.reviewDone").value(true));
    }
}
