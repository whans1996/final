package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** WP-11 U16 프로젝트 삭제·합치기 (docs/specs/WP-11-qa-search.md AC6~AC10). 데이터는 SQL로 직접 넣는다. */
class ProjectDeleteMergeTest extends AnalysisTestSupport {

    private long project(long userId, String url) {
        jdbc.update(
                "INSERT INTO projects (user_id, source_type, source_url, name) VALUES (?, 'URL', ?,"
                        + " SUBSTRING_INDEX(?, '/', -1))",
                userId,
                url,
                url);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM projects WHERE user_id = ?", Long.class, userId);
    }

    private long version(long projectId, int number, String sha, LocalDateTime createdAt) {
        jdbc.update(
                "INSERT INTO project_versions (project_id, number, commit_sha, created_at) VALUES"
                        + " (?, ?, ?, ?)",
                projectId,
                number,
                sha,
                createdAt);
        return jdbc.queryForObject(
                "SELECT id FROM project_versions WHERE project_id = ? AND number = ?",
                Long.class,
                projectId,
                number);
    }

    private long analysis(
            long userId, long projectId, Long versionId, String status, String title) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, project_version_id, source_type,"
                        + " project_name, title, level, status) VALUES (?, ?, ?, 'URL', 'repo', ?,"
                        + " 'BEGINNER', ?)",
                userId,
                projectId,
                versionId,
                title,
                status);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    private void file(long analysisId) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash) VALUES (?,"
                        + " 'A.java', 'controller', SHA2(?, 256))",
                analysisId,
                TestBlobs.put(jdbc, "class A {}"));
    }

    private ResultActions deleteProject(long userId, long id) throws Exception {
        return mockMvc.perform(
                delete("/api/projects/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private ResultActions merge(long userId, long id, long target) throws Exception {
        return mockMvc.perform(
                post("/api/projects/{id}/merge", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetProjectId\":" + target + "}"));
    }

    private ResultActions detail(long userId, long id) throws Exception {
        return mockMvc.perform(
                get("/api/projects/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private long count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    @Test
    void AC6_프로젝트를_지우면_안의_분석이_모두_지워지고_프로젝트가_사라진다() throws Exception {
        long me = createUser("wp11prj1", "BEGINNER");
        long p = project(me, "https://github.com/me/shop");
        long v1 = version(p, 1, null, LocalDateTime.of(2026, 12, 1, 10, 0));
        long a1 = analysis(me, p, v1, "DONE", "a1");
        long a2 = analysis(me, p, v1, "FAILED", "a2");
        long a3 = analysis(me, p, v1, "DONE", "a3");
        file(a1);
        long kept = analysis(me, project(me, "https://github.com/me/other"), null, "DONE", "keep");

        deleteProject(me, p).andExpect(status().isNoContent());

        assertThat(
                        count(
                                "SELECT COUNT(*) FROM analyses WHERE id IN (?, ?, ?) AND deleted_at"
                                        + " IS NOT NULL",
                                a1,
                                a2,
                                a3))
                .isEqualTo(3);
        assertThat(count("SELECT COUNT(*) FROM analysis_files WHERE analysis_id = ?", a1)).isZero();
        assertThat(count("SELECT COUNT(*) FROM analyses WHERE id = ? AND deleted_at IS NULL", kept))
                .isEqualTo(1);
        detail(me, p)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROJECT_404"));
    }

    @Test
    void AC7_진행_중인_분석이_있으면_지우기_합치기가_409이고_아무것도_바뀌지_않는다() throws Exception {
        long me = createUser("wp11prj2", "BEGINNER");
        long p = project(me, "https://github.com/me/a");
        long done = analysis(me, p, null, "DONE", "done");
        analysis(me, p, null, "EXPLAINING", "running");
        long q = project(me, "https://github.com/me/b");
        long other = analysis(me, q, null, "DONE", "b");

        deleteProject(me, p)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROJECT_409"));
        merge(me, p, q)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROJECT_409"));
        merge(me, q, p)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROJECT_409"));

        assertThat(count("SELECT COUNT(*) FROM analyses WHERE id = ? AND deleted_at IS NULL", done))
                .isEqualTo(1);
        assertThat(count("SELECT project_id FROM analyses WHERE id = ?", other)).isEqualTo(q);
    }

    @Test
    void AC8_남의_프로젝트나_없는_프로젝트는_404() throws Exception {
        long me = createUser("wp11prj3", "BEGINNER");
        long stranger = createUser("wp11prj4", "BEGINNER");
        long mine = project(me, "https://github.com/me/a");
        analysis(me, mine, null, "DONE", "a");
        long theirs = project(stranger, "https://github.com/them/a");
        analysis(stranger, theirs, null, "DONE", "t");
        long emptied = project(me, "https://github.com/me/gone");
        analysis(me, emptied, null, "DONE", "gone");
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE project_id = ?", emptied);

        deleteProject(me, theirs)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROJECT_404"));
        deleteProject(me, 999_999_999L).andExpect(status().isNotFound());
        deleteProject(me, emptied).andExpect(status().isNotFound());
        merge(me, mine, theirs)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROJECT_404"));
        merge(me, theirs, mine).andExpect(status().isNotFound());
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM analyses WHERE project_id = ? AND deleted_at"
                                        + " IS NULL",
                                theirs))
                .isEqualTo(1);
    }

    @Test
    void AC9_합치면_분석과_버전이_대상으로_옮겨지고_번호를_만든_시각_순으로_다시_매긴다() throws Exception {
        long me = createUser("wp11prj5", "BEGINNER");
        String same = "5555555555555555555555555555555555555555";
        long a = project(me, "https://github.com/me/zip-copy");
        long a1 =
                version(
                        a,
                        1,
                        "1111111111111111111111111111111111111111",
                        LocalDateTime.of(2026, 12, 1, 9, 0));
        long a2 = version(a, 2, same, LocalDateTime.of(2026, 12, 3, 9, 0));
        long b = project(me, "https://github.com/me/shop");
        long b1 =
                version(
                        b,
                        1,
                        "2222222222222222222222222222222222222222",
                        LocalDateTime.of(2026, 12, 2, 9, 0));
        long b2 = version(b, 2, same, LocalDateTime.of(2026, 12, 4, 9, 0));
        long fromA1 = analysis(me, a, a1, "DONE", "A 첫 분석");
        long fromA2 = analysis(me, a, a2, "DONE", "A 같은 커밋");
        jdbc.update("UPDATE analyses SET base_version_id = ? WHERE id = ?", a1, fromA2);
        long deletedInA = analysis(me, a, a1, "DONE", "A 지운 분석");
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deletedInA);
        analysis(me, b, b1, "DONE", "B 첫 분석");
        analysis(me, b, b2, "DONE", "B 같은 커밋");

        merge(me, a, b)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(b))
                .andExpect(jsonPath("$.versions[*].number").value(contains(3, 2, 1)))
                .andExpect(jsonPath("$.analyses.length()").value(4));

        assertThat(count("SELECT COUNT(*) FROM projects WHERE id = ?", a)).isZero();
        detail(me, a).andExpect(status().isNotFound());
        assertThat(count("SELECT number FROM project_versions WHERE id = ?", a1)).isEqualTo(1);
        assertThat(count("SELECT number FROM project_versions WHERE id = ?", b1)).isEqualTo(2);
        assertThat(count("SELECT number FROM project_versions WHERE id = ?", b2)).isEqualTo(3);
        assertThat(count("SELECT COUNT(*) FROM project_versions WHERE id = ?", a2)).isZero();
        assertThat(count("SELECT project_version_id FROM analyses WHERE id = ?", fromA2))
                .isEqualTo(b2);
        assertThat(count("SELECT base_version_id FROM analyses WHERE id = ?", fromA2))
                .isEqualTo(a1);
        assertThat(count("SELECT project_id FROM analyses WHERE id = ?", fromA1)).isEqualTo(b);
        assertThat(count("SELECT project_id FROM analyses WHERE id = ?", deletedInA)).isEqualTo(b);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT title FROM analyses WHERE id = ?", String.class, fromA1))
                .isEqualTo("A 첫 분석");
    }

    @Test
    void AC10_원본과_대상이_같으면_400() throws Exception {
        long me = createUser("wp11prj6", "BEGINNER");
        long p = project(me, "https://github.com/me/a");
        analysis(me, p, null, "DONE", "a");

        merge(me, p, p)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        mockMvc.perform(
                        post("/api/projects/{id}/merge", p)
                                .header(HttpHeaders.AUTHORIZATION, bearer(me))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
