package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.search.AnalysisExportService;
import com.vibenote.common.TestBlobs;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

/** WP-11 K3 분석 Markdown 내보내기 (docs/specs/WP-11-qa-search.md AC15). */
class AnalysisExportTest extends AnalysisTestSupport {

    @AfterEach
    void cleanUpConcepts() {
        jdbc.update("DELETE FROM concepts WHERE name LIKE 'wp11-export-%'");
    }

    ResultActions export(long userId, long id) throws Exception {
        return mockMvc.perform(
                get("/api/analyses/{id}/export", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    @Test
    void AC15_내_완료_분석을_제목_개요_파일_흐름_개념_순서의_Markdown_첨부로_받는다() throws Exception {
        long me = createUser("wp11exp1", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "쇼핑몰: 주문/API");
        jdbc.update(
                "UPDATE analyses SET overview = ? WHERE id = ?",
                "{\"summary\":\"주문을 받는 API 서버\",\"techStack\":[\"Spring\"],\"layers\":[],"
                        + "\"readingOrder\":[],\"apis\":[]}",
                id);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected,"
                    + " role, summary) VALUES (?, 'src/OrderService.java', 'service', SHA2(?, 256),"
                    + " TRUE, '주문 저장', '주문을 저장한다.')",
                id,
                TestBlobs.put(jdbc, "class OrderService {}"));
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, 'hidden/Unselected.java', 'service', SHA2(?, 256), FALSE)",
                id,
                TestBlobs.put(jdbc, "class Unselected {}"));
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, summary, steps,"
                        + " created_at, updated_at) VALUES (?, 'POST /api/orders', 'DONE', '요약', ?,"
                        + " NOW(), NOW())",
                id,
                "[{\"no\":1,\"layer\":\"controller\",\"fileId\":null,\"path\":\"OrderController.java\",\"symbol\":\"OrderController.create\",\"title\":\"요청"
                    + " 받기\",\"description\":\"설명\"}]");
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source,"
                    + " wish_count, avg_rating) VALUES ('wp11-export-트랜잭션', 'spring', 'BEGINNER',"
                    + " '요약', 'PUBLISHED', 'SEED', 0, 0)");
        long concept = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)",
                id,
                concept);

        MockHttpServletResponse response =
                export(me, id).andExpect(status().isOk()).andReturn().getResponse();

        assertThat(response.getContentType()).startsWith("text/markdown");
        assertThat(response.getHeader(HttpHeaders.CONTENT_DISPOSITION))
                .contains("attachment")
                .contains("filename*=UTF-8''")
                .doesNotContain("/");
        String md = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(md).startsWith("# 쇼핑몰: 주문/API");
        assertThat(md).contains("수준: 입문");
        assertThat(md.indexOf("## 개요"))
                .isLessThan(md.indexOf("## 파일 설명"))
                .isLessThan(md.indexOf("## 실행 흐름"))
                .isLessThan(md.indexOf("## 개념 카드"));
        assertThat(md).contains("주문을 받는 API 서버", "### src/OrderService.java", "주문을 저장한다.");
        assertThat(md).doesNotContain("hidden/Unselected.java");
        assertThat(md).contains("### POST /api/orders (정상)", "1. `OrderController.create` — 요청 받기");
        assertThat(md).contains("- wp11-export-트랜잭션");
    }

    @Test
    void AC15_level을_주면_화면에서_보던_그_수준_글로_내보내고_없는_단위는_원래_글로_채운다() throws Exception {
        long me = createUser("wp11exp4", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "levels");
        jdbc.update(
                "UPDATE analyses SET overview = ? WHERE id = ?",
                "{\"summary\":\"입문 개요\",\"techStack\":[],\"layers\":[],\"readingOrder\":[],"
                        + "\"apis\":[]}",
                id);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected,"
                        + " role, summary) VALUES (?, 'src/A.java', 'service', SHA2(?, 256), TRUE,"
                        + " '입문 역할 A', '입문 A 설명')",
                id,
                TestBlobs.put(jdbc, "class A {}"));
        long a =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_files WHERE analysis_id = ? AND path ="
                                + " 'src/A.java'",
                        Long.class,
                        id);
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected,"
                        + " role, summary) VALUES (?, 'src/B.java', 'service', SHA2(?, 256), TRUE,"
                        + " '입문 역할 B', '입문 B 설명')",
                id,
                TestBlobs.put(jdbc, "class B {}"));
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, summary, steps,"
                        + " created_at, updated_at) VALUES (?, 'GET /api/a', 'DONE', '요약', ?,"
                        + " NOW(), NOW())",
                id,
                "[{\"no\":1,\"layer\":\"controller\",\"fileId\":null,\"path\":\"A.java\",\"symbol\":\"A.get\",\"title\":\"입문"
                    + " 입구\",\"description\":\"설명\"}]");
        long flow =
                jdbc.queryForObject(
                        "SELECT id FROM analysis_flows WHERE analysis_id = ?", Long.class, id);
        levelExplanation(
                id, "OVERVIEW", id, "{\"summary\":\"주니어 개요\",\"layers\":[],\"readingOrder\":[]}");
        levelExplanation(
                id,
                "FILE",
                a,
                "{\"role\":\"주니어 역할 A\",\"summary\":\"주니어 A 설명\",\"whyThisWay\":null,"
                        + "\"commonMisconception\":null}");
        levelExplanation(
                id,
                "FLOW",
                flow,
                "{\"summary\":\"주니어 흐름\",\"steps\":[{\"title\":\"주니어"
                        + " 입구\",\"description\":\"d\"}]}");

        String md =
                mockMvc.perform(
                                get("/api/analyses/{id}/export", id)
                                        .param("level", "JUNIOR")
                                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8);

        assertThat(md).contains("수준: 주니어", "주니어 개요", "주니어 역할 A", "주니어 A 설명");
        assertThat(md).contains("1. `A.get` — 주니어 입구");
        assertThat(md).contains("입문 역할 B", "입문 B 설명");
        assertThat(md).doesNotContain("입문 개요", "입문 A 설명", "입문 입구");

        String original =
                export(me, id)
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8);
        assertThat(original).contains("수준: 입문", "입문 개요", "입문 A 설명", "입문 입구");

        mockMvc.perform(
                        get("/api/analyses/{id}/export", id)
                                .param("level", "EXPERT")
                                .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
    }

    private void levelExplanation(long analysisId, String type, long targetId, String content) {
        jdbc.update(
                "INSERT INTO analysis_level_explanations (analysis_id, level, target_type,"
                        + " target_id, content, created_at) VALUES (?, 'JUNIOR', ?, ?, ?, NOW())",
                analysisId,
                type,
                targetId,
                content);
    }

    @Test
    void AC15_파일_이름은_못_쓰는_글자를_밑줄로_바꾸고_버전을_붙인다() {
        assertThat(AnalysisExportService.filename("쇼핑몰: 주문/API", 3)).isEqualTo("쇼핑몰_주문_API-v3.md");
        assertThat(AnalysisExportService.filename("todo", null)).isEqualTo("todo.md");
    }

    @Test
    void AC15_남의_분석은_404_진행_중은_409() throws Exception {
        long me = createUser("wp11exp2", "BEGINNER");
        long other = createUser("wp11exp3", "BEGINNER");
        long mine = insertAnalysis(me, "DONE", null, false, "mine");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", mine);
        long running = insertAnalysis(me, "QUIZ", null, false, "running");

        export(other, mine)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        export(me, running)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_031"));
    }
}
