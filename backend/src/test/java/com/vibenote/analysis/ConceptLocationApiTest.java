package com.vibenote.analysis;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * WP-5 AC3 개념 등장 위치의 startLine·endLine·grade (docs/specs/WP-5-code-map.md). 분석 개념 탭과 카드 상세 "내 코드 등장
 * 위치"에 같은 판정이 붙는다. lineHint 글자는 그대로 둔다.
 */
class ConceptLocationApiTest extends AnalysisTestSupport {

    /** 120줄 (끝 줄바꿈 포함). */
    private static final String CODE_120 = "x\n".repeat(120);

    @AfterEach
    void cleanUpConcepts() {
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'wp5-test-%'");
    }

    private long insertConcept(String name) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source,"
                        + " wish_count, avg_rating) VALUES (?, 'spring', 'BEGINNER', '요약',"
                        + " 'PUBLISHED', 'SEED', 0, 0)",
                name);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long insertFile(long analysisId, String path, String content) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash) VALUES (?, ?,"
                        + " 'service', SHA2(?, 256))",
                analysisId,
                path,
                TestBlobs.put(jdbc, content));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void link(long analysisId, long conceptId, Long fileId, String hint) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, line_hint)"
                        + " VALUES (?, ?, ?, ?)",
                analysisId,
                conceptId,
                fileId,
                hint);
    }

    @Test
    void WP5_AC3_분석_개념_탭과_카드_상세_등장_위치에_줄_판정이_붙는다() throws Exception {
        long userId = createUser("wp5ac3", "JUNIOR");
        long id = insertAnalysis(userId, "DONE", null, false, "todo-app");
        long file = insertFile(id, "svc/A.java", CODE_120);
        long inside = insertConcept("wp5-test-안");
        long outside = insertConcept("wp5-test-밖");
        long broken = insertConcept("wp5-test-형식");
        long noFile = insertConcept("wp5-test-파일없음");
        link(id, inside, file, "L12-L30");
        link(id, outside, file, "L118-L140");
        link(id, broken, file, "12줄 근처");
        link(id, noFile, null, "L1");

        mockMvc.perform(
                        get("/api/analyses/{id}/concepts", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].concept.id").value(inside))
                .andExpect(jsonPath("$.items[0].lineHint").value("L12-L30"))
                .andExpect(jsonPath("$.items[0].startLine").value(12))
                .andExpect(jsonPath("$.items[0].endLine").value(30))
                .andExpect(jsonPath("$.items[0].grade").value("CODE"))
                .andExpect(jsonPath("$.items[1].concept.id").value(outside))
                .andExpect(jsonPath("$.items[1].lineHint").value("L118-L140"))
                .andExpect(jsonPath("$.items[1].startLine").isEmpty())
                .andExpect(jsonPath("$.items[1].endLine").isEmpty())
                .andExpect(jsonPath("$.items[1].grade").value("AI"))
                .andExpect(jsonPath("$.items[2].concept.id").value(broken))
                .andExpect(jsonPath("$.items[2].grade").value("AI"))
                .andExpect(jsonPath("$.items[3].concept.id").value(noFile))
                .andExpect(jsonPath("$.items[3].startLine").isEmpty())
                .andExpect(jsonPath("$.items[3].grade").value("AI"));

        mockMvc.perform(
                        get("/api/concepts/{id}", inside)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appearances[0].lineHint").value("L12-L30"))
                .andExpect(jsonPath("$.appearances[0].startLine").value(12))
                .andExpect(jsonPath("$.appearances[0].endLine").value(30))
                .andExpect(jsonPath("$.appearances[0].grade").value("CODE"));
        mockMvc.perform(
                        get("/api/concepts/{id}", outside)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appearances[0].startLine").isEmpty())
                .andExpect(jsonPath("$.appearances[0].grade").value("AI"));
    }

    @Test
    void WP5_AC3_파일_줄_수는_끝_줄바꿈과_상관없이_세고_빈_파일은_0줄이다() throws Exception {
        long userId = createUser("wp5ac3b", "JUNIOR");
        long id = insertAnalysis(userId, "DONE", null, false, "todo-app");
        long noNewline = insertFile(id, "svc/A.java", "a\nb");
        long newline = insertFile(id, "svc/B.java", "a\nb\n");
        long empty = insertFile(id, "svc/C.java", "");
        link(id, insertConcept("wp5-test-끝줄"), noNewline, "L2");
        link(id, insertConcept("wp5-test-끝줄바꿈"), newline, "L2");
        link(id, insertConcept("wp5-test-넘침"), newline, "L3");
        link(id, insertConcept("wp5-test-빈파일"), empty, "L1");

        mockMvc.perform(
                        get("/api/analyses/{id}/concepts", id)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].grade").value("CODE"))
                .andExpect(jsonPath("$.items[1].grade").value("CODE"))
                .andExpect(jsonPath("$.items[2].grade").value("AI"))
                .andExpect(jsonPath("$.items[3].grade").value("AI"));
    }
}
