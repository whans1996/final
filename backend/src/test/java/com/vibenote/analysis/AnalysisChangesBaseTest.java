package com.vibenote.analysis;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** WP-11 K3 비교할 이전 버전 고르기·줄 차이 (docs/specs/WP-11-qa-search.md AC16·AC17). */
class AnalysisChangesBaseTest extends AnalysisTestSupport {

    @AfterEach
    void cleanUpConcepts() {
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'wp11-chg-%'");
    }

    long project(long userId, String url) {
        jdbc.update(
                "INSERT INTO projects (user_id, source_type, source_url, name) VALUES (?, 'URL', ?,"
                        + " 'p')",
                userId,
                url);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM projects WHERE user_id = ?", Long.class, userId);
    }

    long version(long projectId, int number) {
        jdbc.update(
                "INSERT INTO project_versions (project_id, number) VALUES (?, ?)",
                projectId,
                number);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    long analysis(
            long userId, long projectId, Long versionId, String level, String status, int day) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, project_version_id, source_type,"
                        + " project_name, title, level, status, created_at) VALUES (?, ?, ?, 'URL',"
                        + " 'p', 'p', ?, ?, ?)",
                userId,
                projectId,
                versionId,
                level,
                status,
                LocalDateTime.of(2026, 12, day, 10, 0));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    void file(long analysisId, String path, String content, boolean selected) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, ?, 'service', SHA2(?, 256), ?)",
                analysisId,
                path,
                TestBlobs.put(jdbc, content),
                selected);
    }

    void concept(long analysisId, String name) {
        jdbc.update(
                "INSERT IGNORE INTO concepts (name, category, difficulty, summary, status, source,"
                    + " wish_count, avg_rating) VALUES (?, 'spring', 'BEGINNER', '요약', 'PUBLISHED',"
                    + " 'SEED', 0, 0)",
                name);
        long id = jdbc.queryForObject("SELECT id FROM concepts WHERE name = ?", Long.class, name);
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)",
                analysisId,
                id);
    }

    ResultActions call(long userId, String url, Object id, String... params) throws Exception {
        MockHttpServletRequestBuilder request =
                get(url, id).header(HttpHeaders.AUTHORIZATION, bearer(userId));
        for (int i = 0; i < params.length; i += 2) request.param(params[i], params[i + 1]);
        return mockMvc.perform(request);
    }

    long me;
    long a1;
    long a2;
    long a3;
    long later;
    long elsewhere;

    void setUpVersions() {
        me = createUser("wp11chg1", "BEGINNER");
        long p = project(me, "https://github.com/me/shop");
        a1 = analysis(me, p, version(p, 1), "JUNIOR", "DONE", 1);
        a2 = analysis(me, p, version(p, 2), "BEGINNER", "DONE", 2);
        long v3 = version(p, 3);
        a3 = analysis(me, p, v3, "BEGINNER", "DONE", 3);
        jdbc.update(
                "UPDATE analyses SET base_analysis_id = ?, base_version_id = (SELECT"
                    + " project_version_id FROM (SELECT project_version_id FROM analyses WHERE id ="
                    + " ?) x) WHERE id = ?",
                a2,
                a2,
                a3);
        later = analysis(me, p, v3, "SENIOR", "DONE", 4);
        long deleted = analysis(me, p, null, "BEGINNER", "DONE", 1);
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);
        analysis(me, p, null, "BEGINNER", "FAILED", 2);
        elsewhere =
                analysis(
                        me,
                        project(me, "https://github.com/me/other"),
                        null,
                        "BEGINNER",
                        "DONE",
                        1);

        file(a1, "X.java", "a\nb\nx1\nc", true);
        file(a1, "Y.java", "y", true);
        file(a3, "X.java", "a\nb\nx3\nc", true);
        file(a3, "Z.java", "z1\nz2", false);
        concept(a1, "wp11-chg-old");
        concept(a3, "wp11-chg-old");
        concept(a3, "wp11-chg-new");
    }

    @Test
    void AC16_고른_이전_분석과_파일_해시로_비교하고_고를_수_있는_목록을_준다() throws Exception {
        setUpVersions();

        call(me, "/api/analyses/{id}/changes", a3, "base", String.valueOf(a1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base.analysisId").value(a1))
                .andExpect(jsonPath("$.base.versionNumber").value(1))
                .andExpect(jsonPath("$.summary.added").value(1))
                .andExpect(jsonPath("$.summary.modified").value(1))
                .andExpect(jsonPath("$.summary.removed").value(1))
                .andExpect(jsonPath("$.summary.unchanged").value(0))
                .andExpect(jsonPath("$.files[*].path").value(contains("X.java", "Z.java")))
                .andExpect(jsonPath("$.files[*].change").value(contains("MODIFIED", "ADDED")))
                .andExpect(jsonPath("$.removedPaths").value(contains("Y.java")))
                .andExpect(jsonPath("$.newConcepts[*].name").value(contains("wp11-chg-new")))
                .andExpect(jsonPath("$.bases[*].analysisId").value(contains((int) a2, (int) a1)))
                .andExpect(jsonPath("$.bases[1].level").value("JUNIOR"));
    }

    @Test
    void AC16_base가_없거나_저장한_기준이면_지금처럼_동작하고_bases를_더한다() throws Exception {
        setUpVersions();

        call(me, "/api/analyses/{id}/changes", a3)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base.analysisId").value(a2))
                .andExpect(jsonPath("$.bases.length()").value(2));
        call(me, "/api/analyses/{id}/changes", a1)
                .andExpect(jsonPath("$.base").doesNotExist())
                .andExpect(jsonPath("$.bases.length()").value(0));
    }

    @Test
    void AC16_늦은_분석_다른_프로젝트_분석은_400() throws Exception {
        setUpVersions();

        call(me, "/api/analyses/{id}/changes", a3, "base", String.valueOf(later))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CHANGES_400"));
        call(me, "/api/analyses/{id}/changes", a3, "base", String.valueOf(elsewhere))
                .andExpect(status().isBadRequest());
    }

    @Test
    void AC17_상세의_canCompare는_수준_버전과_관계없이_먼저_끝낸_내_분석이_있을_때만_참() throws Exception {
        setUpVersions();
        long other = createUser("wp11chg2", "BEGINNER");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", a2);
        // a2는 다른 수준(JUNIOR)의 a1만 앞에 있고 증분 기준(base_version_id)도 없다
        call(me, "/api/analyses/{id}", a2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseVersionNumber").doesNotExist())
                .andExpect(jsonPath("$.canCompare").value(true));
        // 가장 먼저 끝낸 분석, 다른 프로젝트의 하나뿐인 분석은 비교할 것이 없다
        call(me, "/api/analyses/{id}", a1).andExpect(jsonPath("$.canCompare").value(false));
        call(me, "/api/analyses/{id}", elsewhere).andExpect(jsonPath("$.canCompare").value(false));
        // 남에게는 알리지 않는다
        call(other, "/api/analyses/{id}", a2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canCompare").value(false));
    }

    @Test
    void AC17_바뀐_파일의_줄_차이를_문맥과_함께_준다() throws Exception {
        setUpVersions();

        call(
                        me,
                        "/api/analyses/{id}/changes/diff",
                        a3,
                        "path",
                        "X.java",
                        "base",
                        String.valueOf(a1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.path").value("X.java"))
                .andExpect(jsonPath("$.hunks.length()").value(1))
                .andExpect(jsonPath("$.hunks[0].oldStart").value(1))
                .andExpect(
                        jsonPath("$.hunks[0].lines[*].type")
                                .value(
                                        contains(
                                                "CONTEXT", "CONTEXT", "REMOVED", "ADDED",
                                                "CONTEXT")))
                .andExpect(jsonPath("$.hunks[0].lines[2].text").value("x1"))
                .andExpect(jsonPath("$.hunks[0].lines[3].text").value("x3"))
                .andExpect(jsonPath("$.truncated").value(false));
        call(
                        me,
                        "/api/analyses/{id}/changes/diff",
                        a3,
                        "path",
                        "Z.java",
                        "base",
                        String.valueOf(a1))
                .andExpect(jsonPath("$.hunks[0].lines[*].type").value(contains("ADDED", "ADDED")));
        call(
                        me,
                        "/api/analyses/{id}/changes/diff",
                        a3,
                        "path",
                        "없는.java",
                        "base",
                        String.valueOf(a1))
                .andExpect(status().isNotFound());
        call(me, "/api/analyses/{id}/changes/diff", a1, "path", "X.java")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CHANGES_400"));
    }
}
