package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.explain.FileExplanation;
import com.vibenote.common.TestBlobs;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** WP-4 AC7 진행 기록: 설명이 저장된 선별 파일 경로를 저장 순서로 (docs/specs/WP-4-analysis-request.md). */
class AnalysisStatusRecentFilesTest extends AnalysisTestSupport {

    @Autowired AnalysisService analysisService;

    private long file(
            long analysisId, String path, boolean selected, String summary, LocalDateTime at) {
        String hash = TestBlobs.put(jdbc, "class " + path + " {}");
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected,"
                        + " summary, explained_at) VALUES (?, ?, 'service', SHA2(?, 256), ?, ?, ?)",
                analysisId,
                path,
                hash,
                selected,
                summary,
                at);
        return jdbc.queryForObject(
                "SELECT id FROM analysis_files WHERE analysis_id = ? AND path = ?",
                Long.class,
                analysisId,
                path);
    }

    private ResultActions getStatus(long userId, long id) throws Exception {
        return mockMvc.perform(
                get("/api/analyses/" + id + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    @Test
    void AC7_EXPLAINING_중이면_설명이_저장된_선별_파일_경로를_저장_순서로_준다() throws Exception {
        long me = createUser("wp4ac7", "JUNIOR");
        long id = insertAnalysis(me, "EXPLAINING", null, false, "todo");
        LocalDateTime t = LocalDateTime.now(KST).withNano(0).minusHours(1);
        file(id, "b/Second.java", true, "둘째", t.plusSeconds(2));
        file(id, "a/First.java", true, "첫째(재사용)", t);
        file(id, "c/Pending.java", true, null, null);
        file(id, "d/NotSelected.java", false, null, null);
        long third = file(id, "e/Third.java", true, null, null);

        getStatus(me, id)
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.recentFiles").value(contains("a/First.java", "b/Second.java")))
                .andExpect(jsonPath("$.explainedFileCount").value(2));

        // 파이프라인이 묶음을 저장하면 저장 시각이 남아 뒤에 붙는다
        analysisService.saveFileExplanations(id, List.of(new FileExplanation(third, "역할", "셋째")));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT explained_at IS NOT NULL FROM analysis_files WHERE id = ?",
                                Boolean.class,
                                third))
                .isTrue();
        getStatus(me, id)
                .andExpect(
                        jsonPath("$.recentFiles")
                                .value(contains("a/First.java", "b/Second.java", "e/Third.java")));
    }

    @Test
    void AC7_EXPLAINING_전이나_끝난_분석은_빈_배열이다() throws Exception {
        long me = createUser("wp4ac7e", "JUNIOR");
        long selecting = insertAnalysis(me, "SELECTING", null, false, "selecting");
        file(selecting, "A.java", true, null, null);
        long done = insertAnalysis(me, "DONE", null, false, "done");
        file(done, "B.java", true, "설명", LocalDateTime.of(2026, 12, 6, 14, 0));

        getStatus(me, selecting).andExpect(jsonPath("$.recentFiles").isEmpty());
        getStatus(me, done).andExpect(jsonPath("$.recentFiles").isEmpty());
    }
}
