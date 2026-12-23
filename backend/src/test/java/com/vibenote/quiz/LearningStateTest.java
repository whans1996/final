package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.learning.LearningQueryService;
import com.vibenote.learning.domain.ConceptLearningState;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * L-1c AC1·AC2·AC8: "학습함" 정의와 통계, 복습 계획의 doneVia·quizRequired (docs/specs/L-1c-loop-close.md 2절).
 */
class LearningStateTest extends QuizTestSupport {

    private static final LocalDateTime T = LocalDateTime.of(2026, 11, 18, 9, 0, 0);

    @Autowired LearningQueryService learning;

    void donePlan(long userId, long conceptId) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at,"
                        + " done_via) VALUES (?, ?, '2026-11-18', 'DONE', 'WRONG', ?, 'CHECK')",
                userId,
                conceptId,
                T);
    }

    @Test
    void AC1_퀴즈가_있으면_마지막_답이_모두_정답일_때_학습함이고_체크만_하면_읽음이다() {
        long u = createUser("l1c1u");
        long a = insertConcept("f14-test-l1c1-a", "PUBLISHED");
        long b = insertConcept("f14-test-l1c1-b", "PUBLISHED");
        long c = insertConcept("f14-test-l1c1-c", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0}, a, a, c);
        insertAttempt(quiz, u, T, q.subList(0, 2), 1, 1);
        insertAttempt(quiz, u, T.plusHours(1), q.subList(0, 2), 0, 0);
        donePlan(u, b);
        donePlan(u, c);

        Map<Long, ConceptLearningState> states = learning.states(u, List.of(a, b, c));
        assertThat(states.get(a)).isEqualTo(new ConceptLearningState(a, true, true, false));
        assertThat(states.get(b)).isEqualTo(new ConceptLearningState(b, false, true, false));
        assertThat(states.get(c)).isEqualTo(new ConceptLearningState(c, true, false, true));

        // A의 한 문항을 다시 틀리면 학습함이 아니다
        insertAttempt(quiz, u, T.plusHours(2), q.subList(0, 1), 2);
        assertThat(learning.states(u, List.of(a)).get(a).learned()).isFalse();
    }

    @Test
    void AC1_문항이_삭제한_분석이나_공유가_끊긴_팀_분석에만_있으면_퀴즈_필요가_아니다() {
        long u = createUser("l1c1d");
        long w = createUser("l1c1w");
        long gone = insertConcept("f14-test-l1c1-gone", "PUBLISHED");
        long unshared = insertConcept("f14-test-l1c1-unshared", "PUBLISHED");
        long shared = insertConcept("f14-test-l1c1-shared", "PUBLISHED");

        // 삭제한 내 분석에서 맞힘 → 퀴즈 필요 아님, 맞힌 기록으로 학습함
        long deletedQuiz = insertQuiz(insertAnalysis(u, true));
        List<Long> dq = insertQuestions(deletedQuiz, new int[] {0}, gone);
        insertAttempt(deletedQuiz, u, T, dq, 0);

        // 공유가 끊긴 팀 분석(공유 행 없음)에서 틀림 → 퀴즈 필요 아님, 맞힌 적 없음 → 학습함 아님
        long otherQuiz = insertQuiz(insertAnalysis(w, false));
        List<Long> oq = insertQuestions(otherQuiz, new int[] {0}, unshared);
        insertAttempt(otherQuiz, u, T, oq, 1);

        // 지금 공유된 팀 분석의 문항은 퀴즈 필요
        long team = insertTeam(w);
        addMember(team, u, "MEMBER");
        long sharedAnalysis = insertAnalysis(w, false);
        share(team, sharedAnalysis);
        insertQuestions(insertQuiz(sharedAnalysis), new int[] {0}, shared);

        Map<Long, ConceptLearningState> states =
                learning.states(u, List.of(gone, unshared, shared));
        assertThat(states.get(gone)).isEqualTo(new ConceptLearningState(gone, false, true, false));
        assertThat(states.get(unshared))
                .isEqualTo(new ConceptLearningState(unshared, false, false, false));
        assertThat(states.get(shared))
                .isEqualTo(new ConceptLearningState(shared, true, false, false));
    }

    @Test
    void AC2_학습한_카드_수는_새_정의로_센_공개_카드다() throws Exception {
        long u = createUser("l1c2u");
        long a = insertConcept("f14-test-l1c2-a", "PUBLISHED");
        long b = insertConcept("f14-test-l1c2-b", "PUBLISHED");
        long c = insertConcept("f14-test-l1c2-c", "PUBLISHED");
        long draft = insertConcept("f14-test-l1c2-draft", "DRAFT");
        long hidden = insertConcept("f14-test-l1c2-hidden", "HIDDEN");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0, 0}, a, c, draft, hidden);
        insertAttempt(quiz, u, T, q, 0, 1, 0, 0);
        donePlan(u, b);
        donePlan(u, c);

        // 학습함: A(정답)·B(문항 없음 + 체크) = 2. C는 읽음, DRAFT·HIDDEN은 세지 않는다
        mockMvc.perform(get("/api/users/{id}/stats", u))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learnedConceptCount").value(2));
        assertThat(learning.countPublished(u).learned()).isEqualTo(2);
        assertThat(learning.countPublished(u).read()).isEqualTo(1);
    }

    // ── AC8 복습 계획 doneVia·quizRequired ──

    private long todoPlan(long userId, long conceptId) {
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason) VALUES"
                        + " (?, ?, '2026-11-20', 'TODO', 'MANUAL')",
                userId,
                conceptId);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private ResultActions patchPlan(long userId, long planId, String status) throws Exception {
        return mockMvc.perform(
                patch("/api/review-plans/{id}", planId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"" + status + "\"}"));
    }

    @Test
    void AC8_체크하면_doneVia가_CHECK이고_되돌리면_null이며_항목에_quizRequired가_있다() throws Exception {
        long u = createUser("l1c8u");
        long quizCard = insertConcept("f14-test-l1c8-quiz", "PUBLISHED");
        long freeCard = insertConcept("f14-test-l1c8-free", "PUBLISHED");
        insertQuestions(insertQuiz(insertAnalysis(u, false)), new int[] {0}, quizCard);
        long p1 = todoPlan(u, quizCard);
        long p2 = todoPlan(u, freeCard);

        patchPlan(u, p1, "DONE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.doneVia").value("CHECK"))
                .andExpect(jsonPath("$.quizRequired").value(true));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT done_via FROM review_plans WHERE id = ?", String.class, p1))
                .isEqualTo("CHECK");
        patchPlan(u, p1, "TODO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.doneVia").value(nullValue()));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT done_via FROM review_plans WHERE id = ?", String.class, p1))
                .isNull();

        mockMvc.perform(
                        get("/api/review-plans?from=2026-11-20&to=2026-11-20")
                                .header(HttpHeaders.AUTHORIZATION, bearer(u)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(p1))
                .andExpect(jsonPath("$.items[0].quizRequired").value(true))
                .andExpect(jsonPath("$.items[0].doneVia").value(nullValue()))
                .andExpect(jsonPath("$.items[1].id").value(p2))
                .andExpect(jsonPath("$.items[1].quizRequired").value(false));
    }

    @Test
    void AC8_퀴즈로_이미_학습함인_카드를_체크하면_doneVia가_QUIZ다() throws Exception {
        long u = createUser("l1c8q");
        long card = insertConcept("f14-test-l1c8-learned", "PUBLISHED");
        long quiz = insertQuiz(insertAnalysis(u, false));
        List<Long> q = insertQuestions(quiz, new int[] {0}, card);
        insertAttempt(quiz, u, LocalDateTime.of(2026, 11, 19, 9, 0), q, 0);
        long p = todoPlan(u, card);

        patchPlan(u, p, "DONE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.doneVia").value("QUIZ"))
                .andExpect(jsonPath("$.quizRequired").value(true));
    }
}
