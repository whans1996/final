package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/** I-1b AC1·AC4: PENDING 답 하나의 피드백을 생성기로 직접 만든다 (접수·비동기는 InterviewAnswerControllerTest). */
class InterviewFeedbackGeneratorTest extends InterviewAnswerTestSupport {

    @Autowired InterviewFeedbackGenerator generator;
    @Autowired InterviewAnswerService answerService;
    @Autowired Clock clock;

    @MockitoSpyBean LlmClient llmClient;

    private List<LlmRequest> requests() {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(0)).complete(captor.capture());
        return captor.getAllValues();
    }

    private static LlmResponse response(String content) {
        return new LlmResponse(content, "fake", 10, 20);
    }

    @Test
    void AC1_분석_수준_프롬프트로_1회_불러_피드백과_DONE을_저장하고_빠진_개념을_복습에_넣는다() throws IOException {
        // 테스트 리소스 llm-fixtures가 main을 가릴 수 있으므로 main 파일을 경로로 읽고, mock처럼 첫 관련 개념을 채운다
        String fixture =
                Files.readString(
                        Path.of("src/main/resources/llm-fixtures/interview_feedback.json"),
                        StandardCharsets.UTF_8);
        long card = concept("계층형", "PUBLISHED");
        Fixture f = done("fb1", card);
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
        org.mockito.Mockito.doAnswer(
                        inv ->
                                response(
                                        com.vibenote.llm.MockLlmClient.fillMissedConcept(
                                                fixture, inv.<LlmRequest>getArgument(0).prompt())))
                .when(llmClient)
                .complete(any());

        generator.generate(answerId);

        List<LlmRequest> requests = requests();
        assertThat(requests).hasSize(1);
        LlmRequest request = requests.get(0);
        assertThat(request.stage()).isEqualTo(LlmStage.INTERVIEW_FEEDBACK);
        assertThat(request.level()).isEqualTo(Level.JUNIOR);
        assertThat(request.userId()).isEqualTo(f.userId());
        assertThat(request.analysisId()).isEqualTo(f.analysisId());
        assertThat(request.prompt())
                .contains("주니어 개발자")
                .contains("todo-app")
                .contains("[핵심 흐름] 질문 1")
                .contains("1. 포인트")
                .contains(card + " | I1A-계층형 | 쓰임 0")
                .contains("<<<EVIDENCE path=src/main/java/todo/TodoController.java lines=1-4>>>")
                .contains("1: @RestController")
                .contains("<<<ANSWER>>>\n" + VALID_ANSWER + "\n<<<END ANSWER>>>");

        Map<String, Object> row = answerRow(answerId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("grade")).isEqualTo("PARTIAL");
        assertThat(row.get("feedback_at")).isNotNull();

        InterviewAnswerResponse got = answerService.get(f.userId(), answerId);
        assertThat(got.feedback().coveredPoints()).containsExactly(1);
        assertThat(got.feedback().missedPoints()).isEmpty();
        assertThat(got.feedback().conceptErrors()).hasSize(1);
        assertThat(got.feedback().advice()).isNotBlank();
        LocalDate tomorrow = LocalDate.now(clock).plusDays(1);
        assertThat(got.feedback().review())
                .singleElement()
                .satisfies(
                        r -> {
                            assertThat(r.conceptId()).isEqualTo(card);
                            assertThat(r.conceptName()).isEqualTo("I1A-계층형");
                            assertThat(r.action().name()).isEqualTo("ADDED");
                            assertThat(r.planDate()).isEqualTo(tomorrow);
                        });
        assertThat(
                        jdbc.queryForObject(
                                "SELECT reason FROM review_plans WHERE user_id = ? AND concept_id ="
                                        + " ?",
                                String.class,
                                f.userId(),
                                card))
                .isEqualTo("INTERVIEW");
    }

    @Test
    void UX8a_AC17_근거_파일이_선별_밖이어도_피드백_프롬프트에_근거_코드가_실린다() throws IOException {
        // 흐름 면접 질문은 선별 밖 단계 파일을 근거로 들 수 있다 (Codex 리뷰)
        String fixture =
                Files.readString(
                        Path.of("src/main/resources/llm-fixtures/interview_feedback.json"),
                        StandardCharsets.UTF_8);
        long card = concept("선별밖근거", "PUBLISHED");
        Fixture f = done("fb17", card);
        jdbc.update(
                "UPDATE analysis_files SET selected = FALSE WHERE analysis_id = ?", f.analysisId());
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
        org.mockito.Mockito.doAnswer(
                        inv ->
                                response(
                                        com.vibenote.llm.MockLlmClient.fillMissedConcept(
                                                fixture, inv.<LlmRequest>getArgument(0).prompt())))
                .when(llmClient)
                .complete(any());

        generator.generate(answerId);

        assertThat(requests().get(0).prompt())
                .contains("<<<EVIDENCE path=src/main/java/todo/TodoController.java lines=1-4>>>")
                .contains("1: @RestController");
    }

    @Test
    void AC1_사용량에_stage_interview_feedback과_user_analysis가_기록된다() {
        Fixture f = done("fb2");
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);

        generator.generate(answerId);

        List<Map<String, Object>> logs =
                jdbc.queryForList(
                        "SELECT stage, user_id FROM llm_usage_logs WHERE analysis_id = ?",
                        f.analysisId());
        assertThat(logs).hasSize(1);
        assertThat((String) logs.get(0).get("stage")).isEqualTo("interview_feedback");
        assertThat(((Number) logs.get(0).get("user_id")).longValue()).isEqualTo(f.userId());
        assertThat(answerRow(answerId).get("status")).isEqualTo("DONE");
    }

    @Test
    void AC4_형식_오류가_두_번이면_FAILED_LLM_502와_피드백_전용_문구다() {
        doReturn(response("not json"), response("{\"coveredPoints\":[1]}"))
                .when(llmClient)
                .complete(any());
        Fixture f = done("fb3");
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);

        generator.generate(answerId);

        assertThat(requests()).hasSize(2);
        Map<String, Object> row = answerRow(answerId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("LLM_502");
        assertThat(row.get("feedback")).isNull();
        InterviewAnswerResponse got = answerService.get(f.userId(), answerId);
        assertThat(got.errorMessage()).isEqualTo("AI 응답 형식이 올바르지 않아 피드백을 만들지 못했습니다. 다시 시도해 주세요.");
        assertThat(got.feedback()).isNull();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id = ?",
                                Integer.class,
                                f.userId()))
                .isZero();
    }

    @Test
    void AC4_한_번_틀리고_다시_맞으면_DONE이다() {
        doReturn(
                        response("[]"),
                        response(
                                "{\"coveredPoints\":[1],\"conceptErrors\":[],\"missedConceptIds\":[],"
                                    + "\"advice\":\"좋아요\"}"))
                .when(llmClient)
                .complete(any());
        Fixture f = done("fb4");
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);

        generator.generate(answerId);

        assertThat(requests()).hasSize(2);
        assertThat(answerRow(answerId).get("grade")).isEqualTo("GOOD");
    }

    @Test
    void AC4_LLM_503은_재시도_없이_FAILED다() {
        doThrow(new BusinessException(ErrorCode.LLM_503)).when(llmClient).complete(any());
        Fixture f = done("fb5");
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);

        generator.generate(answerId);

        assertThat(requests()).hasSize(1);
        assertThat(answerRow(answerId).get("error_code")).isEqualTo("LLM_503");
        assertThat(answerService.get(f.userId(), answerId).errorMessage())
                .isEqualTo(ErrorCode.LLM_503.message());
    }

    @Test
    void PENDING이_아닌_답은_LLM을_부르지_않는다() {
        Fixture f = done("fb6");
        long answerId = insertAnswer(f.questionId(), f.userId(), "FAILED", "LLM_503");

        generator.generate(answerId);

        assertThat(requests()).isEmpty();
    }
}
