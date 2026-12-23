package com.vibenote.analysis;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import org.junit.jupiter.api.Test;

/**
 * WP-4 AC18 앞부분만 읽은 파일 (docs/specs/WP-4-analysis-request.md). 선별 파일의 원문이 {@code
 * explain.max-file-chars} (6,000자)보다 길면 목록·단건에 {@code truncated: true}, {@code aiReadChars:
 * 6000}이다. 길이는 프롬프트를 자르는 기준({@code String.length()}, UTF-16)과 같게 센다.
 */
class AnalysisFileTruncatedTest extends AnalysisTestSupport {

    private long insertFile(long analysisId, String path, String content, boolean selected) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, ?, 'other', SHA2(?, 256), ?)",
                analysisId,
                path,
                TestBlobs.put(jdbc, content),
                selected);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_files WHERE analysis_id = ?", Long.class, analysisId);
    }

    private long doneAnalysis(long userId) {
        long id = insertAnalysis(userId, "DONE", null, false, "todo-app");
        jdbc.update("UPDATE analyses SET progress = 100 WHERE id = ?", id);
        return id;
    }

    @Test
    void AC18_6000자보다_긴_선별_파일은_목록과_단건에서_truncated다() throws Exception {
        long userId = createUser("wp4ac18", "JUNIOR");
        long id = doneAnalysis(userId);
        long longFile = insertFile(id, "Long.java", "a".repeat(6001), true);
        long exact = insertFile(id, "Exact.java", "b".repeat(6000), true);

        mockMvc.perform(get("/api/analyses/{id}/files", id).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].path").value("Long.java"))
                .andExpect(jsonPath("$[0].truncated").value(true))
                .andExpect(jsonPath("$[0].aiReadChars").value(6000))
                .andExpect(jsonPath("$[1].path").value("Exact.java"))
                .andExpect(jsonPath("$[1].truncated").value(false))
                .andExpect(jsonPath("$[1].aiReadChars").doesNotExist());

        mockMvc.perform(
                        get("/api/analyses/{id}/files/{fileId}", id, longFile)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.truncated").value(true))
                .andExpect(jsonPath("$.aiReadChars").value(6000));
        mockMvc.perform(
                        get("/api/analyses/{id}/files/{fileId}", id, exact)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.truncated").value(false))
                .andExpect(jsonPath("$.aiReadChars").doesNotExist());
    }

    @Test
    void AC18_길이는_UTF_16_단위로_세어_프롬프트_자르기와_같다() throws Exception {
        long userId = createUser("wp4ac18u", "JUNIOR");
        long id = doneAnalysis(userId);
        // 이모지 3,000개 = 코드 포인트 3,000개지만 String.length()는 6,000을 넘는다 (😀는 UTF-16 2단위)
        insertFile(id, "Emoji.java", "😀".repeat(3000) + "x", true);

        mockMvc.perform(get("/api/analyses/{id}/files", id).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].truncated").value(true));
    }

    @Test
    void AC18_선별_밖_파일은_길어도_항상_false다() throws Exception {
        long userId = createUser("wp4ac18o", "JUNIOR");
        long id = doneAnalysis(userId);
        insertFile(id, "Selected.java", "class S {}", true);
        long other = insertFile(id, "Other.java", "c".repeat(7000), false);

        mockMvc.perform(
                        get("/api/analyses/{id}/files", id)
                                .param("selected", "false")
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].path").value("Other.java"))
                .andExpect(jsonPath("$[0].truncated").value(false));
        mockMvc.perform(
                        get("/api/analyses/{id}/files/{fileId}", id, other)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.truncated").value(false))
                .andExpect(jsonPath("$.aiReadChars").doesNotExist());
    }
}
