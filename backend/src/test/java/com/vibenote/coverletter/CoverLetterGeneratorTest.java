package com.vibenote.coverletter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * WP-9 AC4·AC12: PENDING 검증 하나를 생성기로 직접 처리해, LLM 형식 오류·실패가 실제 경로로 FAILED와 원문 삭제로 이어지는지 본다 (리뷰 반영:
 * 저장 서비스를 직접 부르지 않는다). 로그에도 원문 문장이 없어야 한다.
 */
@ExtendWith(OutputCaptureExtension.class)
class CoverLetterGeneratorTest extends CoverLetterTestSupport {

    @Autowired CoverLetterGenerator generator;

    @MockitoSpyBean LlmClient llmClient;

    private static LlmResponse response(String content) {
        return new LlmResponse(content, "fake", 10, 20);
    }

    private long pending(String user) {
        long userId = createUser(user);
        long analysisId = analysis(userId, "DONE");
        return insertCheck(
                userId,
                analysisId,
                "PENDING",
                null,
                false,
                TEXT,
                null,
                LocalDateTime.now(KST).withNano(0));
    }

    private void assertNoOriginalIn(CapturedOutput output) {
        assertThat(output.getAll()).doesNotContain("등록 API를 직접 만들었습니다").doesNotContain("매일 코드 리뷰");
    }

    @Test
    void AC4_LLM이_두_번_모두_형식_오류면_FAILED_LLM_502이고_원문을_지우며_로그에_원문이_없다(CapturedOutput output) {
        long id = pending("cgen1");
        doReturn(response("{ 형식이 아님 " + TEXT)).when(llmClient).complete(any());

        generator.generate(id);

        Map<String, Object> row = row(id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("LLM_502");
        assertThat(row.get("original_text")).isNull();
        assertThat(row.get("result")).isNull();
        assertNoOriginalIn(output);
    }

    @Test
    void AC4_LLM_호출이_실패하면_그_코드로_FAILED이고_원문을_지운다(CapturedOutput output) {
        long id = pending("cgen2");
        doThrow(new BusinessException(ErrorCode.LLM_503)).when(llmClient).complete(any());

        generator.generate(id);

        Map<String, Object> row = row(id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("LLM_503");
        assertThat(row.get("original_text")).isNull();
        assertNoOriginalIn(output);
    }

    @Test
    void AC12_claim이_원문_문장을_그대로_옮기면_두_번째에도_같을_때_FAILED이고_result에_원문이_남지_않는다(CapturedOutput output) {
        long id = pending("cgen3");
        List<Map<String, Object>> sentences =
                List.of(
                        sentence(1, "할 일 등록 API 구현"),
                        sentence(2, "서비스 트랜잭션으로 한 번에 저장"),
                        sentence(3, "팀원과 매일 코드 리뷰를 하며 구조를 맞췄습니다"));
        List<Map<String, Object>> questions = List.of(question(1), question(2), question(3));
        String copied =
                objectMapper.writeValueAsString(
                        Map.of(
                                "sentences",
                                sentences,
                                "questions",
                                questions,
                                "missingStrengths",
                                List.of()));
        doReturn(response(copied)).when(llmClient).complete(any());

        generator.generate(id);

        Map<String, Object> row = row(id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("LLM_502");
        assertThat(row.get("result")).isNull();
        assertThat(row.get("original_text")).isNull();
        assertNoOriginalIn(output);
    }

    private static Map<String, Object> sentence(int no, String claim) {
        return Map.of(
                "no",
                no,
                "claim",
                claim,
                "kind",
                "NOT_CODE",
                "support",
                "NONE",
                "firstPerson",
                true,
                "evidence",
                List.of(),
                "conceptIds",
                List.of());
    }

    private static Map<String, Object> question(int sentenceNo) {
        return Map.of("sentenceNo", sentenceNo, "question", "질문 " + sentenceNo, "intent", "의도");
    }
}
