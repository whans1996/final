package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;

/** I-1a AC1·AC4: PENDING 면접 하나를 생성기로 직접 만든다 (비동기 실행은 InterviewServiceTest). */
class InterviewGeneratorTest extends InterviewTestSupport {

    @Autowired InterviewGenerator generator;

    @MockitoSpyBean LlmClient llmClient;

    private List<LlmRequest> requests() {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(0)).complete(captor.capture());
        return captor.getAllValues();
    }

    private static LlmResponse response(String content) {
        return new LlmResponse(content, "fake", 10, 20);
    }

    /** 꼭 있어야 하는 네 범주 (#460 I-3). 질문 i번은 CORE[(i-1) % 4]. */
    private static final List<String> CORE = InterviewResponseParserTest.CORE;

    /** 근거가 파일 1의 L1-L2인 정상 질문 n개. */
    private String questions(int n) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            list.add(
                    Map.of(
                            "category", CORE.get((i - 1) % CORE.size()),
                            "question", "질문 " + i,
                            "keyPoints", List.of("포인트 " + i),
                            "evidence", List.of(Map.of("fileNo", 1, "lines", "L1-L2")),
                            "conceptIds", List.of()));
        }
        return objectMapper.writeValueAsString(Map.of("questions", list));
    }

    @Test
    void AC1_PENDING_면접을_분석_수준_프롬프트로_1회_불러_DONE과_질문을_저장한다() {
        long userId = createUser("gen1");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long hidden = concept("숨김", "HIDDEN");
        long shown = concept("계층형", "PUBLISHED");
        link(analysisId, hidden, "숨긴 카드");
        link(analysisId, shown, "Controller가 Service를 부릅니다.");
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        List<LlmRequest> requests = requests();
        assertThat(requests).hasSize(1);
        LlmRequest request = requests.get(0);
        assertThat(request.stage()).isEqualTo(LlmStage.INTERVIEW);
        assertThat(request.level()).isEqualTo(Level.JUNIOR);
        assertThat(request.userId()).isEqualTo(userId);
        assertThat(request.analysisId()).isEqualTo(analysisId);
        assertThat(request.prompt())
                .contains("주니어 개발자")
                .contains("todo-app")
                .contains("요약: 할 일 앱")
                .contains("- POST /api/todos")
                .contains("1. src/main/java/todo/TodoController.java [controller]")
                .contains("2. src/main/java/todo/TodoService.java [service]")
                .doesNotContain("Unselected.java")
                .contains(shown + " | I1A-계층형 | Controller가 Service를 부릅니다.")
                .doesNotContain("I1A-숨김")
                .contains("<<<FILE no=1 path=src/main/java/todo/TodoController.java")
                .contains("1: @RestController");

        Map<String, Object> row = interviewRow(analysisId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("error_code")).isNull();
        assertThat(row.get("generated_at")).isNotNull();
        assertThat(questionRows(interviewId)).hasSize(8);
    }

    @Test
    void AC1_사용량에_stage_interview와_user_analysis가_기록된다() {
        long userId = createUser("gen2");
        long analysisId = analysis(userId, "DONE", "BEGINNER");
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        List<Map<String, Object>> logs =
                jdbc.queryForList(
                        "SELECT stage, user_id FROM llm_usage_logs WHERE analysis_id = ?",
                        analysisId);
        assertThat(logs).hasSize(1);
        assertThat((String) logs.get(0).get("stage")).isEqualTo("interview");
        assertThat(((Number) logs.get(0).get("user_id")).longValue()).isEqualTo(userId);
        assertThat(requests().get(0).prompt()).contains("입문자");
    }

    @Test
    void AC1_main_fixture로_질문_8개가_범주마다_2개씩_DONE이_된다() throws IOException {
        // 테스트 리소스 llm-fixtures가 main을 가릴 수 있으므로 main 파일을 경로로 읽는다
        String fixture =
                Files.readString(
                        Path.of("src/main/resources/llm-fixtures/interview.json"),
                        StandardCharsets.UTF_8);
        doReturn(response(fixture)).when(llmClient).complete(any());
        long userId = createUser("gen3");
        long analysisId = analysis(userId, "DONE", "SENIOR");
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        assertThat(interviewRow(analysisId).get("status")).isEqualTo("DONE");
        List<Map<String, Object>> rows = questionRows(interviewId);
        assertThat(rows).hasSize(8);
        assertThat(rows)
                .extracting(r -> r.get("category"))
                .containsExactly(
                        "STRUCTURE",
                        "STRUCTURE",
                        "TECH_CHOICE",
                        "TECH_CHOICE",
                        "FLOW",
                        "FLOW",
                        "LIMITATION",
                        "LIMITATION");
        long controller = fileIds(analysisId).get(0);
        JsonNode evidence = objectMapper.readTree((String) rows.get(0).get("evidence"));
        assertThat(evidence.get(0).get("fileId").asLong()).isEqualTo(controller);
        assertThat(evidence.get(0).get("path").asString())
                .isEqualTo("src/main/java/todo/TodoController.java");
        assertThat(evidence.get(0).get("startLine").asInt()).isEqualTo(1);
        assertThat(evidence.get(0).get("endLine").asInt()).isEqualTo(3);
    }

    @Test
    void AC4_JSON이_아니면_1회_다시_묻고_두_번_다_틀리면_FAILED_LLM_502이며_질문이_없다() {
        doReturn(response("not json")).when(llmClient).complete(any());
        long userId = createUser("gen4");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        assertThat(requests()).hasSize(2);
        Map<String, Object> row = interviewRow(analysisId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("LLM_502");
        assertThat(questionRows(interviewId)).isEmpty();
    }

    @Test
    void AC4_유효_질문이_5개_미만이면_다시_묻고_두번째가_맞으면_DONE이다() {
        doReturn(response(questions(4)), response(questions(6))).when(llmClient).complete(any());
        long userId = createUser("gen5");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        assertThat(requests()).hasSize(2);
        assertThat(interviewRow(analysisId).get("status")).isEqualTo("DONE");
        assertThat(questionRows(interviewId)).hasSize(6);
    }

    @Test
    void AC4_유효_질문이_두_번_다_5개_미만이면_FAILED_LLM_502() {
        doReturn(response(questions(4))).when(llmClient).complete(any());
        long userId = createUser("gen6");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        assertThat(requests()).hasSize(2);
        assertThat(interviewRow(analysisId).get("error_code")).isEqualTo("LLM_502");
    }

    @Test
    void AC4_LLM_503은_다시_묻지_않고_FAILED_LLM_503() {
        doThrow(new BusinessException(ErrorCode.LLM_503)).when(llmClient).complete(any());
        long userId = createUser("gen7");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        assertThat(requests()).hasSize(1);
        Map<String, Object> row = interviewRow(analysisId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("LLM_503");
    }

    @Test
    void AC5_Error가_나도_FAILED_ANALYSIS_500으로_바꾸고_다시_던진다() {
        // PENDING으로 남으면 재시작 전까지 POST가 409라 다시 시도할 수 없다 (QuizRegenerationRunner와 같음)
        doThrow(new StackOverflowError("테스트")).when(llmClient).complete(any());
        long userId = createUser("gen9");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        assertThatThrownBy(() -> generator.generate(interviewId))
                .isInstanceOf(StackOverflowError.class);

        Map<String, Object> row = interviewRow(analysisId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_500");
    }

    @Test
    void AC1_PENDING이_아니면_LLM을_부르지_않는다() {
        long userId = createUser("gen8");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "FAILED", 0, "LLM_503");

        generator.generate(interviewId);

        assertThat(requests()).isEmpty();
        assertThat(interviewRow(analysisId).get("status")).isEqualTo("FAILED");
    }

    // ── T-1b AC5·AC7 (docs/specs/T-1b-interview-not-mine.md) ──

    private static final String CONTROLLER_PATH = "src/main/java/todo/TodoController.java";

    /** FLOW 5개(파일 1 근거) + NOT_MINE 1개(파일 2 근거) + NOT_MINE 1개(파일 1 근거). */
    private String withNotMine() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            list.add(
                    Map.of(
                            "category", CORE.get((i - 1) % CORE.size()),
                            "question", "질문 " + i,
                            "keyPoints", List.of("포인트"),
                            "evidence", List.of(Map.of("fileNo", 1, "lines", "L1-L2")),
                            "conceptIds", List.of()));
        }
        for (int fileNo : new int[] {2, 1}) {
            list.add(
                    Map.of(
                            "category", "NOT_MINE",
                            "question", "팀원 파일 " + fileNo,
                            "keyPoints", List.of("포인트"),
                            "evidence", List.of(Map.of("fileNo", fileNo, "lines", "L1-L2")),
                            "conceptIds", List.of()));
        }
        return objectMapper.writeValueAsString(Map.of("questions", list));
    }

    @Test
    void T1b_AC5_담당이_있으면_프롬프트에_담당_절을_넣고_owned_paths를_함께_저장한다() {
        doReturn(response(withNotMine())).when(llmClient).complete(any());
        long userId = createUser("gen9");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        own(userId, analysisId, CONTROLLER_PATH);
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        assertThat(requests()).hasSize(1);
        assertThat(requests().get(0).prompt())
                .contains("1. " + CONTROLLER_PATH + " [controller] (내 담당)")
                .contains("2. src/main/java/todo/TodoService.java [service] (팀원)")
                .contains("담당 폴더:\n- " + CONTROLLER_PATH + "\n팀원이 만든 파일(코드 있음): 2")
                // WP-9 AC19: 담당이 유효하면 절과 NOT_MINE 규칙이 지금처럼 있다
                .contains("## 지원자의 담당 (팀 프로젝트)\n\n담당 폴더:")
                .contains("(규칙) `NOT_MINE` 질문을 2~3개 만들고");
        Map<String, Object> row = interviewRow(analysisId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(objectMapper.readTree((String) row.get("owned_paths")).get(0).asString())
                .isEqualTo(CONTROLLER_PATH);
        List<Map<String, Object>> rows = questionRows(interviewId);
        assertThat(rows).hasSize(6);
        assertThat(rows.get(5).get("category")).isEqualTo("NOT_MINE");
        assertThat(rows.get(5).get("question")).isEqualTo("팀원 파일 2");
    }

    @Test
    void T1b_AC5_WP9_AC19_담당이_없으면_담당_절과_NOT_MINE_규칙이_통째로_없고_owned_paths는_NULL이다() {
        doReturn(response(withNotMine())).when(llmClient).complete(any());
        long userId = createUser("gen10");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        assertThat(requests().get(0).prompt())
                // WP-9 AC19(T5): "(없음)" 절을 넣던 것을 절째로 빼도록 바꿨다
                .doesNotContain("## 지원자의 담당 (팀 프로젝트)")
                .doesNotContain("팀원이 만든 파일")
                .contains("1. src/main/java/todo/TodoController.java [controller]\n")
                .doesNotContain("[controller] (내 담당)");
        Map<String, Object> row = interviewRow(analysisId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("owned_paths")).isNull();
        assertThat(questionRows(interviewId))
                .hasSize(5)
                .noneMatch(r -> "NOT_MINE".equals(r.get("category")));
    }

    @Test
    void T1b_AC5_FAILED가_되면_owned_paths도_NULL이다() {
        doReturn(response("not json")).when(llmClient).complete(any());
        long userId = createUser("gen11");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        own(userId, analysisId, CONTROLLER_PATH);
        long interviewId = insertInterview(analysisId, "PENDING", 1, null);
        jdbc.update(
                "UPDATE analysis_interviews SET owned_paths = JSON_ARRAY('old') WHERE id = ?",
                interviewId);

        generator.generate(interviewId);

        Map<String, Object> row = interviewRow(analysisId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("owned_paths")).isNull();
    }

    @Test
    void T1b_AC7_main_fixture는_담당이_없으면_8개_파일_1이_담당이면_NOT_MINE_1개를_더해_9개다() throws IOException {
        String fixture =
                Files.readString(
                        Path.of("src/main/resources/llm-fixtures/interview.json"),
                        StandardCharsets.UTF_8);
        doReturn(response(fixture)).when(llmClient).complete(any());
        long userId = createUser("gen12");
        long plain = analysis(userId, "DONE", "BEGINNER");
        long owned = analysis(userId, "DONE", "BEGINNER");
        own(userId, owned, CONTROLLER_PATH);
        long plainInterview = insertInterview(plain, "PENDING", 0, null);
        long ownedInterview = insertInterview(owned, "PENDING", 0, null);

        generator.generate(plainInterview);
        generator.generate(ownedInterview);

        assertThat(questionRows(plainInterview)).hasSize(8);
        List<Map<String, Object>> rows = questionRows(ownedInterview);
        assertThat(rows).hasSize(9);
        assertThat(rows)
                .filteredOn(r -> "NOT_MINE".equals(r.get("category")))
                .singleElement()
                .satisfies(
                        r ->
                                assertThat((String) r.get("evidence"))
                                        .contains("src/main/java/todo/TodoService.java"));
    }

    @Test
    void T1b_AC5_담당이_유효한데_NOT_MINE이_하나도_남지_않아도_DONE이고_owned_paths를_저장한다() {
        // NOT_MINE 둘 다 파일 1(담당 안)만 근거로 들면 버려지고 FLOW 5개가 남는다
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            list.add(
                    Map.of(
                            "category", CORE.get((i - 1) % CORE.size()),
                            "question", "질문 " + i,
                            "keyPoints", List.of("포인트"),
                            "evidence", List.of(Map.of("fileNo", 1, "lines", "L1-L2")),
                            "conceptIds", List.of()));
        }
        list.add(
                Map.of(
                        "category", "NOT_MINE",
                        "question", "담당 안 근거",
                        "keyPoints", List.of("포인트"),
                        "evidence", List.of(Map.of("fileNo", 1, "lines", "L1-L2")),
                        "conceptIds", List.of()));
        doReturn(response(objectMapper.writeValueAsString(Map.of("questions", list))))
                .when(llmClient)
                .complete(any());
        long userId = createUser("gen13");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        own(userId, analysisId, CONTROLLER_PATH);
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        assertThat(requests()).hasSize(1);
        Map<String, Object> row = interviewRow(analysisId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("owned_paths")).isNotNull();
        assertThat(questionRows(interviewId))
                .hasSize(5)
                .noneMatch(r -> "NOT_MINE".equals(r.get("category")));
    }

    @Test
    void T1b_AC6_담당을_바꿔도_저장된_ownedPaths는_그대로이고_다시_만들면_새_담당으로_만든다() throws Exception {
        doReturn(response(withNotMine())).when(llmClient).complete(any());
        long userId = createUser("gen14");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        own(userId, analysisId, CONTROLLER_PATH);
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);
        generator.generate(interviewId);
        String url = "/api/analyses/" + analysisId + "/interview";

        String servicePath = "src/main/java/todo/TodoService.java";
        jdbc.update(
                "UPDATE team_project_ownerships SET path = ? WHERE user_id = ?",
                servicePath,
                userId);

        mockMvc.perform(get(url).header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$.ownedPaths[0]").value(CONTROLLER_PATH));

        jdbc.update(
                "UPDATE analysis_interviews SET status = 'PENDING', regenerations = 1 WHERE id = ?",
                interviewId);
        generator.generate(interviewId);

        mockMvc.perform(get(url).header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$.ownedPaths[0]").value(servicePath));
        // 이번에는 파일 1(컨트롤러)이 담당 밖이라 파일 1 근거의 NOT_MINE이 남는다
        assertThat(questionRows(interviewId))
                .filteredOn(r -> "NOT_MINE".equals(r.get("category")))
                .extracting(r -> r.get("question"))
                .containsExactly("팀원 파일 1");
    }
}
