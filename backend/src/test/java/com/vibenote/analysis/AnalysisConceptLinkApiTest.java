package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-7b 개념 연결 숨기기·직접 연결 (docs/specs/WP-7-learning-loop.md AC28, I4). 카드·연결을 직접 넣고 API로 바꾼다. 숨긴 연결은
 * 개념 탭(남·주인 기본 목록)·카드 상세 등장 위치에서 빠지고, 주인만 {@code hiddenConcepts}로 본다.
 */
class AnalysisConceptLinkApiTest extends AnalysisTestSupport {

    @AfterEach
    void cleanUpConcepts() {
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'wp7b28-%'");
    }

    private long insertConcept(String name, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source,"
                        + " wish_count, avg_rating) VALUES (?, 'spring', 'BEGINNER', '요약', ?,"
                        + " 'SEED', 3, 4.5)",
                name,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long insertFile(long analysisId, String path) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash) VALUES (?, ?,"
                        + " 'service', SHA2(?, 256))",
                analysisId,
                path,
                TestBlobs.put(jdbc, "class X {}"));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void link(long analysisId, long conceptId, Long fileId) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, context_note)"
                        + " VALUES (?, ?, ?, '쓰입니다.')",
                analysisId,
                conceptId,
                fileId);
    }

    private void makePublic(long analysisId) {
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", analysisId);
    }

    private ResultActions hide(long userId, long analysisId, long conceptId, boolean hidden)
            throws Exception {
        return mockMvc.perform(
                patch("/api/analyses/{id}/concepts/{conceptId}", analysisId, conceptId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hidden\":" + hidden + "}"));
    }

    private ResultActions add(long userId, long analysisId, String json) throws Exception {
        return mockMvc.perform(
                post("/api/analyses/{id}/concepts", analysisId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json));
    }

    private ResultActions tab(Long userId, long analysisId) throws Exception {
        var request = get("/api/analyses/{id}/concepts", analysisId);
        if (userId != null) {
            request.header(HttpHeaders.AUTHORIZATION, bearer(userId));
        }
        return mockMvc.perform(request).andExpect(status().isOk());
    }

    // ── 숨기기 ──

    @Test
    void WP7_AC28_주인이_숨기면_개념_탭에서_빠지고_주인에게만_숨긴_연결로_보인다() throws Exception {
        long owner = createUser("wp7b28a", "JUNIOR");
        long other = createUser("wp7b28b", "JUNIOR");
        long id = insertAnalysis(owner, "DONE", null, false, "todo-app");
        makePublic(id);
        long a = insertConcept("wp7b28-A", "PUBLISHED");
        long b = insertConcept("wp7b28-B", "PUBLISHED");
        link(id, a, null);
        link(id, b, null);

        hide(owner, id, a, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].concept.id").value(b))
                .andExpect(jsonPath("$.items[0].source").value("AI"))
                .andExpect(jsonPath("$.hiddenConcepts", hasSize(1)))
                .andExpect(jsonPath("$.hiddenConcepts[0].conceptId").value(a))
                .andExpect(jsonPath("$.hiddenConcepts[0].name").value("wp7b28-A"));

        tab(other, id)
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].concept.id").value(b))
                .andExpect(jsonPath("$.hiddenConcepts", hasSize(0)));
        tab(null, id).andExpect(jsonPath("$.hiddenConcepts", hasSize(0)));

        // 되살리기
        hide(owner, id, a, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.hiddenConcepts", hasSize(0)));
    }

    @Test
    void WP7_AC28_숨긴_연결은_카드_상세_등장_위치에서_빠진다() throws Exception {
        long owner = createUser("wp7b28c", "JUNIOR");
        long id = insertAnalysis(owner, "DONE", null, false, "todo-app");
        long a = insertConcept("wp7b28-A", "PUBLISHED");
        link(id, a, insertFile(id, "svc/A.java"));

        mockMvc.perform(
                        get("/api/concepts/{id}", a)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appearances", hasSize(1)));

        hide(owner, id, a, true).andExpect(status().isOk());

        mockMvc.perform(
                        get("/api/concepts/{id}", a)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appearances", hasSize(0)));
    }

    @Test
    void WP7_AC28_주인이_아니면_404_ANALYSIS_404이고_연결이_없으면_404_CONCEPT_404() throws Exception {
        long owner = createUser("wp7b28d", "JUNIOR");
        long other = createUser("wp7b28e", "JUNIOR");
        long id = insertAnalysis(owner, "DONE", null, false, "todo-app");
        makePublic(id);
        long a = insertConcept("wp7b28-A", "PUBLISHED");
        long notLinked = insertConcept("wp7b28-B", "PUBLISHED");
        link(id, a, null);

        hide(other, id, a, true)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        add(other, id, "{\"conceptId\":" + notLinked + "}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        hide(owner, id, notLinked, true)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CONCEPT_404"));
        mockMvc.perform(
                        patch("/api/analyses/{id}/concepts/{conceptId}", id, a)
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
    }

    // ── 직접 연결 ──

    @Test
    void WP7_AC28_공개_카드를_직접_연결하면_201이고_MANUAL로_보인다() throws Exception {
        long owner = createUser("wp7b28f", "JUNIOR");
        long id = insertAnalysis(owner, "DONE", null, false, "todo-app");
        long file = insertFile(id, "web/A.java");
        long a = insertConcept("wp7b28-A", "PUBLISHED");

        add(owner, id, "{\"conceptId\":" + a + ",\"fileId\":" + file + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].concept.id").value(a))
                .andExpect(jsonPath("$.items[0].source").value("MANUAL"))
                .andExpect(jsonPath("$.items[0].fileId").value(file))
                .andExpect(jsonPath("$.items[0].filePath").value("web/A.java"));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT source FROM analysis_concepts WHERE analysis_id = ? AND"
                                        + " concept_id = ?",
                                String.class,
                                id,
                                a))
                .isEqualTo("MANUAL");
    }

    @Test
    void WP7_AC28_이미_연결됐으면_409_비공개_카드면_404_다른_분석_파일이면_400() throws Exception {
        long owner = createUser("wp7b28g", "JUNIOR");
        long id = insertAnalysis(owner, "DONE", null, false, "todo-app");
        long otherAnalysis = insertAnalysis(owner, "DONE", null, false, "other");
        long otherFile = insertFile(otherAnalysis, "x/X.java");
        long linked = insertConcept("wp7b28-A", "PUBLISHED");
        long draft = insertConcept("wp7b28-B", "DRAFT");
        long fresh = insertConcept("wp7b28-C", "PUBLISHED");
        link(id, linked, null);

        add(owner, id, "{\"conceptId\":" + linked + "}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_022"));
        // 숨긴 연결도 이미 연결된 것이다 (되살리기는 PATCH)
        hide(owner, id, linked, true).andExpect(status().isOk());
        add(owner, id, "{\"conceptId\":" + linked + "}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_022"));
        add(owner, id, "{\"conceptId\":" + draft + "}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CONCEPT_404"));
        add(owner, id, "{\"conceptId\":" + fresh + ",\"fileId\":" + otherFile + "}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_001"));
        add(owner, id, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
    }

    @Test
    void WP7_AC28_끝나지_않은_분석에는_직접_연결할_수_없다() throws Exception {
        long owner = createUser("wp7b28h", "JUNIOR");
        long id = insertAnalysis(owner, "EXPLAINING", null, false, "todo-app");
        long a = insertConcept("wp7b28-A", "PUBLISHED");

        add(owner, id, "{\"conceptId\":" + a + "}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_023"));
    }
}
