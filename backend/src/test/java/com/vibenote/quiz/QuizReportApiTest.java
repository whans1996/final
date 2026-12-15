package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** UC-2 R1·R2 퀴즈 문항 신고·관리자 처리·무효 문항 제외 (docs/specs/UC-2-quiz-trust.md AC7~AC13). */
class QuizReportApiTest extends QuizTestSupport {

    @Autowired QuizMapper quizMapper;
    @Autowired com.vibenote.learning.LearningQueryService learningQueryService;

    @Test
    void UC2_AC1_근거_인용을_문항과_함께_저장한다() {
        long owner = createUser("revowner");
        long analysis = insertAnalysis(owner, false);
        quizMapper.insertQuestions(
                insertQuiz(analysis),
                List.of(
                        new GeneratedQuestion(
                                null,
                                "질문",
                                List.of("a", "b", "c", "d"),
                                0,
                                "해설",
                                com.vibenote.quiz.domain.QuestionType.MCQ,
                                null,
                                new QuizEvidence("src/A.java", "return ok(\"x\");")),
                        new GeneratedQuestion(
                                null, "근거 없음", List.of("a", "b", "c", "d"), 0, "해설")));

        assertThat(
                        jdbc.queryForList(
                                "SELECT JSON_UNQUOTE(JSON_EXTRACT(evidence, '$.quote')) FROM"
                                        + " quiz_questions q JOIN quizzes z ON z.id = q.quiz_id"
                                        + " WHERE z.analysis_id = ? ORDER BY q.id",
                                String.class,
                                analysis))
                .containsExactly("return ok(\"x\");", null);
    }

    private String admin(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "ADMIN");
    }

    private ResultActions report(long userId, long questionId, String body) throws Exception {
        return mockMvc.perform(
                post("/api/quiz-questions/{qid}/reports", questionId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    private ResultActions resolve(long adminId, long questionId, String action) throws Exception {
        return mockMvc.perform(
                post("/api/admin/quiz-reports/{qid}/" + action, questionId)
                        .header(HttpHeaders.AUTHORIZATION, admin(adminId)));
    }

    private static final String WRONG =
            "{\"reason\": \"WRONG_ANSWER\", \"comment\": \"ok()를 반환합니다.\"}";

    @Test
    void UC2_AC7_볼_수_있는_문항을_신고하면_201이고_처리_전에_다시_보내면_200으로_바뀐다() throws Exception {
        long owner = createUser("rpowner");
        long member = createUser("rpmember");
        long analysis = insertAnalysis(owner, false);
        List<Long> q = insertQuestions(insertQuiz(analysis), new int[] {0, 0});
        long team = insertTeam(owner);
        addMember(team, member, "MEMBER");
        share(team, analysis);

        report(owner, q.get(0), WRONG)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questionId").value(q.get(0)))
                .andExpect(jsonPath("$.reason").value("WRONG_ANSWER"))
                .andExpect(jsonPath("$.comment").value("ok()를 반환합니다."))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.reportedAt").value("2026-11-19T17:30:00"));
        report(member, q.get(0), "{\"reason\": \"AMBIGUOUS\"}").andExpect(status().isCreated());
        report(owner, q.get(0), "{\"reason\": \"NOT_IN_CODE\", \"comment\": \"  \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reason").value("NOT_IN_CODE"))
                .andExpect(jsonPath("$.comment").doesNotExist());

        assertThat(count("quiz_question_reports", "question_id = ?", q.get(0))).isEqualTo(2);
    }

    @Test
    void UC2_AC8_사유_설명_검증_볼_수_없는_문항_처리된_신고_비로그인() throws Exception {
        long owner = createUser("rvowner");
        long stranger = createUser("rvstranger");
        long adminId = createUser("rvadmin");
        List<Long> q = insertQuestions(insertQuiz(insertAnalysis(owner, false)), new int[] {0, 0});
        long deletedQ =
                insertQuestions(insertQuiz(insertAnalysis(owner, true)), new int[] {0}).get(0);

        report(owner, q.get(0), "{\"reason\": \"BAD\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        report(owner, q.get(0), "{\"comment\": \"x\"}").andExpect(status().isBadRequest());
        report(owner, q.get(0), "{\"reason\": \"OTHER\", \"comment\": \"" + "a".repeat(301) + "\"}")
                .andExpect(status().isBadRequest());
        report(stranger, q.get(0), WRONG)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUIZ_404"));
        report(owner, 999_999_999L, WRONG).andExpect(status().isNotFound());
        report(owner, deletedQ, WRONG).andExpect(status().isNotFound());
        mockMvc.perform(
                        post("/api/quiz-questions/{qid}/reports", q.get(0))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(WRONG))
                .andExpect(status().isUnauthorized());

        report(owner, q.get(0), WRONG).andExpect(status().isCreated());
        resolve(adminId, q.get(0), "reject").andExpect(status().isNoContent());
        report(owner, q.get(0), WRONG)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUIZ_003"));
    }

    @Test
    void UC2_AC9_관리자_목록은_문항마다_한_행이고_ADMIN만_본다() throws Exception {
        long owner = createUser("rlowner");
        long member = createUser("rlmember");
        long adminId = createUser("rladmin");
        long analysis = insertAnalysis(owner, false);
        List<Long> q = insertQuestions(insertQuiz(analysis), new int[] {1, 0, 0});
        jdbc.update(
                "UPDATE quiz_questions SET evidence = '{\"path\": \"A.java\", \"quote\":"
                        + " \"return ok(\"}' WHERE id = ?",
                q.get(0));
        long team = insertTeam(owner);
        addMember(team, member, "MEMBER");
        share(team, analysis);
        report(owner, q.get(0), WRONG).andExpect(status().isCreated());
        report(member, q.get(0), "{\"reason\": \"WRONG_ANSWER\"}").andExpect(status().isCreated());
        report(owner, q.get(1), "{\"reason\": \"OTHER\", \"comment\": \"오타\"}")
                .andExpect(status().isCreated());
        report(owner, q.get(2), WRONG).andExpect(status().isCreated());
        resolve(adminId, q.get(2), "reject").andExpect(status().isNoContent());

        mockMvc.perform(
                        get("/api/admin/quiz-reports")
                                .header(HttpHeaders.AUTHORIZATION, admin(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                // 최근 신고 시각이 같으면(고정 시계) 문항 id 내림차순
                .andExpect(
                        jsonPath(
                                "$.items[*].questionId",
                                contains(q.get(1).intValue(), q.get(0).intValue())))
                .andExpect(
                        jsonPath("$.items[?(@.questionId == %d)].reportCount".formatted(q.get(0)))
                                .value(2))
                .andExpect(
                        jsonPath(
                                        "$.items[?(@.questionId == %d)].reasons.WRONG_ANSWER"
                                                .formatted(q.get(0)))
                                .value(2))
                .andExpect(
                        jsonPath("$.items[?(@.questionId == %d)].comments[0]".formatted(q.get(0)))
                                .value("ok()를 반환합니다."))
                .andExpect(
                        jsonPath(
                                        "$.items[?(@.questionId == %d)].evidence.quote"
                                                .formatted(q.get(0)))
                                .value("return ok("))
                .andExpect(
                        jsonPath("$.items[?(@.questionId == %d)].answerIndex".formatted(q.get(0)))
                                .value(1))
                .andExpect(
                        jsonPath("$.items[?(@.questionId == %d)].evidence".formatted(q.get(1)))
                                .value(contains((Object) null)));
        mockMvc.perform(
                        get("/api/admin/quiz-reports?status=REJECTED")
                                .header(HttpHeaders.AUTHORIZATION, admin(adminId)))
                .andExpect(jsonPath("$.items[*].questionId", contains(q.get(2).intValue())))
                .andExpect(jsonPath("$.items[0].status").value("REJECTED"));
        mockMvc.perform(
                        get("/api/admin/quiz-reports?status=DONE")
                                .header(HttpHeaders.AUTHORIZATION, admin(adminId)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(
                        get("/api/admin/quiz-reports")
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isForbidden());
    }

    @Test
    void UC2_AC10_AC11_인정하면_무효_숨김이고_기각하면_문항은_그대로이며_열린_신고가_없으면_404() throws Exception {
        long owner = createUser("raowner");
        long adminId = createUser("raadmin");
        long analysis = insertAnalysis(owner, false);
        List<Long> q = insertQuestions(insertQuiz(analysis), new int[] {0, 0, 0});
        report(owner, q.get(0), WRONG).andExpect(status().isCreated());
        report(owner, q.get(1), WRONG).andExpect(status().isCreated());

        resolve(adminId, q.get(0), "accept").andExpect(status().isNoContent());
        resolve(adminId, q.get(1), "reject").andExpect(status().isNoContent());
        resolve(adminId, q.get(2), "accept")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUIZ_002"));
        resolve(adminId, q.get(0), "reject").andExpect(status().isNotFound());

        assertThat(
                        count(
                                "quiz_questions",
                                "id = ? AND invalidated_at IS NOT NULL AND hidden_at IS NOT NULL",
                                q.get(0)))
                .isEqualTo(1);
        assertThat(count("quiz_questions", "id = ? AND hidden_at IS NULL", q.get(1))).isEqualTo(1);
        assertThat(
                        count(
                                "quiz_question_reports",
                                "status = 'ACCEPTED' AND question_id = ?",
                                q.get(0)))
                .isEqualTo(1);
        assertThat(
                        count(
                                "quiz_question_reports",
                                "status = 'REJECTED' AND question_id = ?",
                                q.get(1)))
                .isEqualTo(1);
    }

    @Test
    void UC2_AC10_이미_숨긴_문항의_숨김_시각은_그대로이고_보이는_마지막_문항도_인정한다() throws Exception {
        long owner = createUser("rhowner");
        long adminId = createUser("rhadmin");
        long analysis = insertAnalysis(owner, false);
        List<Long> q = insertQuestions(insertQuiz(analysis), new int[] {0, 0});
        jdbc.update(
                "UPDATE quiz_questions SET hidden_at = '2026-11-01 10:00:00' WHERE id = ?",
                q.get(1));
        report(owner, q.get(0), WRONG).andExpect(status().isCreated());
        report(owner, q.get(1), WRONG).andExpect(status().isCreated());

        resolve(adminId, q.get(1), "accept").andExpect(status().isNoContent());
        // 주인 숨김은 보이는 마지막 문항을 막지만(QUIZ_409), 틀린 문항은 모두에게서 빠져야 하므로 인정은 막지 않는다 (spec 1.1절 7)
        resolve(adminId, q.get(0), "accept").andExpect(status().isNoContent());

        assertThat(
                        count(
                                "quiz_questions",
                                "id = ? AND hidden_at = '2026-11-01 10:00:00' AND invalidated_at IS"
                                        + " NOT NULL",
                                q.get(1)))
                .isEqualTo(1);
        mockMvc.perform(
                        get("/api/analyses/{id}/quiz", analysis)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(0));
    }

    @Test
    void UC2_AC12_무효_문항은_주인이_다시_보이게_할_수_없고_숨김_목록에_무효로_나온다() throws Exception {
        long owner = createUser("riowner");
        long adminId = createUser("riadmin");
        long analysis = insertAnalysis(owner, false);
        List<Long> q = insertQuestions(insertQuiz(analysis), new int[] {0, 0, 0});
        report(owner, q.get(0), WRONG).andExpect(status().isCreated());
        resolve(adminId, q.get(0), "accept").andExpect(status().isNoContent());
        mockMvc.perform(
                        patch("/api/analyses/{id}/quiz/questions/{qid}", analysis, q.get(1))
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"hidden\": true}"))
                .andExpect(status().isOk());

        mockMvc.perform(
                        patch("/api/analyses/{id}/quiz/questions/{qid}", analysis, q.get(0))
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"hidden\": false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUIZ_004"));
        mockMvc.perform(
                        get("/api/analyses/{id}/quiz", analysis)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(jsonPath("$.questions[*].id", contains(q.get(2).intValue())))
                .andExpect(
                        jsonPath("$.hiddenQuestions[?(@.id == %d)].invalidated".formatted(q.get(0)))
                                .value(contains(true)))
                .andExpect(
                        jsonPath("$.hiddenQuestions[?(@.id == %d)].invalidated".formatted(q.get(1)))
                                .value(contains(false)));
    }

    @Test
    void UC2_AC13_무효_문항의_답은_정답률과_오답_복습_판정에서_빠진다() throws Exception {
        long owner = createUser("rsowner");
        long adminId = createUser("rsadmin");
        long concept = insertConcept("f14-test-신고", "PUBLISHED");
        long analysis = insertAnalysis(owner, false);
        long quiz = insertQuiz(analysis);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0, 0, 0}, concept, null, null, null);
        // 1번(개념 있음)은 틀리고 나머지 3개는 맞힘 → 정답률 75%
        insertAttempt(quiz, owner, FIXED_NOW.minusMinutes(10), q, 1, 0, 0, 0);
        mockMvc.perform(
                        get("/api/users/me/learning-summary")
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(jsonPath("$.quizAccuracy").value(75));

        report(owner, q.get(0), WRONG).andExpect(status().isCreated());
        resolve(adminId, q.get(0), "accept").andExpect(status().isNoContent());

        mockMvc.perform(
                        get("/api/users/me/learning-summary")
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(jsonPath("$.quizAccuracy").value(100));
        mockMvc.perform(
                        get("/api/users/{id}/stats", owner)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(jsonPath("$.quizAccuracy").value(100));
        assertThat(
                        quizMapper.findConceptsAnsweredWrong(
                                owner,
                                List.of(concept),
                                FIXED_NOW.minusDays(1),
                                FIXED_NOW.plusDays(1)))
                .isEmpty();
    }

    @Test
    void UC2_AC13_무효로_인정된_문항의_오답은_학습함을_막지_않는다() throws Exception {
        long owner = createUser("rslearn");
        long adminId = createUser("rslearnadm");
        long concept = insertConcept("f14-test-학습함", "PUBLISHED");
        long analysis = insertAnalysis(owner, false);
        long quiz = insertQuiz(analysis);
        List<Long> q = insertQuestions(quiz, new int[] {0, 0}, concept, concept);
        // 같은 개념: 1번은 맞히고, 잘못 만든 2번은 틀림
        insertAttempt(quiz, owner, FIXED_NOW.minusMinutes(10), q, 0, 1);
        assertThat(learningQueryService.states(owner, List.of(concept)).get(concept).learned())
                .isFalse();

        report(owner, q.get(1), WRONG).andExpect(status().isCreated());
        resolve(adminId, q.get(1), "accept").andExpect(status().isNoContent());

        // 주인이 숨긴 오답과 달리, 관리자가 무효로 확정한 문항의 오답은 학습함 판정에서 빠진다 (PR #511 Codex 리뷰)
        assertThat(learningQueryService.states(owner, List.of(concept)).get(concept).learned())
                .isTrue();
    }
}
