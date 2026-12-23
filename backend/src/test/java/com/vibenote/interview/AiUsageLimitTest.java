package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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

/**
 * F-28a AC1~AC5: 오늘 AI 사용량 API와 면접 답 피드백 하루 한도. 시연 계정(exempt) 회원 ID는 {@code IntegrationTestBase}
 * 설정({@code ai-limits.exempt-user-ids})에 있다 (WP-2 AC16). 생성기는 가짜로 둔다 ({@link
 * InterviewAnswerControllerTest}와 같은 컨텍스트).
 */
class AiUsageLimitTest extends InterviewAnswerTestSupport {

    static final String USAGE_URL = "/api/users/me/ai-usage";
    static final String LIMIT_MESSAGE = "오늘 면접 답 피드백 횟수(10회)를 모두 썼습니다. 내일 다시 받을 수 있어요.";

    @MockitoBean InterviewFeedbackGenerator feedbackGenerator;
    @MockitoBean InterviewGenerator interviewGenerator;

    @Autowired InterviewAnswerService answerService;
    @Autowired com.vibenote.analysis.AnalysisService analysisService;

    private ResultActions submit(long questionId, long userId) throws Exception {
        return mockMvc.perform(
                post("/api/interview-questions/" + questionId + "/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"" + VALID_ANSWER + "\"}")
                        .header("Authorization", bearer(userId)));
    }

    private ResultActions usage(long userId) throws Exception {
        return mockMvc.perform(get(USAGE_URL).header("Authorization", bearer(userId)));
    }

    private static LocalDateTime yesterdayLastSecond() {
        return LocalDate.now(KST).atStartOfDay().minusSeconds(1);
    }

    private void answers(Fixture f, String status, int count) {
        for (int i = 0; i < count; i++) {
            insertAnswer(
                    f.questionId(), f.userId(), status, status.equals("FAILED") ? "LLM_503" : null);
        }
    }

    private void answersYesterday(Fixture f, int count) {
        for (int i = 0; i < count; i++) {
            long id = insertAnswer(f.questionId(), f.userId(), "DONE", null);
            jdbc.update(
                    "UPDATE interview_answers SET created_at = ?, requested_at = ? WHERE id = ?",
                    yesterdayLastSecond(),
                    yesterdayLastSecond(),
                    id);
            jdbc.update(
                    "UPDATE interview_feedback_usages SET requested_at = ? WHERE answer_id = ?",
                    yesterdayLastSecond(),
                    id);
        }
    }

    private long analysisAt(long userId, String status, LocalDateTime createdAt, boolean deleted) {
        long id = analysis(userId, status, "JUNIOR");
        jdbc.update(
                "UPDATE analyses SET created_at = ?, deleted_at = ? WHERE id = ?",
                createdAt,
                deleted ? LocalDateTime.now(KST).withNano(0) : null,
                id);
        return id;
    }

    /** 같은 회원의 두 번째 DONE 분석·DONE 면접·질문 하나. */
    private long secondQuestion(long userId) {
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "DONE", 0, null);
        insertQuestion(interviewId, 1, fileIds(analysisId).get(0), "[]");
        return jdbc.queryForObject(
                "SELECT id FROM interview_questions WHERE interview_id = ?",
                Long.class,
                interviewId);
    }

    // ───────────── AC1 ─────────────

    @Test
    void AC1_오늘_사용량을_기능별로_FAILED는_빼고_soft_delete는_넣어_돌려준다() throws Exception {
        Fixture f = done("u1"); // 오늘 DONE 분석 1
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        analysisAt(f.userId(), "EXPLAINING", now, false); // 2
        analysisAt(f.userId(), "FAILED", now, false); // 세지 않음
        analysisAt(f.userId(), "DONE", now, true); // 3 (삭제해도 센다)
        for (int i = 0; i < 3; i++) {
            analysisAt(f.userId(), "DONE", yesterdayLastSecond(), false); // 어제
        }
        answers(f, "DONE", 2);
        answers(f, "FAILED", 1);
        answers(f, "PENDING", 1);
        answersYesterday(f, 5);

        usage(f.userId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(LocalDate.now(KST).toString()))
                .andExpect(
                        jsonPath("$.resetsAt")
                                .value(LocalDate.now(KST).plusDays(1) + "T00:00:00+09:00"))
                // F-28b AC9: 세 번째에 FILE_EXPLANATION (이 회원은 0회), WP-4 AC3: 네 번째에 RECOMMENDATION
                // WP-9 AC8: COVER_LETTER (이 회원은 0회), WP-7b AC33: 네 번째에 SELF_EXPLANATION이 끼어 하나씩 밀린다
                // WP-11 AC25: 일곱 번째에 QA (이 회원은 0회), #458: 맨 뒤에 FLOW
                .andExpect(jsonPath("$.items.length()").value(9))
                // FR-1e AC62: 받아쓰기 하루 한도가 마지막 종류로 붙는다
                .andExpect(jsonPath("$.items[8].kind").value("SPEECH"))
                .andExpect(jsonPath("$.items[8].limit").value(20))
                .andExpect(jsonPath("$.items[8].used").value(0))
                .andExpect(jsonPath("$.items[7].kind").value("FLOW"))
                .andExpect(jsonPath("$.items[7].limit").value(20))
                .andExpect(jsonPath("$.items[6].kind").value("QA"))
                .andExpect(jsonPath("$.items[6].limit").value(20))
                .andExpect(jsonPath("$.items[6].used").value(0))
                .andExpect(jsonPath("$.items[3].kind").value("SELF_EXPLANATION"))
                .andExpect(jsonPath("$.items[3].limit").value(20))
                .andExpect(jsonPath("$.items[3].used").value(0))
                .andExpect(jsonPath("$.items[4].kind").value("RECOMMENDATION"))
                .andExpect(jsonPath("$.items[5].kind").value("COVER_LETTER"))
                .andExpect(jsonPath("$.items[5].limit").value(5))
                .andExpect(jsonPath("$.items[5].used").value(0))
                .andExpect(jsonPath("$.items[2].kind").value("FILE_EXPLANATION"))
                .andExpect(jsonPath("$.items[2].used").value(0))
                .andExpect(jsonPath("$.items[0].kind").value("ANALYSIS"))
                .andExpect(jsonPath("$.items[0].limit").value(5))
                .andExpect(jsonPath("$.items[0].used").value(3))
                .andExpect(jsonPath("$.items[0].remaining").value(2))
                .andExpect(jsonPath("$.items[1].kind").value("INTERVIEW_FEEDBACK"))
                .andExpect(jsonPath("$.items[1].limit").value(10))
                .andExpect(jsonPath("$.items[1].used").value(3))
                .andExpect(jsonPath("$.items[1].remaining").value(7));
    }

    @Test
    void AC1_한도보다_많이_썼어도_남은_횟수는_0이고_토큰이_없으면_401() throws Exception {
        Fixture f = done("u1b");
        answers(f, "DONE", 12);
        usage(f.userId())
                .andExpect(jsonPath("$.exempt").value(false))
                .andExpect(jsonPath("$.items[1].used").value(12))
                .andExpect(jsonPath("$.items[1].remaining").value(0));

        mockMvc.perform(get(USAGE_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    // ───────────── AC2 ─────────────

    @Test
    void AC2_시연_계정은_종류별_한도가_100이다() throws Exception {
        long demo = exemptUser();
        usage(demo)
                // AU-1 AC59: 면제 계정이면 exempt=true (화면이 사용량 절을 숨긴다)
                .andExpect(jsonPath("$.exempt").value(true))
                .andExpect(jsonPath("$.items[0].limit").value(100))
                .andExpect(jsonPath("$.items[1].limit").value(100))
                .andExpect(jsonPath("$.items[1].remaining").value(100));
    }

    @Test
    void AC2_시연_계정은_면접_피드백_11번째도_202다() throws Exception {
        long demo = exemptUser();
        long analysisId = analysis(demo, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "DONE", 0, null);
        insertQuestion(interviewId, 1, fileIds(analysisId).get(0), "[]");
        long questionId =
                jdbc.queryForObject(
                        "SELECT id FROM interview_questions WHERE interview_id = ?",
                        Long.class,
                        interviewId);
        for (int i = 0; i < 10; i++) {
            insertAnswer(questionId, demo, "DONE", null);
        }
        submit(questionId, demo).andExpect(status().isAccepted());
    }

    // ───────────── AC3 ─────────────

    @Test
    void AC3_오늘_FAILED가_아닌_답이_10개면_429_INTERVIEW_002이고_행과_LLM이_없다() throws Exception {
        Fixture f = done("u3");
        answers(f, "DONE", 9);
        answers(f, "FAILED", 1);
        long pendingElsewhere = secondQuestion(f.userId());
        insertAnswer(pendingElsewhere, f.userId(), "PENDING", null); // 10번째 (PENDING도 센다)

        submit(f.questionId(), f.userId())
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("INTERVIEW_002"))
                .andExpect(jsonPath("$.message").value(LIMIT_MESSAGE));
        assertThat(answerCount(f.questionId())).isEqualTo(10);
        answerIdsOf(f.userId()).forEach(id -> verify(feedbackGenerator, never()).generate(id));
    }

    @Test
    void AC3_FAILED와_어제_답은_세지_않는다() throws Exception {
        Fixture f = done("u3b");
        answers(f, "DONE", 9);
        answers(f, "FAILED", 3);
        answersYesterday(f, 10);

        submit(f.questionId(), f.userId()).andExpect(status().isAccepted());
        verify(feedbackGenerator, timeout(2000)).generate(anyLong());
    }

    @Test
    void AC3_면접이_DONE이_아니면_한도보다_409가_먼저다() throws Exception {
        Fixture f = done("u3c");
        answers(f, "DONE", 10);
        jdbc.update(
                "UPDATE analysis_interviews SET status = 'PENDING' WHERE id = ?", f.interviewId());

        submit(f.questionId(), f.userId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INTERVIEW_001"));
    }

    // ───────────── AC4 ─────────────

    @Test
    void AC4_다시_시도도_한도를_확인하고_넘으면_FAILED_그대로다() throws Exception {
        Fixture f = done("u4");
        long failed = insertAnswer(f.questionId(), f.userId(), "FAILED", "LLM_503");
        answers(f, "DONE", 10);

        mockMvc.perform(
                        post("/api/interview-answers/" + failed + "/retry")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("INTERVIEW_002"));
        assertThat(answerRow(failed).get("status")).isEqualTo("FAILED");
        assertThat(answerRow(failed).get("error_code")).isEqualTo("LLM_503");
        answerIdsOf(f.userId()).forEach(id -> verify(feedbackGenerator, never()).generate(id));
    }

    @Test
    void AC4_한도_안이면_다시_시도는_202다() throws Exception {
        Fixture f = done("u4b");
        long failed = insertAnswer(f.questionId(), f.userId(), "FAILED", "LLM_503");
        answers(f, "DONE", 9);

        mockMvc.perform(
                        post("/api/interview-answers/" + failed + "/retry")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isAccepted());
        verify(feedbackGenerator, timeout(2000)).generate(failed);
    }

    @Test
    void AC4_어제_실패한_답을_오늘_다시_시도하면_오늘_사용량에_들어간다() throws Exception {
        Fixture f = done("u4c");
        answers(f, "DONE", 9);
        long[] failed = new long[2];
        for (int i = 0; i < failed.length; i++) {
            failed[i] = insertAnswer(f.questionId(), f.userId(), "FAILED", "LLM_503");
            jdbc.update(
                    "UPDATE interview_answers SET created_at = ?, requested_at = ? WHERE id = ?",
                    yesterdayLastSecond(),
                    yesterdayLastSecond(),
                    failed[i]);
        }

        mockMvc.perform(
                        post("/api/interview-answers/" + failed[0] + "/retry")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isAccepted());
        usage(f.userId()).andExpect(jsonPath("$.items[1].used").value(10));
        // 첫 다시 시도가 피드백을 만드는 중이면 같은 질문의 두 번째는 409라, 끝난 것으로 둔다
        jdbc.update("UPDATE interview_answers SET status = 'DONE' WHERE id = ?", failed[0]);

        mockMvc.perform(
                        post("/api/interview-answers/" + failed[1] + "/retry")
                                .header("Authorization", bearer(f.userId())))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("INTERVIEW_002"));
    }

    // ───────────── AC5 ─────────────

    @Test
    void AC5_같은_회원이_다른_분석에_동시에_보내면_한도_안에서_하나만_202다() throws Exception {
        Fixture f = done("u5");
        answers(f, "DONE", 9);
        long other = secondQuestion(f.userId());
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<String>> results =
                    List.of(
                            pool.submit(call(start, f.userId(), f.questionId())),
                            pool.submit(call(start, f.userId(), other)));
            start.countDown();
            List<String> codes = List.of(results.get(0).get(), results.get(1).get());
            assertThat(codes).containsExactlyInAnyOrder("OK", "INTERVIEW_002");
        } finally {
            pool.shutdown();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
        verify(feedbackGenerator, timeout(2000).times(1)).generate(anyLong());
    }

    private Callable<String> call(CountDownLatch start, long userId, long questionId) {
        return () -> {
            start.await();
            try {
                answerService.submit(userId, questionId, VALID_ANSWER);
                return "OK";
            } catch (BusinessException e) {
                return e.getErrorCode().name();
            }
        };
    }

    // ───────────── WP-2 AC16 (R17): 면제는 회원 ID로만 ─────────────

    @Test
    void WP2_AC16_설정한_회원_ID만_면제되고_옛_시연_이메일로_가입한_다른_회원은_면제되지_않는다() throws Exception {
        long other =
                userService.signup(
                        new SignupRequest(
                                "f28aexempt@f05a.test", "vibe1234", "f28aother", "JUNIOR"));
        usage(other)
                .andExpect(jsonPath("$.items[0].limit").value(5))
                .andExpect(jsonPath("$.items[1].limit").value(10));
        jdbc.update("DELETE FROM users WHERE id = ?", other);
    }

    @Test
    void WP2_AC16_숫자가_아닌_회원_ID가_섞이면_기동하지_않는다() {
        new org.springframework.boot.test.context.runner.ApplicationContextRunner()
                .withUserConfiguration(ExemptIdsConfig.class)
                .withPropertyValues("ai-limits.exempt-user-ids=3,seven")
                .run(ctx -> org.assertj.core.api.Assertions.assertThat(ctx).hasFailed());
        new org.springframework.boot.test.context.runner.ApplicationContextRunner()
                .withUserConfiguration(ExemptIdsConfig.class)
                .withPropertyValues("ai-limits.exempt-user-ids=3,7")
                .run(
                        ctx ->
                                org.assertj.core.api.Assertions.assertThat(
                                                ctx.getBean(
                                                                com.vibenote.analysis.usage
                                                                        .AiLimitProperties.class)
                                                        .exemptUserIds())
                                        .containsExactly(3L, 7L));
        new org.springframework.boot.test.context.runner.ApplicationContextRunner()
                .withUserConfiguration(ExemptIdsConfig.class)
                .withPropertyValues("ai-limits.exempt-user-ids=")
                .run(
                        ctx ->
                                org.assertj.core.api.Assertions.assertThat(
                                                ctx.getBean(
                                                                com.vibenote.analysis.usage
                                                                        .AiLimitProperties.class)
                                                        .exemptUserIds())
                                        .isEmpty());
    }

    @org.springframework.boot.context.properties.EnableConfigurationProperties(
            com.vibenote.analysis.usage.AiLimitProperties.class)
    static class ExemptIdsConfig {}

    /** 가입한 회원의 id를 시연 계정 ID({@code EXEMPT_USER_IDS[2]})로 바꾼다. */
    private long exemptUser() {
        long id =
                userService.signup(
                        new SignupRequest(
                                "f28aexempt@i1a.test", "vibe1234", "f28aexempt", "JUNIOR"));
        jdbc.update("UPDATE users SET id = ? WHERE id = ?", EXEMPT_USER_IDS[2], id);
        return EXEMPT_USER_IDS[2];
    }

    @Test
    void 리뷰13_답이_달린_분석을_지워도_오늘_쓴_횟수는_되살아나지_않는다() throws Exception {
        Fixture f = done("rv13");
        long other = secondQuestion(f.userId());
        answers(f, "DONE", 10);

        analysisService.delete(f.userId(), f.analysisId());

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM interview_answers WHERE user_id = ?",
                                Integer.class,
                                f.userId()))
                .isZero();
        submit(other, f.userId())
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("INTERVIEW_002"));
    }
}
