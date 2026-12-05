package com.vibenote.job;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** WP-8 AC9~AC11 {@code GET /api/analyses/{id}/job-focus} (규칙 기반, LLM 없음). */
class AnalysisJobFocusApiTest extends JobTestSupport {

    long owner;
    long analysis;
    long f1;
    long f2;
    long f3;
    long c1;
    long c4;

    /**
     * AC9 픽스처: c1(f1, SQL활용), c2(f1, 화면 구현), c3(f2, 연결 없음), c4(f3, 데이터 입출력 구현), 초안 c5(f1, SQL활용).
     */
    private void fixture() {
        clearLinks();
        owner = createUser("wp8focus");
        setDesiredJob(owner, "DB");
        analysis = insertAnalysis(owner, "DONE", false);
        f1 = insertFile(analysis, "a/UserMapper.xml");
        f2 = insertFile(analysis, "b/Main.java");
        f3 = insertFile(analysis, "c/UserDao.java");
        c1 = insertConcept("wp8-focus-c1", "PUBLISHED");
        long c2 = insertConcept("wp8-focus-c2", "PUBLISHED");
        long c3 = insertConcept("wp8-focus-c3", "PUBLISHED");
        c4 = insertConcept("wp8-focus-c4", "PUBLISHED");
        long c5 = insertConcept("wp8-focus-c5", "DRAFT");
        link(c1, SQL_USE);
        link(c2, SCREEN);
        link(c4, DATA_IO);
        link(c5, SQL_USE);
        linkAnalysis(analysis, c1, f1);
        linkAnalysis(analysis, c2, f1);
        linkAnalysis(analysis, c3, f2);
        linkAnalysis(analysis, c4, f3);
        linkAnalysis(analysis, c5, f1);
    }

    private ResultActions focus(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request);
    }

    private MockHttpServletRequestBuilder req(long analysisId, String query) {
        return get("/api/analyses/" + analysisId + "/job-focus" + query);
    }

    private MockHttpServletRequestBuilder as(long userId, MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, bearer(userId));
    }

    @Test
    void AC9_희망_직무_능력단위에_걸린_개념과_파일과_능력단위만_준다() throws Exception {
        fixture();
        focus(as(owner, req(analysis, "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job.code").value("DB"))
                .andExpect(jsonPath("$.job.subClass").value("DB엔지니어링"))
                .andExpect(jsonPath("$.concepts", hasSize(2)))
                .andExpect(jsonPath("$.concepts[0].conceptId").value(c1))
                .andExpect(jsonPath("$.concepts[0].name").value("wp8-focus-c1"))
                .andExpect(jsonPath("$.concepts[0].fileId").value(f1))
                .andExpect(jsonPath("$.concepts[0].filePath").value("a/UserMapper.xml"))
                .andExpect(jsonPath("$.concepts[0].lineHint").value("L1-L5"))
                .andExpect(jsonPath("$.concepts[0].units[*].code").value(contains(SQL_USE)))
                .andExpect(jsonPath("$.concepts[0].units[0].name").value("SQL활용"))
                .andExpect(jsonPath("$.concepts[1].conceptId").value(c4))
                .andExpect(jsonPath("$.files[*].fileId").value(contains((int) f1, (int) f3)))
                .andExpect(jsonPath("$.files[0].path").value("a/UserMapper.xml"))
                .andExpect(jsonPath("$.files[0].conceptCount").value(1))
                .andExpect(jsonPath("$.units[*].code").value(contains(DATA_IO, SQL_USE)))
                .andExpect(jsonPath("$.units[0].conceptCount").value(1));
    }

    @Test
    void AC10_파일은_개념_많은_순_개념은_경로와_이름_순_능력단위는_개념_많은_순이다() throws Exception {
        fixture();
        long c6 = insertConcept("wp8-focus-c0", "PUBLISHED");
        link(c6, DB_IMPL, SQL_USE);
        linkAnalysis(analysis, c6, f3);

        focus(as(owner, req(analysis, "")))
                .andExpect(jsonPath("$.files[*].fileId").value(contains((int) f3, (int) f1)))
                .andExpect(jsonPath("$.files[0].conceptCount").value(2))
                .andExpect(
                        jsonPath("$.concepts[*].name")
                                .value(contains("wp8-focus-c1", "wp8-focus-c0", "wp8-focus-c4")))
                .andExpect(
                        jsonPath("$.concepts[1].units[*].code").value(contains(DB_IMPL, SQL_USE)))
                .andExpect(jsonPath("$.units[*].code").value(contains(SQL_USE, DATA_IO, DB_IMPL)))
                .andExpect(jsonPath("$.units[0].conceptCount").value(2));
    }

    @Test
    void AC11_job_파라미터가_있으면_그_직무로_보고_비회원도_공개_분석이면_된다() throws Exception {
        fixture();
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", analysis);
        // 비회원 + job=UI_UX: 화면 구현(c2)만 걸린다 (UI_UX 환승역)
        focus(req(analysis, "?job=UI_UX"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job.code").value("UI_UX"))
                .andExpect(jsonPath("$.concepts[*].name").value(contains("wp8-focus-c2")));
        // 희망 직무 DB인 회원도 job이 있으면 그 직무다
        focus(as(owner, req(analysis, "?job=UI_UX")))
                .andExpect(jsonPath("$.job.code").value("UI_UX"));
    }

    @Test
    void AC11_비회원이거나_희망_직무가_없으면_빈_응답() throws Exception {
        fixture();
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", analysis);
        focus(req(analysis, ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job").doesNotExist())
                .andExpect(jsonPath("$.concepts", hasSize(0)))
                .andExpect(jsonPath("$.files", hasSize(0)))
                .andExpect(jsonPath("$.units", hasSize(0)));
        long viewer = createUser("wp8focus-v");
        focus(as(viewer, req(analysis, "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job").doesNotExist());
    }

    @Test
    void AC11_job이_6종_밖이면_400_볼_수_없는_분석은_404() throws Exception {
        fixture();
        focus(as(owner, req(analysis, "?job=BACKEND")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.job").isNotEmpty());
        // 비공개 남의 분석: job이 있어도 없어도 404
        long viewer = createUser("wp8focus-x");
        setDesiredJob(viewer, "DB");
        focus(as(viewer, req(analysis, "")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        focus(req(analysis, "?job=DB")).andExpect(status().isNotFound());
        focus(req(analysis, "")).andExpect(status().isNotFound());
    }
}
