package com.vibenote.coverletter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vibenote.interview.InterviewFeedbackGenerator;
import com.vibenote.interview.InterviewMapper;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.BDDMockito;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * FR-1f AC67·AC68: 자소서 → 면접 질문, 자소서 질문 답의 {@code consistency}. LLM은 Mock fixture를 그대로 쓰고 프롬프트를 보려고
 * 감싸기만 한다 (단계별 응답을 바꿀 때만 가짜 응답).
 *
 * <p>Mock fixture의 자소서 판정: 1번 문장 확인됨, 2번 일부, 3번 코드와 무관. 자소서 글은 팀이 쓴 것이다 (eval 데이터 금지).
 */
class CoverLetterInterviewTest extends CoverLetterTestSupport {

    static final String CONTROLLER_PATH = "src/main/java/todo/web/TodoController.java";

    static final String MATCH_PARTIAL =
            "{\"verdicts\":[],\"why\":{\"score\":3,\"tip\":\"왜\"},\"tradeoff\":{\"score\":2,\"tip\":\"비교\"},"
                + "\"followUp\":{\"question\":\"\",\"fileId\":null,\"startLine\":null,\"endLine\":null},"
                + "\"consistency\":\"PARTIAL\"}";

    static final String PLAIN_QUESTION =
            "INSERT INTO interview_questions (interview_id, generation, no, category, question,"
                    + " key_points, evidence, concept_ids) VALUES (?, 1, 1, 'FLOW', '묶음 질문',"
                    + " '[\"포인트\"]', '[]', '[]')";

    @Autowired InterviewFeedbackGenerator feedbackGenerator;
    @Autowired InterviewMapper interviewMapper;

    @MockitoSpyBean LlmClient llmClient;

    private ResultActions requestQuestions(long userId, long checkId) throws Exception {
        return mockMvc.perform(
                post("/api/cover-letters/" + checkId + "/interview-questions")
                        .header("Authorization", bearer(userId)));
    }

    private ResultActions getCheck(long userId, long checkId) throws Exception {
        return mockMvc.perform(
                get("/api/cover-letters/" + checkId).header("Authorization", bearer(userId)));
    }

    private ResultActions getInterview(long userId, long analysisId) throws Exception {
        return mockMvc.perform(
                get("/api/analyses/" + analysisId + "/interview")
                        .header("Authorization", bearer(userId)));
    }

    /** 자소서를 보내 코드 근거 확인을 끝낸다 (Mock LLM). */
    private long doneCheck(long userId, long analysisId, boolean saveOriginal) throws Exception {
        String json =
                mockMvc.perform(
                                post("/api/analyses/" + analysisId + "/cover-letters")
                                        .header("Authorization", bearer(userId))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(body("CHECK", TEXT, saveOriginal, true)))
                        .andExpect(status().isAccepted())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        long checkId = ((Number) JsonPath.read(json, "$.id")).longValue();
        assertThat(awaitDone(checkId).get("status")).isEqualTo("DONE");
        return checkId;
    }

    /** 질문까지 만든 자소서. */
    private long checkWithQuestions(long userId, long analysisId, boolean saveOriginal)
            throws Exception {
        long checkId = doneCheck(userId, analysisId, saveOriginal);
        requestQuestions(userId, checkId).andExpect(status().isAccepted());
        assertThat(awaitQuestions(checkId)).isEqualTo("DONE");
        return checkId;
    }

    /** 질문 만들기가 끝날 때까지 기다린다 (최대 15초). */
    private String awaitQuestions(long checkId) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (System.nanoTime() < deadline) {
            Object status = row(checkId).get("question_status");
            if (!"PENDING".equals(status)) {
                return (String) status;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("자소서 " + checkId + "의 면접 질문이 15초 안에 끝나지 않음");
    }

    private List<LlmRequest> requests(LlmStage stage) {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(0)).complete(captor.capture());
        return captor.getAllValues().stream().filter(r -> r.stage() == stage).toList();
    }

    /** 그 단계만 가짜 응답을 주고 나머지는 Mock LLM 그대로. */
    private void stub(LlmStage stage, String content) {
        Mockito.doAnswer(
                        inv -> {
                            LlmRequest r = inv.getArgument(0);
                            return r.stage() == stage
                                    ? new LlmResponse(content, "fake", 1, 1)
                                    : inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(any());
    }

    private List<Long> questionIds(long checkId) {
        return jdbc.queryForList(
                "SELECT id FROM interview_questions WHERE cover_letter_id = ? ORDER BY no",
                Long.class,
                checkId);
    }

    private long interviewId(long analysisId) {
        return jdbc.queryForObject(
                "SELECT id FROM analysis_interviews WHERE analysis_id = ?", Long.class, analysisId);
    }

    private long insertAnswer(long questionId, long userId) {
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        jdbc.update(
                "INSERT INTO interview_answers (question_id, user_id, answer, status, requested_at,"
                        + " created_at, updated_at) VALUES (?, ?, ?, 'PENDING', ?, ?, ?)",
                questionId,
                userId,
                "컨트롤러가 등록 요청을 받아 서비스로 넘기고, 서비스가 트랜잭션 안에서 매퍼로 저장하도록 직접 만들었습니다.",
                now,
                now,
                now);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM interview_answers WHERE question_id = ?",
                Long.class,
                questionId);
    }

    @Test
    void AC67_코드_근거_확인을_끝낸_자소서로_질문_3개를_만들어_면접_목록에_자소서_표시로_넣는다() throws Exception {
        long userId = createUser("q1");
        long analysisId = analysis(userId, "DONE");
        long checkId = doneCheck(userId, analysisId, true);

        requestQuestions(userId, checkId)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value(checkId))
                .andExpect(jsonPath("$.questionStatus").value("PENDING"));
        assertThat(awaitQuestions(checkId)).isEqualTo("DONE");

        // 강조 문장만(코드와 무관한 3번 제외), 원문 문장과 라벨·근거 위치만 보내고 코드 원문은 보내지 않는다
        List<LlmRequest> sent = requests(LlmStage.COVER_LETTER_QUESTION);
        assertThat(sent).hasSize(1);
        assertThat(sent.get(0).userId()).isEqualTo(userId);
        assertThat(sent.get(0).analysisId()).isEqualTo(analysisId);
        assertThat(sent.get(0).prompt())
                .contains("<<<SENTENCE 1 label=CONFIRMED>>>\n저는 할 일 앱에서 등록 API를 직접 만들었습니다.")
                .contains("<<<SENTENCE 2 label=PARTIAL>>>")
                .contains("근거 위치: " + CONTROLLER_PATH + ":1-3")
                .doesNotContain("코드 리뷰를 하며")
                .doesNotContain("@RestController")
                .doesNotContain("{{");

        getCheck(userId, checkId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questionStatus").value("DONE"));
        // 면접 질문 묶음을 만든 적이 없어도(NONE) 자소서 질문은 목록에 나온다
        getInterview(userId, analysisId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NONE"))
                .andExpect(jsonPath("$.questions", hasSize(3)))
                .andExpect(jsonPath("$.questions[*].coverLetterId", everyItem(is((int) checkId))))
                .andExpect(jsonPath("$.questions[*].coverLetterSentenceNo", contains(1, 1, 2)))
                .andExpect(jsonPath("$.questions[*].category", everyItem(is("TECH_CHOICE"))))
                .andExpect(jsonPath("$.questions[0].flowUnitId").value(nullValue()))
                .andExpect(jsonPath("$.questions[0].keyPoints", hasSize(2)))
                .andExpect(jsonPath("$.questions[0].evidence[0].path").value(CONTROLLER_PATH))
                .andExpect(jsonPath("$.questions[0].answers", hasSize(0)));

        // 검증 하나에 한 번만 만든다
        requestQuestions(userId, checkId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COVER_LETTER_409"))
                .andExpect(jsonPath("$.message").value(CoverLetterQuestionService.ALREADY_MESSAGE));
        assertThat(questionIds(checkId)).hasSize(3);
    }

    @Test
    void AC67_남의_것은_404_확인이_안_끝났거나_쓸_거리거나_코드_문장이_없으면_409_비상_스위치면_503() throws Exception {
        long owner = createUser("q2");
        long other = createUser("q2x");
        long analysisId = analysis(owner, "DONE");
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        String notCode =
                "{\"sentences\":[{\"no\":1,\"claim\":\"팀원과 매일 코드"
                        + " 리뷰\",\"label\":\"NOT_CODE\",\"evidence\":[],\"conceptIds\":[]}]}";
        String confirmed =
                "{\"sentences\":[{\"no\":1,\"claim\":\"할 일 등록 API를 직접 만듦\",\"label\":\"CONFIRMED\","
                        + "\"evidence\":[],\"conceptIds\":[]}]}";
        long pending = insertCheck(owner, analysisId, "PENDING", null, false, TEXT, null, now);
        long noCode = insertCheck(owner, analysisId, "DONE", null, false, null, notCode, now);
        long material = insertCheck(owner, analysisId, "DONE", null, false, null, confirmed, now);
        jdbc.update("UPDATE cover_letter_checks SET mode = 'MATERIAL' WHERE id = ?", material);
        long ready = insertCheck(owner, analysisId, "DONE", null, false, null, confirmed, now);

        requestQuestions(other, ready)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COVER_LETTER_404"));
        requestQuestions(owner, 999_999_999L).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/cover-letters/" + ready + "/interview-questions"))
                .andExpect(status().isUnauthorized());
        requestQuestions(owner, pending)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COVER_LETTER_409"))
                .andExpect(
                        jsonPath("$.message").value(CoverLetterQuestionService.NOT_READY_MESSAGE));
        requestQuestions(owner, material)
                .andExpect(status().isConflict())
                .andExpect(
                        jsonPath("$.message").value(CoverLetterQuestionService.NOT_READY_MESSAGE));
        requestQuestions(owner, noCode)
                .andExpect(status().isConflict())
                .andExpect(
                        jsonPath("$.message")
                                .value(CoverLetterQuestionService.NO_SENTENCE_MESSAGE));

        BDDMockito.given(llmBudget.available()).willReturn(false);
        requestQuestions(owner, ready)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("LLM_001"));
        assertThat(row(ready).get("question_status")).isNull();
        assertThat(requests(LlmStage.COVER_LETTER_QUESTION)).isEmpty();
    }

    @Test
    void AC67_형식_오류면_FAILED이고_다시_요청할_수_있으며_원문을_저장하지_않았으면_주장_요약으로_만든다() throws Exception {
        long userId = createUser("q3");
        long analysisId = analysis(userId, "DONE");
        long checkId = doneCheck(userId, analysisId, false);
        assertThat(row(checkId).get("original_text")).isNull();

        stub(LlmStage.COVER_LETTER_QUESTION, "{\"questions\":[]}");
        requestQuestions(userId, checkId).andExpect(status().isAccepted());
        assertThat(awaitQuestions(checkId)).isEqualTo("FAILED");
        // 형식 오류는 한 번 다시 부른다
        assertThat(requests(LlmStage.COVER_LETTER_QUESTION)).hasSize(2);
        assertThat(questionIds(checkId)).isEmpty();
        getCheck(userId, checkId).andExpect(jsonPath("$.questionStatus").value("FAILED"));

        Mockito.reset(llmClient);
        requestQuestions(userId, checkId).andExpect(status().isAccepted());
        assertThat(awaitQuestions(checkId)).isEqualTo("DONE");
        assertThat(questionIds(checkId)).hasSize(3);
        assertThat(requests(LlmStage.COVER_LETTER_QUESTION))
                .last()
                .satisfies(
                        r ->
                                assertThat(r.prompt())
                                        .contains("할 일 등록 API를 직접 만듦")
                                        .doesNotContain("저는 할 일 앱에서"));
    }

    @Test
    void AC67_서버가_꺼져_오래_멈춘_PENDING은_FAILED로_보이고_다시_받는다() throws Exception {
        long userId = createUser("q4");
        long analysisId = analysis(userId, "DONE");
        long checkId = doneCheck(userId, analysisId, false);
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        jdbc.update(
                "UPDATE cover_letter_checks SET question_status = 'PENDING', question_requested_at"
                        + " = ? WHERE id = ?",
                now.minusMinutes(1),
                checkId);

        // 방금 접수한 것은 만드는 중이다
        requestQuestions(userId, checkId).andExpect(status().isConflict());
        getCheck(userId, checkId).andExpect(jsonPath("$.questionStatus").value("PENDING"));

        jdbc.update(
                "UPDATE cover_letter_checks SET question_requested_at = ? WHERE id = ?",
                now.minusMinutes(10),
                checkId);
        getCheck(userId, checkId).andExpect(jsonPath("$.questionStatus").value("FAILED"));
        requestQuestions(userId, checkId).andExpect(status().isAccepted());
        assertThat(awaitQuestions(checkId)).isEqualTo("DONE");
        assertThat(questionIds(checkId)).hasSize(3);
    }

    @Test
    void AC67_면접_질문_다시_만들기는_자소서_질문을_보관하지_않고_자소서_기록을_지우면_질문도_지워진다() throws Exception {
        long userId = createUser("q5");
        long analysisId = analysis(userId, "DONE");
        long checkId = checkWithQuestions(userId, analysisId, false);
        long interviewId = interviewId(analysisId);
        jdbc.update(PLAIN_QUESTION, interviewId);
        long answerId = insertAnswer(questionIds(checkId).get(0), userId);

        // 다시 만들기를 막는 "피드백 대기 중인 답"에 자소서 질문의 답은 세지 않고, 보관은 묶음 질문만 한다
        assertThat(interviewMapper.countPendingAnswersOfInterview(interviewId)).isZero();
        assertThat(interviewMapper.archiveQuestions(interviewId, LocalDateTime.now(KST)))
                .isEqualTo(1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM interview_questions WHERE cover_letter_id = ?"
                                        + " AND archived_at IS NULL",
                                Integer.class,
                                checkId))
                .isEqualTo(3);

        mockMvc.perform(
                        delete("/api/cover-letters/" + checkId)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isNoContent());
        assertThat(questionIds(checkId)).isEmpty();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM interview_answers WHERE id = ?",
                                Integer.class,
                                answerId))
                .isZero();
    }

    @Test
    void AC67_면접_묶음을_다시_만드는_중이어도_자소서_질문에는_답할_수_있고_묶음_질문은_409() throws Exception {
        long userId = createUser("q7");
        long analysisId = analysis(userId, "DONE");
        long checkId = checkWithQuestions(userId, analysisId, true);
        long coverQuestion = questionIds(checkId).get(0);
        long interviewId = interviewId(analysisId);
        jdbc.update(PLAIN_QUESTION, interviewId);
        long plainQuestion =
                jdbc.queryForObject(
                        "SELECT id FROM interview_questions WHERE interview_id = ? AND generation ="
                                + " 1",
                        Long.class,
                        interviewId);
        jdbc.update("UPDATE analysis_interviews SET status = 'PENDING' WHERE id = ?", interviewId);

        submitAnswer(userId, coverQuestion).andExpect(status().isAccepted());
        submitAnswer(userId, plainQuestion)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INTERVIEW_001"));
    }

    private ResultActions submitAnswer(long userId, long questionId) throws Exception {
        return mockMvc.perform(
                post("/api/interview-questions/" + questionId + "/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"등록 API는 컨트롤러가 요청을 받고 서비스가 트랜잭션 안에서 저장하도록 나눴습니다.\"}")
                        .header("Authorization", bearer(userId)));
    }

    @Test
    void AC68_자소서_질문의_답을_대조할_때_자소서_문장을_넣고_같은_이야기인지를_남긴다() throws Exception {
        long userId = createUser("q6");
        long analysisId = analysis(userId, "DONE");
        long checkId = checkWithQuestions(userId, analysisId, true);
        long coverQuestion = questionIds(checkId).get(0);
        long interviewId = interviewId(analysisId);
        jdbc.update(PLAIN_QUESTION, interviewId);
        long plainQuestion =
                jdbc.queryForObject(
                        "SELECT id FROM interview_questions WHERE interview_id = ? AND generation ="
                                + " 1",
                        Long.class,
                        interviewId);
        long coverAnswer = insertAnswer(coverQuestion, userId);
        long plainAnswer = insertAnswer(plainQuestion, userId);
        stub(LlmStage.INTERVIEW_MATCH, MATCH_PARTIAL);

        feedbackGenerator.generate(coverAnswer);
        feedbackGenerator.generate(plainAnswer);

        List<LlmRequest> sent = requests(LlmStage.INTERVIEW_MATCH);
        assertThat(sent).hasSize(2);
        assertThat(sent.get(0).prompt())
                .contains(
                        "<<<COVER LETTER>>>\n저는 할 일 앱에서 등록 API를 직접 만들었습니다.\n<<<END COVER LETTER>>>")
                .doesNotContain("{{");
        // 자소서 질문이 아니면 문장을 보내지 않고, LLM이 무엇을 적든 consistency를 남기지 않는다
        assertThat(sent.get(1).prompt())
                .contains("<<<COVER LETTER>>>\n(자기소개서 문장 없음)\n<<<END COVER LETTER>>>");
        String cover = "$.questions[?(@.id == " + coverQuestion + ")].answers[0]";
        String plain = "$.questions[?(@.id == " + plainQuestion + ")].answers[0]";
        getInterview(userId, analysisId)
                .andExpect(status().isOk())
                .andExpect(jsonPath(cover + ".status", contains("DONE")))
                .andExpect(jsonPath(cover + ".rubric.consistency", contains("PARTIAL")))
                .andExpect(jsonPath(plain + ".status", contains("DONE")))
                .andExpect(jsonPath(plain + ".rubric.consistency", contains(nullValue())));
    }
}
