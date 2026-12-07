package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * WP-4 AC19 지원 밖 파일·AC25 감지한 스택 (docs/specs/WP-4-analysis-request.md). 파이프라인을 Mock LLM으로 끝까지 돌리고 상세
 * 응답과 프롬프트 첫 줄을 본다. spy 구성은 {@code AnalysisExplainingPipelineTest}와 같게 두어 컨텍스트를 함께 쓴다.
 */
class AnalysisUnsupportedFilesApiTest extends AnalysisTestSupport {

    @Autowired AnalysisPipeline pipeline;

    @MockitoSpyBean LlmClient llmClient;

    @MockitoSpyBean AnalysisService analysisService;

    private long prepare(long userId, Map<String, String> entries) throws Exception {
        long id = insertAnalysis(userId, "FETCHING", null, false, "todo-app");
        Path tmp = tempZip(id);
        Files.createDirectories(tmp.getParent());
        Files.write(tmp, zip(entries));
        return id;
    }

    private static Map<String, String> project() {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put(
                "todo-app/backend/build.gradle",
                "dependencies { implementation 'org.springframework.boot:spring-boot-starter-web'\n"
                    + " implementation 'org.mybatis.spring.boot:mybatis-spring-boot-starter' }");
        entries.put(
                "todo-app/backend/src/main/java/com/example/TodoController.java",
                "@RestController class TodoController {}");
        entries.put(
                "todo-app/frontend/package.json",
                "{\"dependencies\":{\"react\":\"19\"},\"devDependencies\":{\"typescript\":\"5\"}}");
        entries.put("todo-app/frontend/src/App.tsx", "export default function App() {}");
        for (int i = 0; i < 12; i++) {
            entries.put("todo-app/scripts/s" + i + ".py", "print(1)");
        }
        for (int i = 0; i < 3; i++) {
            entries.put("todo-app/cmd/m" + i + ".go", "package main");
        }
        entries.put("todo-app/frontend/public/logo.png", "x");
        return entries;
    }

    @Test
    void AC19_AC25_분석이_끝나면_상세에_지원_밖_파일과_감지한_스택이_있다() throws Exception {
        long userId = createUser("wp4ac19", "JUNIOR");
        long id = prepare(userId, project());

        pipeline.run(id);

        assertThat(analysisRow(id).get("status")).isEqualTo("DONE");
        mockMvc.perform(get("/api/analyses/{id}", id).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unsupportedFiles.count").value(15))
                .andExpect(jsonPath("$.unsupportedFiles.extensions.length()").value(2))
                .andExpect(jsonPath("$.unsupportedFiles.extensions[0].ext").value("py"))
                .andExpect(jsonPath("$.unsupportedFiles.extensions[0].count").value(12))
                .andExpect(jsonPath("$.unsupportedFiles.extensions[1].ext").value("go"))
                .andExpect(jsonPath("$.unsupportedFiles.extensions[1].count").value(3))
                .andExpect(
                        jsonPath("$.stackSummary")
                                .value("Spring Boot·MyBatis 백엔드와 React·TypeScript 프런트"))
                .andExpect(jsonPath("$.sourceRef").doesNotExist())
                .andExpect(jsonPath("$.sourceSubdir").doesNotExist());
    }

    @Test
    void AC25_분석_단계_프롬프트_첫_줄에_감지한_스택이_들어간다() throws Exception {
        long userId = createUser("wp4ac25", "JUNIOR");
        long id = prepare(userId, project());

        pipeline.run(id);

        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(1)).complete(captor.capture());
        List<LlmRequest> mine =
                captor.getAllValues().stream()
                        .filter(r -> Long.valueOf(id).equals(r.analysisId()))
                        .filter(
                                r ->
                                        r.stage() == LlmStage.OVERVIEW
                                                || r.stage() == LlmStage.FILE
                                                || r.stage() == LlmStage.CONCEPT
                                                || r.stage() == LlmStage.QUIZ)
                        .toList();
        assertThat(mine).extracting(LlmRequest::stage).contains(LlmStage.OVERVIEW, LlmStage.FILE);
        assertThat(mine)
                .allSatisfy(
                        r ->
                                assertThat(r.prompt().lines().findFirst().orElseThrow())
                                        .contains(
                                                "웹 프로젝트(Spring Boot·MyBatis 백엔드와"
                                                        + " React·TypeScript 프런트)"));
    }

    @Test
    void AC19_지원_밖_파일이_없으면_count_0과_빈_목록이다() throws Exception {
        long userId = createUser("wp4ac19b", "JUNIOR");
        long id =
                prepare(
                        userId,
                        Map.of(
                                "todo-app/src/main/java/com/example/TodoController.java",
                                "class TodoController {}"));

        pipeline.run(id);

        mockMvc.perform(get("/api/analyses/{id}", id).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unsupportedFiles.count").value(0))
                .andExpect(jsonPath("$.unsupportedFiles.extensions.length()").value(0))
                .andExpect(jsonPath("$.stackSummary").value("웹 프로젝트"));
    }

    @Test
    void AC22_ZIP_하위_폴더_분석은_파이프라인이_그_폴더만_폴더_기준_경로로_읽는다() throws Exception {
        long userId = createUser("wp4ac22p", "JUNIOR");
        long id = prepare(userId, project());
        jdbc.update("UPDATE analyses SET source_subdir = 'backend' WHERE id = ?", id);

        pipeline.run(id);

        assertThat(analysisRow(id).get("status")).isEqualTo("DONE");
        List<String> paths =
                jdbc.queryForList(
                        "SELECT path FROM analysis_files WHERE analysis_id = ?", String.class, id);
        assertThat(paths)
                .contains("build.gradle", "src/main/java/com/example/TodoController.java")
                .noneMatch(path -> path.startsWith("backend/") || path.startsWith("frontend"));
        // 지원 밖 파일도 그 폴더 안만 센다 (scripts·cmd는 폴더 밖)
        mockMvc.perform(get("/api/analyses/{id}", id).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unsupportedFiles.count").value(0))
                .andExpect(jsonPath("$.sourceSubdir").value("backend"));
    }
}
