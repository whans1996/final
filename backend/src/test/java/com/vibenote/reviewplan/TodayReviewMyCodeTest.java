package com.vibenote.reviewplan;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/**
 * NU-3 AC3: 오늘 복습 항목의 {@code myCode} = 이 개념이 내 분석에 나온 가장 최근 분석의 첫 위치 (F-10 등장 위치와 같은 규칙,
 * docs/specs/NU-3-ux-cleanup.md 2.1·3절). 오늘 = 2026-11-20.
 */
class TodayReviewMyCodeTest extends ReviewPlanTestSupport {

    /** 3줄 파일. */
    private static final String THREE_LINES = "class A {\n  void run() {}\n}\n";

    private long analysis(
            long userId, String title, String status, LocalDateTime at, boolean deleted) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, created_at, deleted_at) VALUES (?, ?, 'ZIP', 'proj', ?,"
                        + " 'JUNIOR', ?, ?, IF(?, NOW(), NULL))",
                userId,
                TestProjects.zip(jdbc, userId),
                title,
                status,
                at,
                deleted);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long file(long analysisId, String path) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash) VALUES (?, ?,"
                        + " 'service', SHA2(?, 256))",
                analysisId,
                path,
                TestBlobs.put(jdbc, THREE_LINES));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void link(long analysisId, long conceptId, Long fileId, String hint) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, line_hint,"
                        + " context_note) VALUES (?, ?, ?, ?, '쓰임')",
                analysisId,
                conceptId,
                fileId,
                hint);
    }

    private ResultActions today(long userId) throws Exception {
        return mockMvc.perform(
                get("/api/review-plans/today").header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    @Test
    void AC3_내_분석_가운데_가장_최근_분석의_첫_위치를_myCode로_준다() throws Exception {
        long me = createUser("nu3ac3a");
        long other = createUser("nu3ac3b");
        long concept = insertConcept("f15-test-nu3-A", "PUBLISHED");
        insertTodo(me, concept, "2026-11-20");

        long older = analysis(me, "옛 분석", "DONE", FIXED_NOW.minusDays(3), false);
        link(older, concept, file(older, "src/Old.java"), "L1-L2");
        long latest = analysis(me, "studymate", "DONE", FIXED_NOW.minusDays(1), false);
        long latestFile = file(latest, "src/main/java/JwtProvider.java");
        link(latest, concept, latestFile, "L2-L3");
        // 더 최근이지만 남의 분석·삭제한 분석·진행 중 분석은 보지 않는다
        long others = analysis(other, "남", "DONE", FIXED_NOW.minusHours(1), false);
        link(others, concept, file(others, "src/Other.java"), "L1");
        long deleted = analysis(me, "삭제", "DONE", FIXED_NOW.minusHours(2), true);
        link(deleted, concept, null, "L1");
        long running = analysis(me, "진행", "EXPLAINING", FIXED_NOW.minusHours(3), false);
        link(running, concept, file(running, "src/Run.java"), "L1");

        today(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].myCode.analysisId").value(latest))
                .andExpect(jsonPath("$.items[0].myCode.analysisTitle").value("studymate"))
                .andExpect(jsonPath("$.items[0].myCode.fileId").value(latestFile))
                .andExpect(
                        jsonPath("$.items[0].myCode.filePath")
                                .value("src/main/java/JwtProvider.java"))
                .andExpect(jsonPath("$.items[0].myCode.startLine").value(2))
                .andExpect(jsonPath("$.items[0].myCode.endLine").value(3));
    }

    @Test
    void AC3_줄이_파일_밖이면_줄만_null이고_내_분석에_나온_적이_없으면_myCode가_null이다() throws Exception {
        long me = createUser("nu3ac3c");
        long outside = insertConcept("f15-test-nu3-B", "PUBLISHED");
        long never = insertConcept("f15-test-nu3-C", "PUBLISHED");
        insertTodo(me, outside, "2026-11-19");
        insertTodo(me, never, "2026-11-20");

        long an = analysis(me, "분석", "DONE", FIXED_NOW.minusDays(1), false);
        long f = file(an, "src/A.java");
        link(an, outside, f, "L5-L9");

        today(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].concept.id").value(outside))
                .andExpect(jsonPath("$.items[0].myCode.analysisId").value(an))
                .andExpect(jsonPath("$.items[0].myCode.fileId").value(f))
                .andExpect(jsonPath("$.items[0].myCode.filePath").value("src/A.java"))
                .andExpect(jsonPath("$.items[0].myCode.startLine").value(nullValue()))
                .andExpect(jsonPath("$.items[0].myCode.endLine").value(nullValue()))
                .andExpect(jsonPath("$.items[1].concept.id").value(never))
                .andExpect(jsonPath("$.items[1].myCode").value(nullValue()));
    }
}
