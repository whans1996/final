package com.vibenote.analysis;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** AU-1 AC16 인덱스 상한으로 뺀 파일 목록 API. */
class AnalysisExcludedFilesTest extends AnalysisTestSupport {

    private ResultActions excluded(long userId, long analysisId) throws Exception {
        return mockMvc.perform(
                get("/api/analyses/{id}/excluded-files", analysisId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    @Test
    void AU1_AC16_주인은_뺀_파일을_폴더별로_많은_순으로_받는다() throws Exception {
        long me = createUser("au1ex1", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "ex");
        jdbc.update(
                "UPDATE analyses SET dropped_files = 487, excluded_files = ? WHERE id = ?",
                "{\"total\":487,\"paths\":[\"backend/src/test/java/a/ATest.java\","
                        + "\"docs/big.md\",\"backend/src/test/java/b/BTest.java\",\"README.md\"]}",
                id);

        excluded(me, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(487))
                .andExpect(jsonPath("$.shown").value(4))
                .andExpect(jsonPath("$.groups[0].folder").value("backend/src/test"))
                .andExpect(jsonPath("$.groups[0].count").value(2))
                .andExpect(
                        jsonPath("$.groups[0].paths[1]")
                                .value("backend/src/test/java/b/BTest.java"))
                .andExpect(jsonPath("$.groups[1].folder").value(""))
                .andExpect(jsonPath("$.groups[2].folder").value("docs"));
    }

    @Test
    void AU1_AC16_AU1_전_분석은_수만_주고_뺀_파일이_없으면_0이다() throws Exception {
        long me = createUser("au1ex2", "BEGINNER");
        long old = insertAnalysis(me, "DONE", null, false, "old");
        jdbc.update("UPDATE analyses SET dropped_files = 5 WHERE id = ?", old);
        excluded(me, old)
                .andExpect(jsonPath("$.total").value(5))
                .andExpect(jsonPath("$.shown").value(0))
                .andExpect(jsonPath("$.groups.length()").value(0));

        long none = insertAnalysis(me, "DONE", null, false, "none");
        excluded(me, none).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void AU1_AC16_남의_분석은_공개여도_삭제한_분석도_404다() throws Exception {
        long owner = createUser("au1ex3", "BEGINNER");
        long other = createUser("au1ex4", "BEGINNER");
        long id = insertAnalysis(owner, "DONE", null, false, "pub");
        jdbc.update("UPDATE analyses SET is_public = TRUE, dropped_files = 1 WHERE id = ?", id);
        excluded(other, id)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));

        long deleted = insertAnalysis(owner, "DONE", null, true, "del");
        excluded(owner, deleted).andExpect(status().isNotFound());
    }
}
