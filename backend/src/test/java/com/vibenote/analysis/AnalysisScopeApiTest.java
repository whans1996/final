package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.dto.CreateAnalysisRequest;
import com.vibenote.analysis.fetch.SourceScope;
import com.vibenote.analysis.project.ProjectService;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockPart;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;

/**
 * WP-4 AC22·AC23 브랜치·하위 폴더 (docs/specs/WP-4-analysis-request.md). 주소 + 브랜치 + 폴더 조합이 프로젝트를 구분한다. 버전은
 * FETCHING에서 정하므로 파이프라인은 실행하지 않는다 ({@code AnalysisProjectRequestTest}와 같은 mock 구성).
 */
class AnalysisScopeApiTest extends AnalysisTestSupport {

    private static final String TODO = "https://github.com/octo/todo-app";

    @MockitoBean AnalysisPipeline pipeline;

    private static MockPart part(String name, String value) {
        return new MockPart(name, value.getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartHttpServletRequestBuilder url(long userId, String... parts) {
        MockMultipartHttpServletRequestBuilder builder =
                (MockMultipartHttpServletRequestBuilder)
                        multipart("/api/analyses")
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                                .part(part("sourceUrl", TODO))
                                .part(part("consent", "true"));
        for (int i = 0; i < parts.length; i += 2) {
            builder.part(part(parts[i], parts[i + 1]));
        }
        return builder;
    }

    private JsonNode accepted(MockMultipartHttpServletRequestBuilder builder) throws Exception {
        String body =
                mockMvc.perform(builder)
                        .andExpect(status().isAccepted())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(body);
    }

    private Map<String, Object> project(long id) {
        return jdbc.queryForMap(
                "SELECT name, source_ref, source_subdir FROM projects WHERE id = ?", id);
    }

    @Test
    void AC23_주소_브랜치_폴더_조합마다_프로젝트가_따로_생기고_같은_조합은_같은_프로젝트다() throws Exception {
        long userId = createUser("wp4ac23", "JUNIOR");

        JsonNode base = accepted(url(userId));
        JsonNode dev = accepted(url(userId, "branch", "dev"));
        JsonNode backend = accepted(url(userId, "subdir", "/backend/"));
        JsonNode devAgain = accepted(url(userId, "branch", "dev"));

        long baseProject = base.get("projectId").asLong();
        long devProject = dev.get("projectId").asLong();
        long backendProject = backend.get("projectId").asLong();
        assertThat(java.util.Set.of(baseProject, devProject, backendProject)).hasSize(3);
        assertThat(devAgain.get("projectId").asLong()).isEqualTo(devProject);

        assertThat(project(baseProject))
                .containsEntry("name", "todo-app")
                .containsEntry("source_ref", "")
                .containsEntry("source_subdir", "");
        assertThat(project(devProject))
                .containsEntry("name", "todo-app (dev)")
                .containsEntry("source_ref", "dev");
        assertThat(project(backendProject))
                .containsEntry("name", "todo-app / backend")
                .containsEntry("source_subdir", "backend");

        long devAnalysis = dev.get("analysisId").asLong();
        assertThat(analysisRow(devAnalysis))
                .containsEntry("source_ref", "dev")
                .containsEntry("source_subdir", "")
                .containsEntry("title", "todo-app (dev)");
        mockMvc.perform(
                        get("/api/analyses/{id}", backend.get("analysisId").asLong())
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceRef").doesNotExist())
                .andExpect(jsonPath("$.sourceSubdir").value("backend"));
        mockMvc.perform(
                        get("/api/projects/{id}", devProject)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceRef").value("dev"))
                .andExpect(jsonPath("$.sourceSubdir").doesNotExist());
    }

    @Test
    void AC23_브랜치와_폴더는_대소문자를_구분한다() throws Exception {
        long userId = createUser("wp4ac23c", "JUNIOR");

        long lower = accepted(url(userId, "branch", "feature")).get("projectId").asLong();
        long upper = accepted(url(userId, "branch", "Feature")).get("projectId").asLong();
        long api = accepted(url(userId, "subdir", "api")).get("projectId").asLong();
        long apiUpper = accepted(url(userId, "subdir", "API")).get("projectId").asLong();

        assertThat(java.util.Set.of(lower, upper, api, apiUpper)).hasSize(4);
        assertThat(project(upper)).containsEntry("source_ref", "Feature");
        // projectId로 들어온 요청도 같은 기준이다 (Java equals와 DB 비교가 어긋나지 않는다)
        accepted(url(userId, "projectId", String.valueOf(upper), "branch", "Feature"));
    }

    @Test
    void AC23_projectId의_조합과_다르면_400_details_projectId다() throws Exception {
        long userId = createUser("wp4ac23p", "JUNIOR");
        long devProject = accepted(url(userId, "branch", "dev")).get("projectId").asLong();

        mockMvc.perform(url(userId, "projectId", String.valueOf(devProject)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.projectId").value(ProjectService.SCOPE_MISMATCH));
        accepted(url(userId, "projectId", String.valueOf(devProject), "branch", "dev"));
    }

    @Test
    void AC22_형식이_틀리면_400_details_branch_subdir다() throws Exception {
        long userId = createUser("wp4ac22f", "JUNIOR");

        mockMvc.perform(url(userId, "branch", "a..b", "subdir", "../etc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.branch").value(SourceScope.BRANCH_INVALID))
                .andExpect(jsonPath("$.details.subdir").value(SourceScope.SUBDIR_INVALID));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM analyses WHERE user_id = ?",
                                Long.class,
                                userId))
                .isZero();
    }

    @Test
    void AC22_ZIP에_브랜치를_보내면_400이고_폴더는_분석에_남긴다() throws Exception {
        long userId = createUser("wp4ac22z", "JUNIOR");
        MockMultipartFile file =
                new MockMultipartFile("file", "todo.zip", "application/zip", sampleZip());

        mockMvc.perform(
                        multipart("/api/analyses")
                                .file(file)
                                .part(part("consent", "true"))
                                .part(part("branch", "dev"))
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.details.branch").value(CreateAnalysisRequest.BRANCH_WITH_ZIP));

        JsonNode zip =
                objectMapper.readTree(
                        mockMvc.perform(
                                        multipart("/api/analyses")
                                                .file(file)
                                                .part(part("consent", "true"))
                                                .part(part("subdir", "backend"))
                                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                                .andExpect(status().isAccepted())
                                .andReturn()
                                .getResponse()
                                .getContentAsString());
        assertThat(analysisRow(zip.get("analysisId").asLong()))
                .containsEntry("source_subdir", "backend")
                .containsEntry("source_ref", "");
    }

    @Test
    void AC23_재실행은_같은_조합을_쓴다() throws Exception {
        long userId = createUser("wp4ac23r", "JUNIOR");
        JsonNode dev = accepted(url(userId, "branch", "dev", "subdir", "backend"));
        long failed = dev.get("analysisId").asLong();
        jdbc.update("UPDATE analyses SET status = 'FAILED' WHERE id = ?", failed);

        JsonNode rerun =
                objectMapper.readTree(
                        mockMvc.perform(
                                        post("/api/analyses/{id}/rerun", failed)
                                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                                .andExpect(status().isAccepted())
                                .andReturn()
                                .getResponse()
                                .getContentAsString());

        assertThat(rerun.get("projectId").asLong()).isEqualTo(dev.get("projectId").asLong());
        assertThat(analysisRow(rerun.get("analysisId").asLong()))
                .containsEntry("source_ref", "dev")
                .containsEntry("source_subdir", "backend");
    }
}
