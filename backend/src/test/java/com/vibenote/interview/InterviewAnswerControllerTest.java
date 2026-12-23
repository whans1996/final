package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.common.exception.BusinessException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

/** I-1b AC1(접수)·AC6~AC11 (권한·검증·상태·조회·다시 시도·다시 만들기·삭제). 생성기는 가짜로 둔다. */
class InterviewAnswerControllerTest extends InterviewAnswerTestSupport {

    @MockitoBean InterviewFeedbackGenerator feedbackGenerator;
    @MockitoBean InterviewGenerator interviewGenerator;

    @Autowired InterviewAnswerService answerService;
    @Autowired InterviewSaveService interviewSaveService;
    @Autowired AnalysisService analysisService;
    @Autowired InterviewMapper interviewMapper;

    private ResultActions submit(long questionId, Long userId, String body) throws Exception {
        var request =
                post("/api/interview-questions/" + questionId + "/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body);
        if (userId != null) {
            request.header("Authorization", bearer(userId));
        }
        return mockMvc.perform(request);
    }

    private static String body(String answer) {
        return "{\"answer\":" + (answer == null ? "null" : "\"" + answer + "\"") + "}";
    }

    @Test
    void AC1_질문에_답을_보내면_202와_PENDING을_받고_커밋_뒤_생성기를_부른다() throws Exception {
        Fixture f = done("an1");

        submit(f.questionId(), f.userId(), body("  " + VALID_ANSWER + "  "))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.questionId").value(f.questionId()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.answer").value(VALID_ANSWER))
                .andExpect(jsonPath("$.feedback").value(nullValue()))
                .andExpect(jsonPath("$.feedbackAt").value(nullValue()))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        long answerId =
                jdbc.queryForObject(
                        "SELECT id FROM interview_answers WHERE question_id = ?",
                        Long.class,
                        f.questionId());
        assertThat(answerRow(answerId).get("answer")).isEqualTo(VALID_ANSWER);
        assertThat(((Number) answerRow(answerId).get("user_id")).longValue()).isEqualTo(f.userId());
        verify(feedbackGenerator, timeout(2000)).generate(answerId);
    }

    @Test
    void AC6_길이가_틀리면_400_남의_것_없는_것_삭제된_것은_404_토큰_없으면_401() throws Exception {
        Fixture f = done("an2");
        long other = createUser("an2o");

        submit(f.questionId(), f.userId(), body("   짧은 답     "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.answer").isNotEmpty());
        submit(f.questionId(), f.userId(), body("가".repeat(2001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.answer").isNotEmpty());
        submit(f.questionId(), f.userId(), body(null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.answer").isNotEmpty());
        // 경계: 정확히 10자·2,000자는 받는다
        submit(f.questionId(), f.userId(), body("가".repeat(2000))).andExpect(status().isAccepted());

        Fixture g = done("an2b");
        submit(g.questionId(), g.userId(), body("가".repeat(10))).andExpect(status().isAccepted());

        Fixture h = done("an2c");
        submit(h.questionId(), other, body(VALID_ANSWER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INTERVIEW_404"));
        submit(999_999_999L, h.userId(), body(VALID_ANSWER)).andExpect(status().isNotFound());
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", h.analysisId());
        submit(h.questionId(), h.userId(), body(VALID_ANSWER)).andExpect(status().isNotFound());
        submit(h.questionId(), null, body(VALID_ANSWER))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
        assertThat(answerCount(h.questionId())).isZero();
    }

    @Test
    void AC7_이슈473_면접이_FAILED여도_지금_묶음_질문에는_답할_수_있다() throws Exception {
        Fixture f = done("an473");
        jdbc.update(
                "UPDATE analysis_interviews SET status = 'FAILED', error_code = 'LLM_502' WHERE id"
                        + " = ?",
                f.interviewId());

        submit(f.questionId(), f.userId(), body(VALID_ANSWER)).andExpect(status().isAccepted());
        assertThat(answerCount(f.questionId())).isEqualTo(1);
    }

    @Test
    void AC7_면접을_다시_만드는_중이거나_그_질문에_PENDING_답이_있으면_409() throws Exception {
        Fixture f = done("an3");
        insertAnswer(f.questionId(), f.userId(), "PENDING", null);

        submit(f.questionId(), f.userId(), body(VALID_ANSWER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INTERVIEW_001"));

        Fixture g = done("an3b");
        jdbc.update(
                "UPDATE analysis_interviews SET status = 'PENDING' WHERE id = ?", g.interviewId());
        submit(g.questionId(), g.userId(), body(VALID_ANSWER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INTERVIEW_001"));
        assertThat(answerCount(g.questionId())).isZero();
        // #404: 앞 테스트의 늦은 비동기 호출이 섞이지 않게 이 테스트의 답 id로만 본다
        for (long user : new long[] {f.userId(), g.userId()}) {
            answerIdsOf(user).forEach(id -> verify(feedbackGenerator, never()).generate(id));
        }
    }

    @Test
    void AC7_같은_질문에_답_2개가_동시에_오면_하나만_202다() throws Exception {
        Fixture f = done("an4");
        CountDownLatch start = new CountDownLatch(1);
        Callable<String> call =
                () -> {
                    start.await();
                    try {
                        answerService.submit(f.userId(), f.questionId(), VALID_ANSWER);
                        return "OK";
                    } catch (BusinessException e) {
                        return e.getErrorCode().name();
                    }
                };
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<String>> results = List.of(pool.submit(call), pool.submit(call));
            start.countDown();
            List<String> codes = List.of(results.get(0).get(), results.get(1).get());
            assertThat(codes).containsExactlyInAnyOrder("OK", "INTERVIEW_001");
        } finally {
            pool.shutdown();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
        assertThat(answerCount(f.questionId())).isEqualTo(1);
        // 생성(LLM 호출)도 한 번만 시작한다 (리뷰 반영)
        verify(feedbackGenerator, timeout(2000).times(1)).generate(anyLong());
    }

    @Test
    void AC7_다른_질문의_답은_동시에_PENDING일_수_있다() throws Exception {
        Fixture f = done("an5");
        insertQuestion(f.interviewId(), 2, fileIds(f.analysisId()).get(0), "[]");
        long second =
                jdbc.queryForObject(
                        "SELECT id FROM interview_questions WHERE interview_id = ? AND no = 2",
                        Long.class,
                        f.interviewId());
        insertAnswer(f.questionId(), f.userId(), "PENDING", null);

        submit(second, f.userId(), body(VALID_ANSWER)).andExpect(status().isAccepted());
    }

    @Test
    void AC8_PENDING_답이_있으면_면접_다시_만들기는_409이고_아무것도_바꾸지_않는다() throws Exception {
        Fixture f = done("an6");
        insertAnswer(f.questionId(), f.userId(), "PENDING", null);

        mockMvc.perform(
                        post("/api/analyses/" + f.analysisId() + "/interview")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INTERVIEW_409"));
        assertThat(interviewRow(f.analysisId()).get("status")).isEqualTo("DONE");
        assertThat(((Number) interviewRow(f.analysisId()).get("regenerations")).intValue())
                .isZero();
        verify(interviewGenerator, never()).generate(f.interviewId());
    }

    @Test
    void AC9_답_조회와_면접_조회에_답_목록과_답한_질문_수가_있고_숨김_카드_이름은_null이다() throws Exception {
        long shown = concept("보임", "PUBLISHED");
        long hidden = concept("숨김", "HIDDEN");
        Fixture f = done("an7", shown, hidden);
        long other = createUser("an7o");
        String feedback =
                ("{\"coveredPoints\":[1],\"missedPoints\":[],\"conceptErrors\":[{\"quote\":\"q\","
                                + "\"correction\":\"c\",\"conceptId\":%d},{\"quote\":\"q2\","
                                + "\"correction\":\"c2\",\"conceptId\":%d}],\"advice\":\"보완\","
                                + "\"review\":[{\"conceptId\":%d,\"action\":\"ADDED\","
                                + "\"planDate\":\"2026-12-04\"},{\"conceptId\":%d,"
                                + "\"action\":\"NO_CARD\",\"planDate\":null}]}")
                        .formatted(shown, hidden, shown, hidden);
        long older = insertAnswer(f.questionId(), f.userId(), "FAILED", "LLM_502");
        long latest = insertAnswer(f.questionId(), f.userId(), "DONE", null, "PARTIAL", feedback);

        mockMvc.perform(
                        get("/api/interview-answers/" + latest)
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.feedback.grade").value("PARTIAL"))
                .andExpect(jsonPath("$.feedback.coveredPoints[0]").value(1))
                .andExpect(jsonPath("$.feedback.conceptErrors[0].concept.id").value(shown))
                .andExpect(jsonPath("$.feedback.conceptErrors[0].concept.name").value("I1A-보임"))
                .andExpect(jsonPath("$.feedback.conceptErrors[1].concept").value(nullValue()))
                .andExpect(jsonPath("$.feedback.review[0].conceptName").value("I1A-보임"))
                .andExpect(jsonPath("$.feedback.review[0].planDate").value("2026-12-04"))
                .andExpect(jsonPath("$.feedback.review[1].conceptName").value(nullValue()))
                .andExpect(jsonPath("$.feedbackAt").isNotEmpty());

        mockMvc.perform(
                        get("/api/analyses/" + f.analysisId() + "/interview")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answeredQuestionCount").value(1))
                .andExpect(jsonPath("$.questions[0].answers.length()").value(2))
                .andExpect(jsonPath("$.questions[0].answers[0].id").value(latest))
                .andExpect(jsonPath("$.questions[0].answers[1].id").value(older))
                .andExpect(jsonPath("$.questions[0].answers[1].status").value("FAILED"))
                .andExpect(
                        jsonPath("$.questions[0].answers[1].errorMessage")
                                .value("AI 응답 형식이 올바르지 않아 피드백을 만들지 못했습니다. 다시 시도해 주세요."));

        mockMvc.perform(
                        get("/api/interview-answers/" + latest)
                                .header("Authorization", bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INTERVIEW_404"));
        mockMvc.perform(get("/api/interview-answers/" + latest))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(
                        get("/api/interview-answers/999999999")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isNotFound());
    }

    @Test
    void AC9_면접이_DONE이_아니면_답한_질문_수는_0이다() throws Exception {
        long userId = createUser("an8");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        mockMvc.perform(
                        get("/api/analyses/" + analysisId + "/interview")
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NONE"))
                .andExpect(jsonPath("$.answeredQuestionCount").value(0));
    }

    @Test
    void AC10_FAILED_답은_같은_행을_PENDING으로_되돌려_다시_만들고_아니면_409() throws Exception {
        Fixture f = done("an9");
        long failed = insertAnswer(f.questionId(), f.userId(), "FAILED", "LLM_503");

        mockMvc.perform(
                        post("/api/interview-answers/" + failed + "/retry")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value(failed))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.errorCode").value(nullValue()));
        assertThat(answerRow(failed).get("error_code")).isNull();
        verify(feedbackGenerator, timeout(2000)).generate(failed);

        // 이제 PENDING이라 다시 시도는 409
        mockMvc.perform(
                        post("/api/interview-answers/" + failed + "/retry")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INTERVIEW_001"));
        long other = createUser("an9o");
        mockMvc.perform(
                        post("/api/interview-answers/" + failed + "/retry")
                                .header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
    }

    @Test
    void AC11_이슈460_질문을_다시_만들면_성공이든_실패든_답이_남고_복습_계획도_남는다() {
        long card = concept("남음", "PUBLISHED");
        Fixture f = done("an10", card);
        insertAnswer(f.questionId(), f.userId(), "DONE", null, "WEAK", null);
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason,"
                        + " created_at) VALUES (?, ?, CURDATE(), 'TODO', 'INTERVIEW', NOW())",
                f.userId(),
                card);
        jdbc.update(
                "UPDATE analysis_interviews SET status = 'PENDING' WHERE id = ?", f.interviewId());

        interviewSaveService.complete(f.interviewId(), List.of(), List.of());

        // AC11 개정 (#460 I-4): 성공하면 이전 묶음을 보관하고 답은 남는다
        assertThat(answerCount(f.questionId())).isEqualTo(1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id = ?",
                                Integer.class,
                                f.userId()))
                .isEqualTo(1);

        Fixture g = done("an10b");
        insertAnswer(g.questionId(), g.userId(), "FAILED", "LLM_503");
        jdbc.update(
                "UPDATE analysis_interviews SET status = 'PENDING' WHERE id = ?", g.interviewId());
        interviewSaveService.markFailed(
                g.interviewId(), com.vibenote.common.exception.ErrorCode.LLM_502);
        // 실패하면 이전 묶음이 그대로 지금 묶음이다
        assertThat(answerCount(g.questionId())).isEqualTo(1);
    }

    @Test
    void AC11_분석을_지우면_답도_지워진다() {
        Fixture f = done("an11");
        insertAnswer(f.questionId(), f.userId(), "DONE", null, "WEAK", null);

        analysisService.delete(f.userId(), f.analysisId());

        assertThat(answerCount(f.questionId())).isZero();
    }

    // ── WP-9 나중: I6 버전·K4 꼬리 답·P10 힌트 (AC31·AC34·AC35) ──

    private static final String FEEDBACK_WITH_FOLLOW_UP =
            "{\"coveredPoints\":[1],\"missedPoints\":[],\"conceptErrors\":[],\"advice\":\"보완\","
                    + "\"review\":[],\"hint\":\"저장 순서를 떠올려 보세요\","
                    + "\"followUp\":\"중간에 실패하면 어떻게 되나요?\"}";

    private static final String FEEDBACK_WITHOUT_FOLLOW_UP =
            "{\"coveredPoints\":[1],\"missedPoints\":[],\"conceptErrors\":[],\"advice\":\"보완\","
                    + "\"review\":[]}";

    private void markFollowUp(long answerId, long parentId) {
        jdbc.update(
                "UPDATE interview_answers SET follow_up_of = ?, follow_up_question = '꼬리' WHERE id"
                        + " = ?",
                parentId,
                answerId);
    }

    @Test
    void WP9_AC31_답마다_그_질문의_만든_순_버전이_있고_꼬리_답은_따로_센다() throws Exception {
        Fixture f = done("an31");
        long a1 =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        FEEDBACK_WITH_FOLLOW_UP);
        long a2 = insertAnswer(f.questionId(), f.userId(), "FAILED", "LLM_502");
        long a3 =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "GOOD",
                        FEEDBACK_WITHOUT_FOLLOW_UP);
        long t1 =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "WEAK",
                        FEEDBACK_WITHOUT_FOLLOW_UP);
        markFollowUp(t1, a1);

        mockMvc.perform(
                        get("/api/analyses/" + f.analysisId() + "/interview")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].answers.length()").value(4))
                .andExpect(jsonPath("$.questions[0].answers[0].id").value(t1))
                .andExpect(jsonPath("$.questions[0].answers[0].version").value(1))
                .andExpect(jsonPath("$.questions[0].answers[0].followUpOf").value(a1))
                .andExpect(jsonPath("$.questions[0].answers[1].id").value(a3))
                .andExpect(jsonPath("$.questions[0].answers[1].version").value(3))
                .andExpect(jsonPath("$.questions[0].answers[1].followUpOf").value(nullValue()))
                .andExpect(jsonPath("$.questions[0].answers[2].version").value(2))
                .andExpect(jsonPath("$.questions[0].answers[3].id").value(a1))
                .andExpect(jsonPath("$.questions[0].answers[3].version").value(1));
        mockMvc.perform(
                        get("/api/interview-answers/" + a2)
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.elapsedSeconds").value(nullValue()))
                .andExpect(jsonPath("$.followUpQuestion").value(nullValue()));
    }

    @Test
    void WP9_AC34_피드백에_hint와_followUp이_있고_옛_피드백은_null이다() throws Exception {
        Fixture f = done("an34");
        long withHint =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        FEEDBACK_WITH_FOLLOW_UP);
        long old =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        FEEDBACK_WITHOUT_FOLLOW_UP);

        mockMvc.perform(
                        get("/api/interview-answers/" + withHint)
                                .header("Authorization", bearer(f.userId())))
                .andExpect(jsonPath("$.feedback.hint").value("저장 순서를 떠올려 보세요"))
                .andExpect(jsonPath("$.feedback.followUp").value("중간에 실패하면 어떻게 되나요?"));
        mockMvc.perform(
                        get("/api/interview-answers/" + old)
                                .header("Authorization", bearer(f.userId())))
                .andExpect(jsonPath("$.feedback.hint").value(nullValue()))
                .andExpect(jsonPath("$.feedback.followUp").value(nullValue()));
    }

    private static String followUpBody(Long followUpOf, Integer elapsedSeconds) {
        return "{\"answer\":\""
                + VALID_ANSWER
                + "\",\"followUpOf\":"
                + followUpOf
                + ",\"elapsedSeconds\":"
                + elapsedSeconds
                + "}";
    }

    @Test
    void WP9_AC35_꼬리_답이_있어도_질문이_지워지면_원래_답과_꼬리_답이_함께_지워진다() {
        Fixture f = done("an35d");
        long parent =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        FEEDBACK_WITH_FOLLOW_UP);
        long child =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "GOOD",
                        FEEDBACK_WITHOUT_FOLLOW_UP);
        markFollowUp(child, parent);

        // 질문이 지워지는 경로 (V54 자기 참조 FK SET NULL과 질문 FK CASCADE가 함께 돈다, 리뷰 반영).
        // #460부터 다시 만들기는 질문을 보관하고, 지우는 것은 분석 삭제(면접 행 CASCADE)뿐이다
        jdbc.update("DELETE FROM interview_questions WHERE interview_id = ?", f.interviewId());

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM interview_answers WHERE id IN (?, ?)",
                                Integer.class,
                                parent,
                                child))
                .isZero();
    }

    @Test
    void WP9_AC35_꼬리_질문에_답하면_원래_답과_꼬리_질문_글과_걸린_시간을_남기고_틀린_원래_답은_400() throws Exception {
        Fixture f = done("an35");
        Fixture other = done("an35o");
        long parent =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        FEEDBACK_WITH_FOLLOW_UP);
        long noFollowUp =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "GOOD",
                        FEEDBACK_WITHOUT_FOLLOW_UP);
        long nested =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        FEEDBACK_WITH_FOLLOW_UP);
        markFollowUp(nested, parent);
        insertQuestion(f.interviewId(), 2, fileIds(f.analysisId()).get(0), "[]");
        long q2 =
                jdbc.queryForObject(
                        "SELECT id FROM interview_questions WHERE interview_id = ? AND no = 2",
                        Long.class,
                        f.interviewId());
        long otherQuestion =
                insertAnswer(q2, f.userId(), "DONE", null, "PARTIAL", FEEDBACK_WITH_FOLLOW_UP);
        long othersAnswer =
                insertAnswer(
                        other.questionId(),
                        other.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        FEEDBACK_WITH_FOLLOW_UP);

        for (long bad :
                new long[] {noFollowUp, nested, otherQuestion, othersAnswer, 999_999_999L}) {
            submit(f.questionId(), f.userId(), followUpBody(bad, 10))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"))
                    .andExpect(jsonPath("$.details.followUpOf").isNotEmpty());
        }
        for (int bad : new int[] {-1, 3601}) {
            submit(f.questionId(), f.userId(), followUpBody(null, bad))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.details.elapsedSeconds").isNotEmpty());
        }
        assertThat(answerCount(f.questionId())).isEqualTo(3);

        submit(f.questionId(), f.userId(), followUpBody(parent, 95))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.followUpOf").value(parent))
                .andExpect(jsonPath("$.followUpQuestion").value("중간에 실패하면 어떻게 되나요?"))
                .andExpect(jsonPath("$.elapsedSeconds").value(95))
                .andExpect(jsonPath("$.version").value(2));
        long created =
                jdbc.queryForObject(
                        "SELECT MAX(id) FROM interview_answers WHERE question_id = ?",
                        Long.class,
                        f.questionId());
        assertThat(((Number) answerRow(created).get("follow_up_of")).longValue()).isEqualTo(parent);
        assertThat(answerRow(created).get("follow_up_question")).isEqualTo("중간에 실패하면 어떻게 되나요?");
        assertThat(((Number) answerRow(created).get("elapsed_seconds")).intValue()).isEqualTo(95);
        verify(feedbackGenerator, timeout(2000)).generate(created);
    }

    // ── #460 꼬리 포인트·이전 묶음 보관 ──

    @Test
    void AC35_이슈460_꼬리_답은_원래_답_피드백의_꼬리_포인트를_복사해_그것으로_채점한다() throws Exception {
        Fixture f = done("an460a");
        long parent =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        "{\"coveredPoints\":[1],\"missedPoints\":[],\"conceptErrors\":[],"
                                + "\"advice\":\"보완\",\"review\":[],"
                                + "\"followUp\":\"중간에 실패하면?\","
                                + "\"followUpKeyPoints\":[\"롤백 범위\",\"체크 예외\"]}");
        long legacy =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        FEEDBACK_WITH_FOLLOW_UP);

        submit(f.questionId(), f.userId(), followUpBody(parent, null))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.followUpKeyPoints[0]").value("롤백 범위"))
                .andExpect(jsonPath("$.followUpKeyPoints.length()").value(2));
        jdbc.update(
                "UPDATE interview_answers SET status = 'DONE' WHERE question_id = ? AND status ="
                        + " 'PENDING'",
                f.questionId());
        // 꼬리 포인트가 없는 옛 피드백의 꼬리 답은 빈 목록 (포인트 없이 등급만)
        submit(f.questionId(), f.userId(), followUpBody(legacy, null))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.followUpKeyPoints.length()").value(0));
        // 원래 답은 null
        mockMvc.perform(
                        get("/api/interview-answers/" + parent)
                                .header("Authorization", bearer(f.userId())))
                .andExpect(jsonPath("$.followUpKeyPoints").value(nullValue()));
    }

    @Test
    void AC6_이슈460_다시_만들기가_실패해도_이전_질문과_답이_보이고_성공하면_지난_묶음으로_볼_수_있다() throws Exception {
        Fixture f = done("an460b");
        long answer =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "GOOD",
                        FEEDBACK_WITHOUT_FOLLOW_UP);
        long failedAnswer = insertAnswer(f.questionId(), f.userId(), "FAILED", "LLM_503");
        jdbc.update(
                "UPDATE analysis_interviews SET status = 'PENDING' WHERE id = ?", f.interviewId());

        // 다시 만드는 중에도 이전 묶음이 보인다
        mockMvc.perform(
                        get("/api/analyses/" + f.analysisId() + "/interview")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.questions[0].answers[1].id").value(answer));

        interviewSaveService.markFailed(
                f.interviewId(), com.vibenote.common.exception.ErrorCode.LLM_502);
        mockMvc.perform(
                        get("/api/analyses/" + f.analysisId() + "/interview")
                                .header("Authorization", bearer(f.userId())))
                // #473: 이전 묶음이 있으면 DONE으로 돌아오고 실패는 errorCode로만 알린다
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.errorCode").value("LLM_502"))
                .andExpect(jsonPath("$.questions[0].id").value(f.questionId()))
                .andExpect(jsonPath("$.questions[0].answers[1].id").value(answer))
                .andExpect(jsonPath("$.answeredQuestionCount").value(1))
                .andExpect(jsonPath("$.archivedSetCount").value(0));
        // 답 받기는 AC7_이슈473_면접이_FAILED여도_지금_묶음_질문에는_답할_수_있다 (DONE이면 원래 받는다)

        // 다시 만들기 성공: 이전 묶음은 보관하고 지난 묶음 API로 답까지 본다
        jdbc.update(
                "UPDATE analysis_interviews SET status = 'PENDING' WHERE id = ?", f.interviewId());
        interviewSaveService.complete(
                f.interviewId(),
                List.of(
                        new GeneratedQuestion(
                                1,
                                InterviewCategory.STRUCTURE,
                                "새 질문",
                                List.of("새 포인트"),
                                List.of(),
                                List.of())),
                List.of());
        mockMvc.perform(
                        get("/api/analyses/" + f.analysisId() + "/interview")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.questions.length()").value(1))
                .andExpect(jsonPath("$.questions[0].question").value("새 질문"))
                .andExpect(jsonPath("$.questions[0].answers.length()").value(0))
                .andExpect(jsonPath("$.answeredQuestionCount").value(0))
                .andExpect(jsonPath("$.archivedSetCount").value(1));
        mockMvc.perform(
                        get("/api/analyses/" + f.analysisId() + "/interview/archives")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].generation").value(1))
                .andExpect(jsonPath("$[0].archivedAt").isNotEmpty())
                .andExpect(jsonPath("$[0].questions[0].id").value(f.questionId()))
                .andExpect(jsonPath("$[0].questions[0].answers.length()").value(2));

        // 보관한 묶음 질문에는 답할 수 없고, 그 묶음의 실패한 답도 다시 시도할 수 없다
        submit(f.questionId(), f.userId(), body(VALID_ANSWER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INTERVIEW_404"));
        mockMvc.perform(
                        post("/api/interview-answers/" + failedAnswer + "/retry")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INTERVIEW_404"));

        // 한 번 더 성공하면 묶음 3이 지금 묶음이고 지난 묶음은 최근 것(2) 먼저
        jdbc.update(
                "UPDATE analysis_interviews SET status = 'PENDING' WHERE id = ?", f.interviewId());
        interviewSaveService.complete(
                f.interviewId(),
                List.of(
                        new GeneratedQuestion(
                                1,
                                InterviewCategory.STRUCTURE,
                                "세 번째 질문",
                                List.of("포인트"),
                                List.of(),
                                List.of())),
                List.of());
        mockMvc.perform(
                        get("/api/analyses/" + f.analysisId() + "/interview")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(jsonPath("$.questions[0].question").value("세 번째 질문"))
                .andExpect(jsonPath("$.archivedSetCount").value(2));
        mockMvc.perform(
                        get("/api/analyses/" + f.analysisId() + "/interview/archives")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].generation").value(2))
                .andExpect(jsonPath("$[0].questions[0].question").value("새 질문"))
                .andExpect(jsonPath("$[1].generation").value(1))
                .andExpect(jsonPath("$[1].questions[0].answers.length()").value(2));
    }

    @Test
    void AC6_이슈460_지난_묶음은_남의_분석이면_404이고_면접이_없으면_빈_배열이다() throws Exception {
        Fixture f = done("an460c");
        long other = createUser("an460d");
        mockMvc.perform(
                        get("/api/analyses/" + f.analysisId() + "/interview/archives")
                                .header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        long empty = analysis(other, "DONE", "JUNIOR");
        mockMvc.perform(
                        get("/api/analyses/" + empty + "/interview/archives")
                                .header("Authorization", bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void AU1_AC45_저장한_꼬리_질문에_답하면_그_꼬리_질문_글과_포인트로_채점하고_번호를_돌려준다() throws Exception {
        Fixture f = done("au1ac45");
        jdbc.update(
                "UPDATE interview_questions SET follow_ups = ? WHERE id = ?",
                objectMapper.writeValueAsString(
                        List.of(
                                java.util.Map.of(
                                        "question", "왜 그렇게 했나요?",
                                        "intent", "WHY",
                                        "keyPoints", List.of("이유")),
                                java.util.Map.of(
                                        "question", "다른 방법은 검토했나요?",
                                        "intent", "ALTERNATIVE",
                                        "keyPoints", List.of("대안", "고르지 않은 이유")))),
                f.questionId());

        submit(f.questionId(), f.userId(), "{\"answer\":\"" + VALID_ANSWER + "\",\"followUpNo\":2}")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.followUpNo").value(2))
                .andExpect(jsonPath("$.followUpOf").value(nullValue()))
                .andExpect(jsonPath("$.followUpQuestion").value("다른 방법은 검토했나요?"))
                .andExpect(jsonPath("$.followUpKeyPoints[1]").value("고르지 않은 이유"))
                .andExpect(jsonPath("$.version").value(1));

        // 없는 번호·원래 답과 함께 보내면 400
        jdbc.update("DELETE FROM interview_answers WHERE question_id = ?", f.questionId());
        submit(f.questionId(), f.userId(), "{\"answer\":\"" + VALID_ANSWER + "\",\"followUpNo\":3}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.followUpNo").isNotEmpty());
        submit(
                        f.questionId(),
                        f.userId(),
                        "{\"answer\":\"" + VALID_ANSWER + "\",\"followUpNo\":1,\"followUpOf\":1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.followUpNo").isNotEmpty());

        // 면접 조회에 유형(옛 행은 범주 매핑)과 꼬리 질문이 실린다
        mockMvc.perform(
                        get("/api/analyses/" + f.analysisId() + "/interview")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(jsonPath("$.questions[0].type").isNotEmpty())
                .andExpect(jsonPath("$.questions[0].followUps.length()").value(2))
                .andExpect(jsonPath("$.questions[0].followUps[0].intent").value("WHY"));
    }

    private static String voiceBody(String source, String delivery) {
        return "{\"answer\":\""
                + VALID_ANSWER
                + "\""
                + (source == null ? "" : ",\"source\":\"" + source + "\"")
                + (delivery == null ? "" : ",\"delivery\":" + delivery)
                + "}";
    }

    @Test
    void FR1e_AC60_AC61_음성_답은_source_VOICE와_전달력을_저장해_돌려주고_빠지면_TEXT다() throws Exception {
        Fixture f = done("vo1");
        submit(
                        f.questionId(),
                        f.userId(),
                        voiceBody(
                                "VOICE",
                                "{\"syllablesPerMinute\":310,\"longPauses\":1,\"fillers\":null}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.source").value("VOICE"))
                .andExpect(jsonPath("$.delivery.syllablesPerMinute").value(310))
                .andExpect(jsonPath("$.delivery.longPauses").value(1))
                .andExpect(jsonPath("$.delivery.fillers").value(nullValue()))
                .andExpect(jsonPath("$.claims").value(nullValue()))
                .andExpect(jsonPath("$.rubric").value(nullValue()));
        Map<String, Object> row =
                jdbc.queryForMap(
                        "SELECT source, delivery FROM interview_answers WHERE question_id = ?",
                        f.questionId());
        assertThat(row.get("source")).isEqualTo("VOICE");
        assertThat((String) row.get("delivery")).contains("\"syllablesPerMinute\": 310");

        Fixture g = done("vo2");
        submit(g.questionId(), g.userId(), body(VALID_ANSWER))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.source").value("TEXT"))
                .andExpect(jsonPath("$.delivery").value(nullValue()));
    }

    @Test
    void FR1e_AC61_글_답의_전달력_범위_밖_값_모르는_source는_400이고_답을_만들지_않는다() throws Exception {
        Fixture f = done("vo3");
        submit(f.questionId(), f.userId(), voiceBody("TEXT", "{\"fillers\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.delivery").isNotEmpty());
        submit(f.questionId(), f.userId(), voiceBody(null, "{\"fillers\":1}"))
                .andExpect(status().isBadRequest());
        submit(f.questionId(), f.userId(), voiceBody("VOICE", "{\"syllablesPerMinute\":1001}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.delivery").isNotEmpty());
        submit(f.questionId(), f.userId(), voiceBody("VOICE", "{\"longPauses\":-1}"))
                .andExpect(status().isBadRequest());
        submit(f.questionId(), f.userId(), voiceBody("AUDIO", null))
                .andExpect(status().isBadRequest());
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM interview_answers WHERE question_id = ?",
                                Integer.class,
                                f.questionId()))
                .isZero();
    }

    @Test
    void FR1e_AC54_AC56_AC57_DONE_답에_주장_판정_항목_점수_꼬리_질문_근거가_보이고_PENDING이면_null이다() throws Exception {
        Fixture f = done("vo4");
        long fileId = fileIds(f.analysisId()).get(0);
        long done =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        "{\"coveredPoints\":[1],\"missedPoints\":[],\"conceptErrors\":[],\"advice\":\"좋아요\",\"review\":[],\"followUp\":\"20번째"
                            + " 줄에서 예외가 나면요?\","
                            + "\"followUpKeyPoints\":[],\"followUpEvidence\":{\"fileId\":"
                                + fileId
                                + ",\"path\":\"src/A.java\",\"startLine\":20,\"endLine\":24}}");
        jdbc.update(
                "UPDATE interview_answers SET claims = ?, rubric = ? WHERE id = ?",
                "[{\"text\":\"서비스가 검사한다\",\"verdict\":\"SUPPORTED\",\"evidence\":{\"fileId\":"
                        + fileId
                        + ",\"path\":\"src/A.java\",\"startLine\":20,\"endLine\":24},\"reason\":\"있어요\"},{\"text\":\"캐시를"
                        + " 쓴다\",\"verdict\":\"NOT_FOUND\",\"evidence\":null,\"reason\":\"못"
                        + " 찾았어요\"}]",
                "{\"evidence\":3.8,\"why\":3,\"tradeoff\":2,\"delivery\":null,\"total\":59,"
                        + "\"whyTip\":\"왜\",\"tradeoffTip\":\"비교\"}",
                done);

        mockMvc.perform(
                        get("/api/interview-answers/" + done)
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("TEXT"))
                .andExpect(jsonPath("$.claims.length()").value(2))
                .andExpect(jsonPath("$.claims[0].verdict").value("SUPPORTED"))
                .andExpect(jsonPath("$.claims[0].evidence.path").value("src/A.java"))
                .andExpect(jsonPath("$.claims[0].evidence.startLine").value(20))
                .andExpect(jsonPath("$.claims[1].verdict").value("NOT_FOUND"))
                .andExpect(jsonPath("$.claims[1].evidence").value(nullValue()))
                .andExpect(jsonPath("$.rubric.evidence").value(3.8))
                .andExpect(jsonPath("$.rubric.total").value(59))
                .andExpect(jsonPath("$.rubric.delivery").value(nullValue()))
                .andExpect(jsonPath("$.feedback.followUp").value("20번째 줄에서 예외가 나면요?"))
                .andExpect(jsonPath("$.feedback.followUpEvidence.fileId").value(fileId))
                .andExpect(jsonPath("$.feedback.followUpEvidence.endLine").value(24));

        Fixture g = done("vo5");
        long pending = insertAnswer(g.questionId(), g.userId(), "PENDING", null);
        mockMvc.perform(
                        get("/api/interview-answers/" + pending)
                                .header("Authorization", bearer(g.userId())))
                .andExpect(jsonPath("$.claims").value(nullValue()))
                .andExpect(jsonPath("$.rubric").value(nullValue()))
                .andExpect(jsonPath("$.source").value("TEXT"));
    }

    @Test
    void FR1e_AC57_코드에서_나온_꼬리_질문에_followUpOf로_바로_답하면_202이고_포인트_없이_등급만_매긴다() throws Exception {
        Fixture f = done("vo6");
        long fileId = fileIds(f.analysisId()).get(0);
        long parent =
                insertAnswer(
                        f.questionId(),
                        f.userId(),
                        "DONE",
                        null,
                        "PARTIAL",
                        "{\"coveredPoints\":[1],\"missedPoints\":[],\"conceptErrors\":[],\"advice\":\"좋아요\",\"review\":[],\"followUp\":\"5번째"
                            + " 줄 예외는 어떤 응답이 되나요?\","
                            + "\"followUpKeyPoints\":[],\"followUpEvidence\":{\"fileId\":"
                                + fileId
                                + ",\"path\":\"src/A.java\",\"startLine\":5,\"endLine\":5}}");

        submit(f.questionId(), f.userId(), followUpBody(parent, null))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.followUpOf").value(parent))
                .andExpect(jsonPath("$.followUpQuestion").value("5번째 줄 예외는 어떤 응답이 되나요?"))
                .andExpect(jsonPath("$.followUpKeyPoints.length()").value(0));
    }
}
