package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * P-1b AC10: 증분 분석의 면접 프롬프트에 이번 버전에서 바뀐 선별 파일을 넣는다 (docs/specs/P-1b-incremental-reanalysis.md 6절).
 * 응답은 mock fixture 그대로다.
 */
class InterviewChangedFilesTest extends InterviewTestSupport {

    private static final String SECTION = "## 이번 버전에서 바뀐 파일";

    @Autowired InterviewGenerator generator;

    @MockitoSpyBean LlmClient llmClient;

    private String interviewPrompt(long analysisId) {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(0)).complete(captor.capture());
        return captor.getAllValues().stream()
                .filter(r -> r.stage() == LlmStage.INTERVIEW)
                .filter(r -> Long.valueOf(analysisId).equals(r.analysisId()))
                .reduce((a, b) -> b)
                .map(LlmRequest::prompt)
                .orElseThrow();
    }

    /** "바뀐 파일" 절의 목록 (규칙 줄 전까지). */
    private static String section(String prompt) {
        int start = prompt.indexOf(SECTION);
        assertThat(start).as("바뀐 파일 절").isNotNegative();
        int from = start + SECTION.length();
        // 같은 절 안의 규칙 줄은 목록이 아니다
        int end = prompt.indexOf("\n(규칙)", from);
        return prompt.substring(from, end < 0 ? prompt.length() : end);
    }

    /** 분석에 기준 버전을 붙인다 (분석의 프로젝트에 버전 1을 만든다). */
    private void markIncremental(long analysisId) {
        jdbc.update(
                "INSERT INTO project_versions (project_id, number) SELECT project_id, 1 FROM"
                        + " analyses WHERE id = ?",
                analysisId);
        jdbc.update(
                "UPDATE analyses a JOIN project_versions v ON v.project_id = a.project_id AND"
                        + " v.number = 1 SET a.base_version_id = v.id WHERE a.id = ?",
                analysisId);
        jdbc.update(
                "UPDATE analysis_files SET change_type = 'UNCHANGED' WHERE analysis_id = ?",
                analysisId);
    }

    private void change(long analysisId, String pathSuffix, String changeType) {
        jdbc.update(
                "UPDATE analysis_files SET change_type = ? WHERE analysis_id = ? AND path LIKE ?",
                changeType,
                analysisId,
                "%" + pathSuffix);
    }

    @Test
    void AC10_바뀐_선별_파일을_중요도순으로_넣고_미선별_파일은_뺀다() {
        long userId = createUser("p1b10");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        markIncremental(analysisId);
        change(analysisId, "TodoController.java", "MODIFIED"); // 중요도 90
        change(analysisId, "TodoService.java", "ADDED"); // 중요도 80
        change(analysisId, "Unselected.java", "ADDED"); // 미선별
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        String prompt = interviewPrompt(analysisId);
        String section = section(prompt);
        assertThat(section)
                .contains("src/main/java/todo/TodoController.java (바뀜)")
                .contains("src/main/java/todo/TodoService.java (새 파일)")
                .doesNotContain("Unselected.java")
                .doesNotContain("(없음)");
        assertThat(section.indexOf("TodoController.java"))
                .isLessThan(section.indexOf("TodoService.java"));
        assertThat(prompt).contains("1~2개는 이 파일들을 근거(evidence)로 삼아");
    }

    @Test
    void AC10_기준이_없거나_바뀐_선별_파일이_없으면_없음이다() {
        long userId = createUser("p1b10none");
        long first = analysis(userId, "DONE", "JUNIOR"); // 기준 없음
        long same = analysis(userId, "DONE", "JUNIOR");
        markIncremental(same); // 기준은 있지만 모두 UNCHANGED
        change(same, "Unselected.java", "ADDED"); // 미선별만 바뀜

        generator.generate(insertInterview(first, "PENDING", 0, null));
        generator.generate(insertInterview(same, "PENDING", 0, null));

        assertThat(section(interviewPrompt(first)).strip()).isEqualTo("(없음)");
        assertThat(section(interviewPrompt(same)).strip()).isEqualTo("(없음)");
    }

    @Test
    void AC10_바뀐_선별_파일은_20개까지만_넣는다() {
        long userId = createUser("p1b10cap");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        for (int i = 0; i < 22; i++) {
            insertFile(
                    analysisId,
                    "src/main/java/todo/Added%02d.java".formatted(i),
                    "service",
                    50 - i,
                    true,
                    "class A {}");
        }
        markIncremental(analysisId);
        change(analysisId, "/Added%", "ADDED");
        long interviewId = insertInterview(analysisId, "PENDING", 0, null);

        generator.generate(interviewId);

        String section = section(interviewPrompt(analysisId));
        assertThat(section).contains("Added00.java (새 파일)").contains("Added19.java (새 파일)");
        assertThat(section).doesNotContain("Added20.java").doesNotContain("Added21.java");
    }
}
