package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-7 AC20: READY 퀴즈에 문항 더 만들기 (수·난이도, docs/specs/WP-7-learning-loop.md 2.3, I5). 생성은 짧은 작업 실행기에서
 * Mock LLM fixture(quiz.json)로 돈다.
 */
class QuizMoreQuestionsTest extends QuizTestSupport {

    /** {@link QuizRegenerateApiTest}와 컨텍스트를 함께 쓰려고 같은 스파이를 둔다. */
    @MockitoSpyBean LlmClient llmClient;

    @MockitoSpyBean QuizSaveService quizSaveService;

    private ResultActions more(long userId, long analysisId, String body) throws Exception {
        var req =
                post("/api/analyses/{id}/quiz", analysisId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId));
        return mockMvc.perform(
                body == null ? req : req.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** READY 퀴즈({@code n}문항)와 파일 1개가 있는 DONE 분석. 퀴즈 id를 돌려준다 */
    private long readyQuiz(long analysisId, int n) {
        jdbc.update("UPDATE analyses SET quiz_status = 'READY' WHERE id = ?", analysisId);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash) VALUES (?,"
                        + " 'web/TodoController.java', 'controller', SHA2(?, 256))",
                analysisId,
                TestBlobs.put(jdbc, "class TodoController {}"));
        long quiz = insertQuiz(analysisId);
        insertQuestions(quiz, new int[n]);
        return quiz;
    }

    private String awaitQuizStatus(long id) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            String status =
                    jdbc.queryForObject(
                            "SELECT quiz_status FROM analyses WHERE id = ?", String.class, id);
            if (!"GENERATING".equals(status)) {
                return status;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("문항 더 만들기가 끝나지 않음: " + id);
    }

    private List<LlmRequest> quizRequests(long analysisId) {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(0)).complete(captor.capture());
        return captor.getAllValues().stream()
                .filter(r -> r.stage() == LlmStage.QUIZ && r.analysisId() == analysisId)
                .toList();
    }

    @Test
    void WP7_AC20_READY면_지금_문항을_프롬프트에_넣어_count개를_덧붙이고_풀이는_그대로다() throws Exception {
        long u = createUser("wp7more");
        long analysis = insertAnalysis(u, false);
        long quiz = readyQuiz(analysis, 5);
        jdbc.update(
                "INSERT INTO quiz_attempts (quiz_id, user_id, score, total, created_at) VALUES"
                        + " (?, ?, 5, 5, NOW())",
                quiz,
                u);

        more(u, analysis, "{\"count\":3,\"difficulty\":\"HARD\"}")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.quizStatus").value("GENERATING"))
                .andExpect(jsonPath("$.quizRegenerationsLeft").value(2))
                .andExpect(jsonPath("$.mode").value("APPEND"));

        assertThat(awaitQuizStatus(analysis)).isEqualTo("READY");
        assertThat(count("quizzes", "analysis_id = ?", analysis)).isEqualTo(1);
        assertThat(count("quiz_questions", "quiz_id = ?", quiz)).isEqualTo(8);
        assertThat(count("quiz_attempts", "quiz_id = ?", quiz)).isEqualTo(1);
        List<LlmRequest> requests = quizRequests(analysis);
        assertThat(requests).hasSize(1);
        assertThat(requests.get(0).prompt()).contains("질문 1", "질문 5", "3개", "어렵게");
    }

    @Test
    void WP7_AC20_본문이_없으면_5개_보통이다() throws Exception {
        long u = createUser("wp7moredef");
        long analysis = insertAnalysis(u, false);
        long quiz = readyQuiz(analysis, 5);

        more(u, analysis, null).andExpect(status().isAccepted());

        assertThat(awaitQuizStatus(analysis)).isEqualTo("READY");
        assertThat(count("quiz_questions", "quiz_id = ?", quiz)).isEqualTo(10);
        assertThat(quizRequests(analysis).get(0).prompt()).contains("5개", "보통");
    }

    @Test
    void WP7_AC20_수_난이도가_범위_밖이면_400() throws Exception {
        long u = createUser("wp7more400");
        long analysis = insertAnalysis(u, false);
        readyQuiz(analysis, 5);

        for (String body :
                List.of("{\"count\":2}", "{\"count\":11}", "{\"difficulty\":\"VERY_HARD\"}")) {
            more(u, analysis, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"));
        }
        assertThat(count("analyses", "id = ? AND quiz_regenerations = 0", analysis)).isEqualTo(1);
    }

    @Test
    void WP7_AC20_문항이_30개를_넘게_되면_409이고_횟수를_쓰지_않는다() throws Exception {
        long u = createUser("wp7more409");
        long analysis = insertAnalysis(u, false);
        readyQuiz(analysis, 28);

        more(u, analysis, "{\"count\":3}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUIZ_409"));

        assertThat(
                        count(
                                "analyses",
                                "id = ? AND quiz_regenerations = 0 AND quiz_status = 'READY'",
                                analysis))
                .isEqualTo(1);
    }

    @Test
    void WP7_AC20_덧붙여_정확히_30개면_받는다() throws Exception {
        long u = createUser("wp7more30");
        long analysis = insertAnalysis(u, false);
        readyQuiz(analysis, 25);

        more(u, analysis, "{\"count\":5}").andExpect(status().isAccepted());

        assertThat(awaitQuizStatus(analysis)).isEqualTo("READY");
    }

    @Test
    void WP7_AC20_덧붙이기가_실패하면_READY로_돌아가고_문항은_그대로다() throws Exception {
        long u = createUser("wp7morefail");
        long analysis = insertAnalysis(u, false);
        long quiz = readyQuiz(analysis, 5);
        doThrow(new BusinessException(ErrorCode.LLM_503))
                .when(llmClient)
                .complete(
                        argThat(
                                r ->
                                        r != null
                                                && r.stage() == LlmStage.QUIZ
                                                && r.analysisId() == analysis));

        more(u, analysis, "{\"count\":3}").andExpect(status().isAccepted());

        assertThat(awaitQuizStatus(analysis)).isEqualTo("READY");
        assertThat(count("quiz_questions", "quiz_id = ?", quiz)).isEqualTo(5);
        assertThat(count("analyses", "id = ? AND quiz_regenerations = 1", analysis)).isEqualTo(1);
    }
}
