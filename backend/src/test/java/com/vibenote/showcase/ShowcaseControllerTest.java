package com.vibenote.showcase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestProjects;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** WP-13a U8·P14 공개 분석 목록 (AC15~AC17). 다른 테스트·데모 데이터와 섞이지 않게 시작할 때 공개 분석을 모두 비공개로 돌린다 (롤백된다). */
@Transactional
class ShowcaseControllerTest extends IntegrationTestBase {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 5, 21, 0);

    @Autowired JdbcTemplate jdbc;
    @Autowired UserService userService;

    long u;
    long w;

    @BeforeEach
    void setUp() {
        jdbc.update("UPDATE analyses SET is_public = FALSE WHERE is_public = TRUE");
        u = createUser("sc13u");
        w = createUser("sc13w");
    }

    // ── AC15 ──

    @Test
    void AC15_공개_DONE이고_주인이_활성인_분석만_최신순으로_준다() throws Exception {
        long older = insertAnalysis(u, "오래된 공개", true, "DONE", false, T.minusDays(1));
        long newer = insertAnalysis(u, "새 공개", true, "DONE", false, T);
        long sameTime = insertAnalysis(u, "같은 시각 공개", true, "DONE", false, T);
        insertAnalysis(u, "비공개", false, "DONE", false, T);
        insertAnalysis(u, "실패", true, "FAILED", false, T);
        insertAnalysis(u, "삭제", true, "DONE", true, T);
        insertAnalysis(w, "탈퇴 회원 공개", true, "DONE", false, T);
        jdbc.update("UPDATE users SET status = 'WITHDRAWN' WHERE id = ?", w);

        JsonNode body = list(get("/api/public-analyses"));

        assertThat(ids(body)).containsExactly(sameTime, newer, older);
        assertThat(body.get("total").asLong()).isEqualTo(3);
        assertThat(body.get("page").asInt()).isEqualTo(1);
    }

    @Test
    void AC15_userId로_그_회원의_것만_탈퇴했거나_없는_회원이면_빈_페이지() throws Exception {
        long v = createUser("sc13v");
        long mine = insertAnalysis(u, "U 공개", true, "DONE", false, T);
        insertAnalysis(v, "V 공개", true, "DONE", false, T);
        insertAnalysis(w, "W 공개", true, "DONE", false, T);
        jdbc.update("UPDATE users SET status = 'WITHDRAWN' WHERE id = ?", w);

        assertThat(ids(list(get("/api/public-analyses").param("userId", String.valueOf(u)))))
                .containsExactly(mine);
        assertThat(ids(list(get("/api/public-analyses").param("userId", String.valueOf(w)))))
                .isEmpty();
        JsonNode none = list(get("/api/public-analyses").param("userId", "999999999"));
        assertThat(ids(none)).isEmpty();
        assertThat(none.get("total").asLong()).isZero();
    }

    // ── AC16 ──

    @Test
    void AC16_항목은_요약_140자_스택_3개_개념_수_주인을_담는다() throws Exception {
        long id = insertAnalysis(u, "블로그 백엔드", true, "DONE", false, T);
        String longSummary = "가".repeat(150);
        jdbc.update(
                "UPDATE analyses SET overview = JSON_OBJECT('summary', ?, 'techStack',"
                        + " JSON_ARRAY('Spring Boot', 'Spring Security', 'MyBatis', 'MySQL')),"
                        + " memo = '비밀 메모' WHERE id = ?",
                longSummary,
                id);
        long c1 = insertConcept("zsc13 하나");
        long c2 = insertConcept("zsc13 둘");
        linkConcept(id, c1);
        linkConcept(id, c2);

        JsonNode item = list(get("/api/public-analyses")).get("items").get(0);

        assertThat(item.get("id").asLong()).isEqualTo(id);
        assertThat(item.get("title").asString()).isEqualTo("블로그 백엔드");
        assertThat(item.get("projectName").asString()).isEqualTo("p-블로그 백엔드");
        assertThat(item.get("level").asString()).isEqualTo("JUNIOR");
        assertThat(item.get("summary").asString()).isEqualTo("가".repeat(140) + "…");
        List<String> stack = new ArrayList<>();
        item.get("techStack").forEach(n -> stack.add(n.asString()));
        assertThat(stack).containsExactly("Spring Boot", "Spring Security", "MyBatis");
        assertThat(item.get("conceptCount").asInt()).isEqualTo(2);
        assertThat(item.get("createdAt").asString()).isEqualTo("2026-12-05T21:00:00+09:00");
        assertThat(item.get("owner").get("id").asLong()).isEqualTo(u);
        assertThat(item.get("owner").get("nickname").asString()).isEqualTo("sc13u");
        assertThat(item.propertyNames())
                .containsExactlyInAnyOrder(
                        "id",
                        "title",
                        "projectName",
                        "level",
                        "summary",
                        "techStack",
                        "conceptCount",
                        "createdAt",
                        "owner");
    }

    @Test
    void AC16_overview가_없으면_summary는_null_techStack은_빈_배열이고_140자_이하는_자르지_않는다() throws Exception {
        long none = insertAnalysis(u, "개요 없음", true, "DONE", false, T);
        long shortOne = insertAnalysis(u, "짧은 개요", true, "DONE", false, T.minusHours(1));
        jdbc.update(
                "UPDATE analyses SET overview = JSON_OBJECT('summary', ?) WHERE id = ?",
                "가".repeat(140),
                shortOne);

        JsonNode items = list(get("/api/public-analyses")).get("items");

        assertThat(items.get(0).get("id").asLong()).isEqualTo(none);
        assertThat(items.get(0).get("summary").isNull()).isTrue();
        assertThat(items.get(0).get("techStack").isArray()).isTrue();
        assertThat(items.get(0).get("techStack").size()).isZero();
        assertThat(items.get(0).get("conceptCount").asInt()).isZero();
        assertThat(items.get(1).get("summary").asString()).isEqualTo("가".repeat(140));
    }

    @Test
    void AC16_제목이_비면_프로젝트_이름을_제목으로_쓴다() throws Exception {
        long id = insertAnalysis(u, "원래 제목", true, "DONE", false, T);
        jdbc.update("UPDATE analyses SET title = NULL WHERE id = ?", id);

        JsonNode item = list(get("/api/public-analyses")).get("items").get(0);

        assertThat(item.get("title").asString()).isEqualTo("p-원래 제목");
    }

    // ── AC17 ──

    @Test
    void AC17_keyword는_제목과_프로젝트_이름_부분_일치다() throws Exception {
        long byTitle = insertAnalysis(u, "zkw13 블로그", true, "DONE", false, T);
        long byProject = insertAnalysis(u, "다른 제목", true, "DONE", false, T.minusHours(1));
        jdbc.update("UPDATE analyses SET project_name = 'my-zkw13-api' WHERE id = ?", byProject);
        insertAnalysis(u, "상관없음", true, "DONE", false, T);
        long percent = insertAnalysis(u, "100% 완료", true, "DONE", false, T.minusHours(2));

        assertThat(ids(list(get("/api/public-analyses").param("keyword", " ZKW13 "))))
                .containsExactly(byTitle, byProject);
        assertThat(ids(list(get("/api/public-analyses").param("keyword", "%"))))
                .containsExactly(percent);
    }

    @Test
    void AC17_keyword_50자_초과나_page_size_범위_밖이면_400() throws Exception {
        mockMvc.perform(get("/api/public-analyses").param("keyword", "가".repeat(51)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.keyword").exists());
        mockMvc.perform(get("/api/public-analyses").param("page", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        mockMvc.perform(get("/api/public-analyses").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
    }

    @Test
    void AC17_페이지를_나눠_준다() throws Exception {
        long a = insertAnalysis(u, "하나", true, "DONE", false, T);
        long b = insertAnalysis(u, "둘", true, "DONE", false, T.minusHours(1));
        long c = insertAnalysis(u, "셋", true, "DONE", false, T.minusHours(2));

        JsonNode second = list(get("/api/public-analyses").param("page", "2").param("size", "2"));

        assertThat(ids(second)).containsExactly(c);
        assertThat(second.get("total").asLong()).isEqualTo(3);
        assertThat(ids(list(get("/api/public-analyses").param("size", "2")))).containsExactly(a, b);
    }

    // ── 준비 ──

    private JsonNode list(MockHttpServletRequestBuilder request) throws Exception {
        String body =
                mockMvc.perform(request)
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(body);
    }

    private static List<Long> ids(JsonNode body) {
        List<Long> ids = new ArrayList<>();
        body.get("items").forEach(n -> ids.add(n.get("id").asLong()));
        return ids;
    }

    private long createUser(String name) {
        return userService.signup(
                new SignupRequest(name + "@wp13a.test", "vibe1234", name, "JUNIOR"));
    }

    private long insertAnalysis(
            long userId,
            String title,
            boolean isPublic,
            String status,
            boolean deleted,
            LocalDateTime createdAt) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, is_public, created_at, deleted_at) VALUES (?,"
                        + " ?, 'ZIP', ?, ?, 'JUNIOR', ?, 100, ?, ?, IF(?, NOW(), NULL))",
                userId,
                TestProjects.zip(jdbc, userId),
                "p-" + title,
                title,
                status,
                isPublic,
                createdAt,
                deleted);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private long insertConcept(String name) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'cs', 'JUNIOR', '요약', 'PUBLISHED', 'SEED')",
                name);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void linkConcept(long analysisId, long conceptId) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)",
                analysisId,
                conceptId);
    }
}
