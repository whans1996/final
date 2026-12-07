package com.vibenote.analysis;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestProjects;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * WP-4 AC20 같은 커밋·같은 수준 안내 (docs/specs/WP-4-analysis-request.md). 같은 커밋이면 FETCHING이 같은 버전 행에
 * 붙이므로(P-1a {@code versionFor}) 같은 프로젝트·버전·수준의 이전 DONE 분석(미삭제)을 찾는다. 분석은 막지 않는다.
 */
class AnalysisSameCommitTest extends AnalysisTestSupport {

    private static final String URL = "https://github.com/octo/same-commit";
    private static final String SHA = "a".repeat(40);

    private long version(long projectId, int number, String sha) {
        jdbc.update(
                "INSERT INTO project_versions (project_id, number, commit_sha) VALUES (?, ?, ?)",
                projectId,
                number,
                sha);
        return jdbc.queryForObject(
                "SELECT id FROM project_versions WHERE project_id = ? AND number = ?",
                Long.class,
                projectId,
                number);
    }

    private long analysis(
            long userId, long projectId, Long versionId, String level, String status) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, project_version_id, source_type,"
                        + " source_url, project_name, title, level, status, progress, created_at)"
                        + " VALUES (?, ?, ?, 'URL', ?, 'same-commit', 'same-commit', ?, ?, ?, ?)",
                userId,
                projectId,
                versionId,
                URL,
                level,
                status,
                status.equals("DONE") ? 100 : 40,
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    @Test
    void AC20_같은_커밋_같은_수준의_이전_DONE_분석이_있으면_상태와_상세에_그_ID를_준다() throws Exception {
        long userId = createUser("wp4ac20", "JUNIOR");
        long project = TestProjects.url(jdbc, userId, URL);
        long v1 = version(project, 1, SHA);
        long previous = analysis(userId, project, v1, "JUNIOR", "DONE");
        long current = analysis(userId, project, v1, "JUNIOR", "EXPLAINING");

        mockMvc.perform(
                        get("/api/analyses/{id}/status", current)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sameCommitAnalysisId").value(previous));
        mockMvc.perform(get("/api/analyses/{id}", current).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sameCommitAnalysisId").value(previous));
        // 이전 분석 자신에게는 더 이전 것이 없다
        mockMvc.perform(get("/api/analyses/{id}", previous).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sameCommitAnalysisId").doesNotExist());
    }

    @Test
    void AC20_수준이_다르거나_커밋이_다르거나_이전_분석이_삭제됐으면_null이다() throws Exception {
        long userId = createUser("wp4ac20n", "JUNIOR");
        long project = TestProjects.url(jdbc, userId, URL);
        long v1 = version(project, 1, SHA);
        long v2 = version(project, 2, "b".repeat(40));
        analysis(userId, project, v1, "SENIOR", "DONE");
        long deleted = analysis(userId, project, v1, "JUNIOR", "DONE");
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);
        analysis(userId, project, v1, "JUNIOR", "FAILED");
        long otherCommit = analysis(userId, project, v2, "JUNIOR", "EXPLAINING");
        long current = analysis(userId, project, v1, "JUNIOR", "EXPLAINING");

        for (long id : new long[] {otherCommit, current}) {
            mockMvc.perform(
                            get("/api/analyses/{id}/status", id)
                                    .header("Authorization", bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.sameCommitAnalysisId").doesNotExist());
        }
    }

    @Test
    void AC20_간이_모드로_끝난_이전_분석은_설명을_재사용하지_않으므로_세지_않는다() throws Exception {
        long userId = createUser("wp4ac20l", "JUNIOR");
        long project = TestProjects.url(jdbc, userId, URL);
        long v1 = version(project, 1, SHA);
        long lite = analysis(userId, project, v1, "JUNIOR", "DONE");
        // 증분 기준(VersionCompareMapper findBase)처럼 성공한 Ollama 호출이 있으면 간이 모드다
        jdbc.update(
                "INSERT INTO llm_usage_logs (analysis_id, stage, provider, model, success)"
                        + " VALUES (?, 'file', 'ollama', 'm', TRUE)",
                lite);
        long current = analysis(userId, project, v1, "JUNIOR", "EXPLAINING");

        mockMvc.perform(
                        get("/api/analyses/{id}/status", current)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sameCommitAnalysisId").doesNotExist());
    }

    @Test
    void AC20_주인이_아니면_공개_분석이어도_이전_분석_ID를_주지_않는다() throws Exception {
        long userId = createUser("wp4ac20o", "JUNIOR");
        long viewer = createUser("wp4ac20v", "JUNIOR");
        long project = TestProjects.url(jdbc, userId, URL);
        long v1 = version(project, 1, SHA);
        analysis(userId, project, v1, "JUNIOR", "DONE");
        long current = analysis(userId, project, v1, "JUNIOR", "DONE");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", current);

        mockMvc.perform(
                        get("/api/analyses/{id}/status", current)
                                .header("Authorization", bearer(viewer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sameCommitAnalysisId").doesNotExist());
        mockMvc.perform(get("/api/analyses/{id}", current).header("Authorization", bearer(viewer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sameCommitAnalysisId").doesNotExist());
        // 비회원도 같다
        mockMvc.perform(get("/api/analyses/{id}", current))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sameCommitAnalysisId").doesNotExist());
    }

    @Test
    void AC20_커밋_정보가_없는_버전이나_ZIP이면_null이다() throws Exception {
        long userId = createUser("wp4ac20z", "JUNIOR");
        long project = TestProjects.url(jdbc, userId, URL);
        long noCommit = version(project, 1, null);
        analysis(userId, project, noCommit, "JUNIOR", "DONE");
        long current = analysis(userId, project, noCommit, "JUNIOR", "EXPLAINING");
        long zip = insertAnalysis(userId, "EXPLAINING", null, false, "zip");

        for (long id : new long[] {current, zip}) {
            mockMvc.perform(
                            get("/api/analyses/{id}/status", id)
                                    .header("Authorization", bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.sameCommitAnalysisId").doesNotExist());
        }
    }
}
