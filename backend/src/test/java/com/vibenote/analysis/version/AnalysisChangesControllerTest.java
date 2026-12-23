package com.vibenote.analysis.version;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import com.vibenote.common.security.JwtTokenProvider;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

/**
 * P-1b "바뀐 부분" API와 상세의 기준 버전 번호 (docs/specs/P-1b-incremental-reanalysis.md AC8·AC9·AC11). 비교 결과 행을
 * 직접 넣고 응답만 본다 (비교·복사는 BaseAnalysisSelectionTest·IncrementalPipelineTest).
 */
class AnalysisChangesControllerTest extends VersionTestSupport {

    private static final String SHA = "9f2c4e1a7b3d5f60812c9e4a1b2c3d4e5f607182";

    @Autowired JwtTokenProvider tokenProvider;

    @AfterEach
    void cleanUpConcepts() {
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'p1b-api-%'");
    }

    private String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    private ResultActions changes(long userId, long analysisId) throws Exception {
        return mockMvc.perform(
                get("/api/analyses/{id}/changes", analysisId)
                        .header("Authorization", bearer(userId)));
    }

    private long concept(String name, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'security', 'JUNIOR', '요약', ?, 'SEED')",
                name,
                status);
        return jdbc.queryForObject("SELECT id FROM concepts WHERE name = ?", Long.class, name);
    }

    private long changedFile(
            long analysisId,
            String path,
            String changeType,
            boolean selected,
            Integer importance,
            boolean reused) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, importance,"
                    + " content_hash, role, summary, change_type, explanation_reused) VALUES (?, ?,"
                    + " 'service', ?, ?, SHA2(?, 256), ?, ?, ?, ?)",
                analysisId,
                path,
                selected,
                importance,
                TestBlobs.put(jdbc, "x"),
                selected ? "역할 " + path : null,
                selected ? "설명" : null,
                changeType,
                reused);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    private void link(long analysisId, long conceptId, Long fileId, Boolean newInVersion) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, line_hint,"
                        + " context_note, new_in_version) VALUES (?, ?, ?, 'L12-L40', '토큰 발급', ?)",
                analysisId,
                conceptId,
                fileId,
                newInVersion);
    }

    private record Fixture(long me, long base, long mine, long addedFileId) {}

    /** v1(기준, 커밋 있음) → v2(DONE, 비교 결과 저장됨). */
    private Fixture fixture(String name) {
        long me = createUser(name);
        long project = zipProject(me);
        long v1 = version(project, 1);
        jdbc.update(
                "UPDATE project_versions SET commit_sha = ?, commit_message = 'feat: 할 일 목록',"
                        + " committed_at = '2026-11-27 09:40:00' WHERE id = ?",
                SHA,
                v1);
        long base = analysis(me, project, v1, "JUNIOR", "DONE");
        long mine = analysis(me, project, version(project, 2), "JUNIOR", "DONE");
        jdbc.update(
                "UPDATE analyses SET base_analysis_id = ?, base_version_id = ?, removed_files = 1,"
                        + " removed_paths = '[\"src/Gone.java\"]' WHERE id = ?",
                base,
                v1,
                mine);
        long added = changedFile(mine, "src/Added.java", "ADDED", true, 20, false);
        changedFile(mine, "src/Changed.java", "MODIFIED", true, 30, false);
        changedFile(mine, "src/test/AddedTest.java", "ADDED", false, null, false);
        changedFile(mine, "src/Same.java", "UNCHANGED", true, 10, true);
        changedFile(mine, "README.md", "UNCHANGED", false, null, false);
        link(mine, concept("p1b-api-JWT", "PUBLISHED"), added, true);
        link(mine, concept("p1b-api-숨김", "HIDDEN"), added, true);
        link(mine, concept("p1b-api-DI", "PUBLISHED"), null, false);
        return new Fixture(me, base, mine, added);
    }

    @Test
    void AC8_기준_버전_개수_요약_바뀐_파일_지워진_경로_새_개념을_준다() throws Exception {
        Fixture f = fixture("ac8");

        changes(f.me(), f.mine())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base.analysisId").value(f.base()))
                .andExpect(jsonPath("$.base.versionNumber").value(1))
                .andExpect(jsonPath("$.base.commitSha").value(SHA))
                .andExpect(jsonPath("$.base.commitMessage").value("feat: 할 일 목록"))
                .andExpect(jsonPath("$.base.committedAt").value("2026-11-27T09:40:00+09:00"))
                .andExpect(jsonPath("$.summary.added").value(2))
                .andExpect(jsonPath("$.summary.modified").value(1))
                .andExpect(jsonPath("$.summary.removed").value(1))
                .andExpect(jsonPath("$.summary.unchanged").value(2))
                .andExpect(jsonPath("$.summary.reusedExplanations").value(1))
                .andExpect(jsonPath("$.summary.newExplanations").value(2))
                // 선별 파일 먼저 중요도 내림차순, 그다음 경로 오름차순
                .andExpect(
                        jsonPath("$.files[*].path")
                                .value(
                                        contains(
                                                "src/Changed.java",
                                                "src/Added.java",
                                                "src/test/AddedTest.java")))
                .andExpect(jsonPath("$.files[1].fileId").value(f.addedFileId()))
                .andExpect(jsonPath("$.files[1].change").value("ADDED"))
                .andExpect(jsonPath("$.files[1].selected").value(true))
                .andExpect(jsonPath("$.files[1].explanationReused").value(false))
                .andExpect(jsonPath("$.files[1].role").value("역할 src/Added.java"))
                .andExpect(jsonPath("$.files[2].selected").value(false))
                .andExpect(jsonPath("$.files[2].role").value(nullValue()))
                .andExpect(jsonPath("$.removedPaths").value(contains("src/Gone.java")))
                .andExpect(jsonPath("$.removedPathsTruncated").value(false))
                // 숨긴 카드와 새로 생기지 않은 개념은 뺀다
                .andExpect(jsonPath("$.newConcepts", hasSize(1)))
                .andExpect(jsonPath("$.newConcepts[0].name").value("p1b-api-JWT"))
                .andExpect(jsonPath("$.newConcepts[0].category").value("security"))
                .andExpect(jsonPath("$.newConcepts[0].fileId").value(f.addedFileId()))
                .andExpect(jsonPath("$.newConcepts[0].lineHint").value("L12-L40"))
                .andExpect(jsonPath("$.newConcepts[0].contextNote").value("토큰 발급"));
    }

    @Test
    void AC8_기준_분석이_지금_삭제됐으면_analysisId만_null이고_지워진_경로가_잘렸으면_알린다() throws Exception {
        Fixture f = fixture("ac8del");
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", f.base());
        String paths =
                IntStream.range(0, 200)
                        .mapToObj(i -> "\"gone/F%03d.java\"".formatted(i))
                        .collect(Collectors.joining(",", "[", "]"));
        jdbc.update(
                "UPDATE analyses SET removed_files = 205, removed_paths = ? WHERE id = ?",
                paths,
                f.mine());

        changes(f.me(), f.mine())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base.analysisId").value(nullValue()))
                .andExpect(jsonPath("$.base.versionNumber").value(1))
                .andExpect(jsonPath("$.summary.removed").value(205))
                .andExpect(jsonPath("$.removedPaths", hasSize(200)))
                .andExpect(jsonPath("$.removedPathsTruncated").value(true));
    }

    @Test
    void AC9_기준이_없으면_base_null과_빈_결과를_준다() throws Exception {
        long me = createUser("ac9none");
        long project = zipProject(me);
        long mine = analysis(me, project, version(project, 1), "JUNIOR", "DONE");
        changedFile(mine, "src/A.java", null, true, 10, false);

        changes(me, mine)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base").value(nullValue()))
                .andExpect(jsonPath("$.summary.added").value(0))
                .andExpect(jsonPath("$.summary.unchanged").value(0))
                .andExpect(jsonPath("$.summary.reusedExplanations").value(0))
                .andExpect(jsonPath("$.summary.newExplanations").value(0))
                .andExpect(jsonPath("$.files", hasSize(0)))
                .andExpect(jsonPath("$.removedPaths", hasSize(0)))
                .andExpect(jsonPath("$.removedPathsTruncated").value(false))
                .andExpect(jsonPath("$.newConcepts", hasSize(0)));
    }

    @Test
    void AC9_DONE이_아니면_409_CHANGES_409() throws Exception {
        long me = createUser("ac9run");
        long project = zipProject(me);
        long mine = analysis(me, project, version(project, 1), "JUNIOR", "EXPLAINING");

        changes(me, mine)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CHANGES_409"));
    }

    @Test
    void AC9_남의_분석_공개_분석_없는_분석_삭제한_분석은_404() throws Exception {
        Fixture f = fixture("ac9owner");
        long other = createUser("ac9other");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", f.mine());

        changes(other, f.mine())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        changes(f.me(), 999_999_999L).andExpect(status().isNotFound());
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", f.mine());
        changes(f.me(), f.mine()).andExpect(status().isNotFound());
    }

    @Test
    void AC11_분석_상세에_기준_버전_번호가_있고_공개_조회에도_같은_값을_준다() throws Exception {
        Fixture f = fixture("ac11");
        long other = createUser("ac11other");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", f.mine());

        mockMvc.perform(get("/api/analyses/{id}", f.mine()).header("Authorization", bearer(f.me())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseVersionNumber").value(1));
        mockMvc.perform(get("/api/analyses/{id}", f.mine()).header("Authorization", bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseVersionNumber").value(1));
        mockMvc.perform(get("/api/analyses/{id}", f.base()).header("Authorization", bearer(f.me())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseVersionNumber").value(nullValue()));
    }
}
