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

    /** 피드백 호출만 (FR-1e부터 피드백 뒤에 코드 대조 INTERVIEW_CLAIMS·INTERVIEW_MATCH 호출이 이어진다). */
    private List<LlmRequest> requests() {
        return allRequests().stream()
                .filter(r -> r.stage() == LlmStage.INTERVIEW_FEEDBACK)
                .toList();
    }

    private List<LlmRequest> allRequests() {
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
                        "SELECT stage, user_id FROM llm_usage_logs WHERE analysis_id = ?"
                                + " AND stage = 'interview_feedback'",
                        f.analysisId());
        assertThat(logs).hasSize(1);
        // FR-1e AC66: 대조 두 단계도 단계별로 남는다
        assertThat(
                        jdbc.queryForList(
                                "SELECT stage FROM llm_usage_logs WHERE analysis_id = ? AND user_id"
                                        + " = ? ORDER BY id",
                                String.class,
                                f.analysisId(),
                                f.userId()))
                .containsExactly("interview_feedback", "interview_claims", "interview_match");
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

    private static final String FEEDBACK_OK =
            "{\"coveredPoints\":[1],\"conceptErrors\":[],\"missedConceptIds\":[],\"advice\":\"좋아요\",\"followUp\":\"피드백"
                + " 꼬리 질문\",\"followUpKeyPoints\":[\"포인트\"]}";

    private static final String SERVICE_CODE =
            String.join(
                    "\n",
                    "package todo;",
                    "public class TodoService {",
                    "    public Todo create(String title) {",
                    "        if (title.isBlank()) {",
                    "            throw new IllegalArgumentException(\"titleMustNotBeBlank\");",
                    "        }",
                    "        return todoRepository.save(new Todo(title));",
                    "    }",
                    "}");

    /** 단계마다 다른 응답을 준다. match는 fileId 자리를 채워 넣는다. */
    private void stubStages(String claims, String match, long fileId) {
        org.mockito.Mockito.doAnswer(
                        inv -> {
                            LlmRequest r = inv.getArgument(0);
                            return switch (r.stage()) {
                                case INTERVIEW_FEEDBACK -> response(FEEDBACK_OK);
                                case INTERVIEW_CLAIMS -> response(claims);
                                case INTERVIEW_MATCH ->
                                        response(match.replace("FILE", String.valueOf(fileId)));
                                default -> throw new IllegalStateException(r.stage().key());
                            };
                        })
                .when(llmClient)
                .complete(any());
    }

    private static final String CLAIMS =
            "{\"claims\":[{\"text\":\"TodoService가 제목이 비면 예외를 던진다\",\"query\":\"TodoService create"
                + " title isBlank\"},{\"text\":\"TodoService가 저장소로 저장한다\",\"query\":\"TodoService"
                + " todoRepository save\"}]}";

    @Test
    void FR1e_AC53_AC55_AC56_AC57_피드백_뒤_주장을_뽑아_코드_조각과_대조하고_조각_밖_SUPPORTED는_NOT_FOUND로_바꾼다() {
        Fixture f = done("mt1");
        long fileId =
                insertFile(
                        f.analysisId(),
                        "src/todo/TodoService.java",
                        "SERVICE",
                        5,
                        true,
                        SERVICE_CODE);
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
        stubStages(
                CLAIMS,
                "{\"verdicts\":["
                    + "{\"claim\":1,\"verdict\":\"SUPPORTED\",\"fileId\":FILE,\"startLine\":4,\"endLine\":5,\"reason\":\"isBlank면"
                    + " 예외예요\"},"
                    + "{\"claim\":2,\"verdict\":\"SUPPORTED\",\"fileId\":FILE,\"startLine\":7,\"endLine\":400,"
                    + "\"reason\":\"저장해요\"}],"
                    + "\"why\":{\"score\":4,\"tip\":\"왜\"},\"tradeoff\":{\"score\":2,\"tip\":\"비교\"},\"followUp\":{\"question\":\"5번째"
                    + " 줄 예외는 어떤 응답이 되나요?\",\"fileId\":FILE,"
                    + "\"startLine\":5,\"endLine\":5},\"consistency\":\"NONE\"}",
                fileId);

        generator.generate(answerId);

        List<LlmRequest> all = allRequests();
        assertThat(all)
                .extracting(LlmRequest::stage)
                .containsExactly(
                        LlmStage.INTERVIEW_FEEDBACK,
                        LlmStage.INTERVIEW_CLAIMS,
                        LlmStage.INTERVIEW_MATCH);
        assertThat(all.get(1).prompt()).contains(VALID_ANSWER).doesNotContain("{{");
        assertThat(all.get(2).prompt())
                .contains("<<<CLAIM 1>>>")
                .contains("fileId=" + fileId + " path=src/todo/TodoService.java")
                .contains("4|         if (title.isBlank()) {");
        InterviewAnswerResponse got = answerService.get(f.userId(), answerId);
        assertThat(got.status()).isEqualTo(InterviewAnswerStatus.DONE);
        assertThat(got.claims()).hasSize(2);
        assertThat(got.claims().get(0).verdict()).isEqualTo(ClaimVerdict.SUPPORTED);
        assertThat(got.claims().get(0).evidence())
                .isEqualTo(new InterviewEvidence(fileId, "src/todo/TodoService.java", 4, 5));
        // AC55: 줄 범위가 조각 밖이면 코드가 NOT_FOUND로 바꾼다
        assertThat(got.claims().get(1).verdict()).isEqualTo(ClaimVerdict.NOT_FOUND);
        assertThat(got.claims().get(1).evidence()).isNull();
        // AC56: (1 + 0.5) / 2 × 5 = 3.8, (3.8 + 4 + 2) / 15 → 65
        assertThat(got.rubric().evidence()).isEqualTo(3.8);
        assertThat(got.rubric().why()).isEqualTo(4);
        assertThat(got.rubric().delivery()).isNull();
        assertThat(got.rubric().total()).isEqualTo(65);
        assertThat(got.feedback().grade()).isEqualTo(FeedbackGrade.GOOD);
        // AC57: 근거 줄이 있는 꼬리 질문이 피드백 꼬리 질문을 대신한다 (포인트 없이 등급만)
        assertThat(got.feedback().followUp()).isEqualTo("5번째 줄 예외는 어떤 응답이 되나요?");
        assertThat(got.feedback().followUpEvidence())
                .isEqualTo(new InterviewEvidence(fileId, "src/todo/TodoService.java", 5, 5));
        assertThat((String) answerRow(answerId).get("feedback"))
                .contains("\"followUpKeyPoints\": []");
    }

    @Test
    void FR1e_AC57_코드에서_나온_꼬리_질문에_답하면_그_근거_코드로_채점한다() {
        Fixture f = done("mt5");
        long fileId =
                insertFile(
                        f.analysisId(),
                        "src/todo/TodoService.java",
                        "SERVICE",
                        5,
                        false,
                        SERVICE_CODE);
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
                                + ",\"path\":\"src/todo/TodoService.java\",\"startLine\":5,\"endLine\":5}}");
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
        jdbc.update(
                "UPDATE interview_answers SET follow_up_of = ?, follow_up_question = ?,"
                        + " follow_up_key_points = '[]' WHERE id = ?",
                parent,
                "5번째 줄 예외는 어떤 응답이 되나요?",
                answerId);
        stubStages(
                "{\"claims\":[]}",
                "{\"verdicts\":[],\"why\":{\"score\":3,\"tip\":\"왜\"},\"tradeoff\":{\"score\":3,\"tip\":\"비교\"},"
                    + "\"consistency\":\"NONE\"}",
                fileId);

        generator.generate(answerId);

        // Codex 리뷰: 원래 질문 근거만 넣으면 꼬리 질문이 가리킨 줄을 보지 않고 채점한다 (선별 밖 파일이어도 넣는다)
        assertThat(requests()).hasSize(1);
        assertThat(requests().get(0).prompt())
                .contains("src/todo/TodoService.java")
                .contains("titleMustNotBeBlank");
    }

    @Test
    void FR1e_AC57_꼬리_질문_근거가_조각_밖이면_피드백_꼬리_질문을_그대로_둔다() {
        Fixture f = done("mt2");
        long fileId =
                insertFile(
                        f.analysisId(),
                        "src/todo/TodoService.java",
                        "SERVICE",
                        5,
                        true,
                        SERVICE_CODE);
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
        stubStages(
                CLAIMS,
                "{\"verdicts\":[{\"claim\":1,\"verdict\":\"CONTRADICTED\",\"fileId\":null,\"startLine\":null,"
                    + "\"endLine\":null,\"reason\":\"달라요\"}],"
                    + "\"why\":{\"score\":0,\"tip\":\"\"},\"tradeoff\":{\"score\":0,\"tip\":\"비교\"},"
                    + "\"followUp\":{\"question\":\"어디서요?\",\"fileId\":999999,\"startLine\":1,\"endLine\":1},"
                    + "\"consistency\":\"NONE\"}",
                fileId);

        generator.generate(answerId);

        InterviewAnswerResponse got = answerService.get(f.userId(), answerId);
        assertThat(got.claims())
                .extracting(AnswerClaim::verdict)
                .containsExactly(ClaimVerdict.CONTRADICTED, ClaimVerdict.NOT_FOUND);
        // (0 + 0.5) / 2 × 5 = 1.3 (반올림), (1.3 + 0 + 0) / 15 → 9 → 막힌 답 (AC64)
        assertThat(got.rubric().evidence()).isEqualTo(1.3);
        assertThat(got.rubric().total()).isEqualTo(9);
        assertThat(got.rubric().whyTip()).isNull();
        assertThat(got.feedback().followUp()).isEqualTo("피드백 꼬리 질문");
        assertThat(got.feedback().followUpEvidence()).isNull();
    }

    @Test
    void FR1e_AC56_AC61_음성_답은_전달력_점수가_합계에_들어간다() {
        Fixture f = done("mt3");
        long fileId =
                insertFile(
                        f.analysisId(),
                        "src/todo/TodoService.java",
                        "SERVICE",
                        5,
                        true,
                        SERVICE_CODE);
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
        jdbc.update(
                "UPDATE interview_answers SET source = 'VOICE', delivery = ? WHERE id = ?",
                "{\"syllablesPerMinute\":220,\"longPauses\":1,\"fillers\":3}",
                answerId);
        stubStages(
                "{\"claims\":[]}",
                "{\"verdicts\":[],\"why\":{\"score\":3,\"tip\":\"왜\"},\"tradeoff\":{\"score\":3,\"tip\":\"비교\"},"
                    + "\"followUp\":{\"question\":\"\",\"fileId\":null,\"startLine\":null,\"endLine\":null},"
                    + "\"consistency\":\"NONE\"}",
                fileId);

        generator.generate(answerId);

        InterviewAnswerResponse got = answerService.get(f.userId(), answerId);
        assertThat(got.source()).isEqualTo(AnswerSource.VOICE);
        assertThat(got.claims()).isEmpty();
        // 5 - 1(속도 250 밑) - 0.5(침묵 1) - 0.5(군말 3) = 3, 근거 없음 → (3 + 3 + 3) / 15 → 60
        assertThat(got.rubric().evidence()).isNull();
        assertThat(got.rubric().delivery()).isEqualTo(3);
        assertThat(got.rubric().total()).isEqualTo(60);
        assertThat(allRequests().get(2).prompt()).contains("(뽑은 주장 없음)");
    }

    @Test
    void FR1e_AC53_대조가_실패해도_피드백은_DONE이고_claims_rubric은_null이다() {
        Fixture f = done("mt4");
        long answerId = insertAnswer(f.questionId(), f.userId(), "PENDING", null);
        org.mockito.Mockito.doAnswer(
                        inv -> {
                            LlmRequest r = inv.getArgument(0);
                            if (r.stage() == LlmStage.INTERVIEW_FEEDBACK) {
                                return response(FEEDBACK_OK);
                            }
                            throw new BusinessException(ErrorCode.LLM_503);
                        })
                .when(llmClient)
                .complete(any());

        generator.generate(answerId);

        InterviewAnswerResponse got = answerService.get(f.userId(), answerId);
        assertThat(got.status()).isEqualTo(InterviewAnswerStatus.DONE);
        assertThat(got.feedback().followUp()).isEqualTo("피드백 꼬리 질문");
        assertThat(got.claims()).isNull();
        assertThat(got.rubric()).isNull();
        assertThat(allRequests()).hasSize(2);
    }
}
