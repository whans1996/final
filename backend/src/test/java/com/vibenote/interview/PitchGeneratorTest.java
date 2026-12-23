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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;

/** I-2 AC1·AC4·AC6: PENDING 소개 자료 하나를 생성기로 직접 만든다 (비동기 실행은 PitchServiceTest). */
class PitchGeneratorTest extends PitchTestSupport {

    @Autowired PitchGenerator generator;

    @MockitoSpyBean LlmClient llmClient;

    private List<LlmRequest> requests() {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(0)).complete(captor.capture());
        return captor.getAllValues();
    }

    private static LlmResponse response(String content) {
        return new LlmResponse(content, "fake", 10, 20);
    }

    /** 근거가 파일 1의 L1-L2인 정상 항목 n개. */
    private String pitch(int choices) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 1; i <= choices; i++) {
            list.add(
                    Map.of(
                            "name",
                            "기술 " + i,
                            "role",
                            "역할 " + i,
                            "alternatives",
                            List.of("대안"),
                            "tradeoff",
                            "포기 " + i,
                            "evidence",
                            List.of(Map.of("fileNo", 1, "lines", "L1-L2")),
                            "conceptIds",
                            List.of()));
        }
        return objectMapper.writeValueAsString(
                Map.of("shortScript", "새 30초", "longScript", "새 2분", "techChoices", list));
    }

    private JsonNode content(long analysisId) {
        Object raw = pitchRow(analysisId).get("content");
        return raw == null ? null : objectMapper.readTree((String) raw);
    }

    @Test
    void AC1_PENDING_자료를_분석_수준_프롬프트로_1회_불러_DONE과_내용을_저장한다() {
        long userId = createUser("pgen1");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long hidden = concept("P숨김", "HIDDEN");
        long shown = concept("P계층형", "PUBLISHED");
        link(analysisId, hidden, "숨긴 카드");
        link(analysisId, shown, "Controller가 Service를 부릅니다.");
        jdbc.update(
                "UPDATE analysis_files SET why_this_way = '서비스에 규칙을 둡니다.' WHERE analysis_id = ?"
                        + " AND path LIKE '%TodoController.java'",
                analysisId);
        long pitchId = insertPitch(analysisId, "PENDING", 0, null);

        generator.generate(pitchId);

        List<LlmRequest> requests = requests();
        assertThat(requests).hasSize(1);
        LlmRequest request = requests.get(0);
        assertThat(request.stage()).isEqualTo(LlmStage.PITCH);
        assertThat(request.level()).isEqualTo(Level.JUNIOR);
        assertThat(request.userId()).isEqualTo(userId);
        assertThat(request.analysisId()).isEqualTo(analysisId);
        assertThat(request.prompt())
                .contains("주니어 개발자")
                .contains("\"todo-app\"")
                .contains("요약: 할 일 앱")
                .contains("1. src/main/java/todo/TodoController.java [controller]")
                .contains("   왜: 서비스에 규칙을 둡니다.")
                .doesNotContain("Unselected.java")
                .contains(shown + " | I1A-P계층형 | Controller가 Service를 부릅니다.")
                .doesNotContain("I1A-P숨김")
                .contains("<<<FILE no=1 path=src/main/java/todo/TodoController.java")
                .doesNotContain("{{");

        Map<String, Object> row = pitchRow(analysisId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("error_code")).isNull();
        assertThat(row.get("generated_at")).isNotNull();
        JsonNode content = content(analysisId);
        assertThat(content.get("techChoices")).hasSize(2);
        assertThat(content.get("techChoices").get(0).get("evidence").get(0).get("fileId").asLong())
                .isEqualTo(fileIds(analysisId).get(0));
    }

    @Test
    void AC1_사용량에_stage_pitch와_user_analysis가_기록된다() {
        long userId = createUser("pgen2");
        long analysisId = analysis(userId, "DONE", "BEGINNER");
        long pitchId = insertPitch(analysisId, "PENDING", 0, null);

        generator.generate(pitchId);

        List<Map<String, Object>> logs =
                jdbc.queryForList(
                        "SELECT stage, user_id FROM llm_usage_logs WHERE analysis_id = ?",
                        analysisId);
        assertThat(logs).hasSize(1);
        assertThat((String) logs.get(0).get("stage")).isEqualTo("pitch");
        assertThat(((Number) logs.get(0).get("user_id")).longValue()).isEqualTo(userId);
        assertThat(requests().get(0).prompt()).contains("입문자");
    }

    @Test
    void AC1_main_fixture로_기술_선택_2개가_DONE이_된다() throws IOException {
        String fixture =
                Files.readString(
                        Path.of("src/main/resources/llm-fixtures/pitch.json"),
                        StandardCharsets.UTF_8);
        doReturn(response(fixture)).when(llmClient).complete(any());
        long userId = createUser("pgen3");
        long analysisId = analysis(userId, "DONE", "SENIOR");
        long pitchId = insertPitch(analysisId, "PENDING", 0, null);

        generator.generate(pitchId);

        assertThat(pitchRow(analysisId).get("status")).isEqualTo("DONE");
        assertThat(content(analysisId).get("techChoices")).hasSize(2);
    }

    @Test
    void AC4_JSON이_아니면_1회_다시_묻고_두_번_다_틀리면_FAILED_LLM_502이며_내용이_없다() {
        doReturn(response("not json")).when(llmClient).complete(any());
        long userId = createUser("pgen4");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long pitchId = insertPitch(analysisId, "PENDING", 0, null);

        generator.generate(pitchId);

        assertThat(requests()).hasSize(2);
        Map<String, Object> row = pitchRow(analysisId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("LLM_502");
        assertThat(row.get("content")).isNull();
    }

    @Test
    void AC4_항목이_2개_미만이면_다시_묻고_두번째가_맞으면_DONE이다() {
        doReturn(response(pitch(1)), response(pitch(3))).when(llmClient).complete(any());
        long userId = createUser("pgen5");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long pitchId = insertPitch(analysisId, "PENDING", 0, null);

        generator.generate(pitchId);

        assertThat(requests()).hasSize(2);
        assertThat(pitchRow(analysisId).get("status")).isEqualTo("DONE");
        assertThat(content(analysisId).get("techChoices")).hasSize(3);
    }

    @Test
    void AC4_LLM_503이면_재시도_없이_FAILED_LLM_503() {
        doThrow(new BusinessException(ErrorCode.LLM_503)).when(llmClient).complete(any());
        long userId = createUser("pgen6");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long pitchId = insertPitch(analysisId, "PENDING", 0, null);

        generator.generate(pitchId);

        assertThat(requests()).hasSize(1);
        assertThat(pitchRow(analysisId).get("error_code")).isEqualTo("LLM_503");
    }

    @Test
    void AC6_다시_만들기가_성공하면_내용을_바꾸고_실패하면_이전_내용을_두고_DONE이다() {
        long userId = createUser("pgen7");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long pitchId =
                insertPitch(
                        analysisId,
                        "PENDING",
                        1,
                        null,
                        contentJson(fileIds(analysisId).get(0), null));
        doReturn(response(pitch(2))).when(llmClient).complete(any());

        generator.generate(pitchId);

        assertThat(pitchRow(analysisId).get("status")).isEqualTo("DONE");
        assertThat(content(analysisId).get("shortScript").asString()).isEqualTo("새 30초");

        jdbc.update("UPDATE analysis_pitches SET status = 'PENDING' WHERE id = ?", pitchId);
        doReturn(response("not json")).when(llmClient).complete(any());

        generator.generate(pitchId);

        Map<String, Object> row = pitchRow(analysisId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("error_code")).isEqualTo("LLM_502");
        assertThat(content(analysisId).get("shortScript").asString()).isEqualTo("새 30초");
        // 형식 오류는 유료 호출이 끝난 실패라 횟수를 돌려주지 않는다
        assertThat(row.get("regenerations")).isEqualTo(1);

        // 공급자 장애면 이전 내용을 두고 횟수도 돌려준다 (면접 질문 #473과 같음)
        jdbc.update("UPDATE analysis_pitches SET status = 'PENDING' WHERE id = ?", pitchId);
        doThrow(new BusinessException(ErrorCode.LLM_503)).when(llmClient).complete(any());

        generator.generate(pitchId);

        row = pitchRow(analysisId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("error_code")).isEqualTo("LLM_503");
        assertThat(content(analysisId).get("shortScript").asString()).isEqualTo("새 30초");
        assertThat(row.get("regenerations")).isEqualTo(0);
    }

    @Test
    void AC10_서버_재시작이면_처음_만들던_것은_FAILED_다시_만들던_것은_이전_내용으로_돌아간다(
            @Autowired PitchSaveService saveService) {
        long userId = createUser("pgen8");
        long pending = analysis(userId, "DONE", "JUNIOR");
        long done = analysis(userId, "DONE", "JUNIOR");
        long again = analysis(userId, "DONE", "JUNIOR");
        insertPitch(pending, "PENDING", 0, null);
        insertPitch(again, "PENDING", 1, null, contentJson(fileIds(again).get(0), null));
        insertPitch(done, "DONE", 0, null, contentJson(fileIds(done).get(0), null));

        assertThat(saveService.failInterrupted()).isGreaterThanOrEqualTo(1);

        Map<String, Object> row = pitchRow(pending);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_500");
        assertThat(row.get("content")).isNull();
        Map<String, Object> reverted = pitchRow(again);
        assertThat(reverted.get("status")).isEqualTo("DONE");
        assertThat(reverted.get("error_code")).isEqualTo("ANALYSIS_500");
        assertThat(reverted.get("content")).isNotNull();
        assertThat(reverted.get("regenerations")).isEqualTo(0);
        assertThat(pitchRow(done).get("status")).isEqualTo("DONE");
    }
}
