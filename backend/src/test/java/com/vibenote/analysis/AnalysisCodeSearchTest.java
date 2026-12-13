package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vibenote.common.TestBlobs;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** WP-11 K3 분석 안 코드 검색 (docs/specs/WP-11-qa-search.md AC12·AC13). */
class AnalysisCodeSearchTest extends AnalysisTestSupport {

    long file(long analysisId, String path, String content, boolean selected) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, content_hash, selected)"
                        + " VALUES (?, ?, 'service', SHA2(?, 256), ?)",
                analysisId,
                path,
                TestBlobs.put(jdbc, content),
                selected);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    ResultActions search(Long userId, long id, String q) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/analyses/{id}/search", id).param("q", q);
        if (userId != null) request.header(HttpHeaders.AUTHORIZATION, bearer(userId));
        return mockMvc.perform(request);
    }

    long sample(long owner) {
        long id = insertAnalysis(owner, "DONE", null, false, "shop");
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", id);
        file(
                id,
                "src/OrderService.java",
                "class OrderService {\n    @Transactional\n    void save() {}\n}",
                true);
        file(id, "config/TransactionConfig.java", "class TransactionConfig {}", false);
        file(id, "docs/transaction-notes.txt", "nothing here", false);
        return id;
    }

    @Test
    void AC12_주인은_선정_밖까지_경로와_줄_내용을_대소문자_무시로_찾는다() throws Exception {
        long me = createUser("wp11srch1", "BEGINNER");
        long id = sample(me);

        search(me, id, " Transaction ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.query").value("Transaction"))
                .andExpect(
                        jsonPath("$.hits[*].path")
                                .value(
                                        contains(
                                                "src/OrderService.java",
                                                "config/TransactionConfig.java",
                                                "docs/transaction-notes.txt")))
                .andExpect(jsonPath("$.hits[0].line").value(2))
                .andExpect(jsonPath("$.hits[0].preview").value("    @Transactional"))
                .andExpect(jsonPath("$.hits[2].line").doesNotExist())
                .andExpect(jsonPath("$.truncated").value(false));
    }

    @Test
    void AC12_파일마다_줄_5개_전체_50개까지이고_넘으면_truncated() throws Exception {
        long me = createUser("wp11srch2", "BEGINNER");
        long id = insertAnalysis(me, "DONE", null, false, "big");
        String many = "hit\n".repeat(8);
        for (int i = 0; i < 11; i++) {
            file(id, "f" + (char) ('a' + i) + ".txt", many, true);
        }
        search(me, id, "hit")
                .andExpect(jsonPath("$.hits.length()").value(50))
                .andExpect(jsonPath("$.hits[4].line").value(5))
                .andExpect(jsonPath("$.hits[5].path").value("fb.txt"))
                .andExpect(jsonPath("$.truncated").value(true));
    }

    @Test
    void AC13_남과_비회원은_선정_파일만_찾는다() throws Exception {
        long me = createUser("wp11srch3", "BEGINNER");
        long other = createUser("wp11srch4", "BEGINNER");
        long id = sample(me);

        search(other, id, "transaction")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hits.length()").value(1))
                .andExpect(
                        jsonPath("$.hits[*].path").value(everyItem(is("src/OrderService.java"))));
        search(null, id, "transaction")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hits.length()").value(1))
                .andExpect(
                        jsonPath("$.hits[*].path").value(everyItem(is("src/OrderService.java"))));
    }

    @Test
    void AC13_비밀_링크_토큰으로는_비공개_분석의_선정_파일만_찾고_지운_분석은_404() throws Exception {
        long me = createUser("wp11srch7", "BEGINNER");
        long id = sample(me);
        jdbc.update("UPDATE analyses SET is_public = FALSE WHERE id = ?", id);
        String json =
                mockMvc.perform(
                                post("/api/analyses/{id}/share-links", id)
                                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"expiresInDays\":7}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String token = JsonPath.read(json, "$.token");

        search(null, id, "transaction")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(
                        get("/api/analyses/{id}/search", id)
                                .param("q", "transaction")
                                .header("X-Share-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hits.length()").value(1))
                .andExpect(
                        jsonPath("$.hits[*].path").value(everyItem(is("src/OrderService.java"))));

        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", id);
        search(me, id, "transaction")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }

    @Test
    void AC13_비공개_남의_분석은_404_진행_중은_409_짧은_검색어는_400() throws Exception {
        long me = createUser("wp11srch5", "BEGINNER");
        long other = createUser("wp11srch6", "BEGINNER");
        long priv = insertAnalysis(me, "DONE", null, false, "private");
        long running = insertAnalysis(me, "EXPLAINING", null, false, "running");

        search(other, priv, "class")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        search(me, running, "class")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_031"));
        search(me, priv, " a ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        search(me, priv, "a".repeat(51)).andExpect(status().isBadRequest());
    }

    @org.springframework.beans.factory.annotation.Autowired
    com.vibenote.analysis.search.CodeSearchMapper codeSearchMapper;

    @Test
    void UC1_AC12_DB에서_맞는_파일을_상한까지만_읽는다() {
        long me = createUser("uc1srch", "BEGINNER");
        long id = sample(me);

        assertThat(codeSearchMapper.findFiles(id, false, "transaction", 2)).hasSize(2);
        assertThat(codeSearchMapper.findFiles(id, false, "transaction", 200)).hasSize(3);
    }
}
