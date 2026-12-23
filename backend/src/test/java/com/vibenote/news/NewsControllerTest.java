package com.vibenote.news;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestProjects;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** FR-1f AC75 {@code GET /api/news}. */
@Transactional
class NewsControllerTest extends IntegrationTestBase {

    @Autowired UserService userService;
    @Autowired JwtTokenProvider tokenProvider;
    @Autowired JdbcTemplate jdbc;

    long userId;
    long mineConcept;
    long mineAnalysis;
    long otherConcept;
    long hiddenConcept;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM news_items");
        userId =
                userService.signup(
                        new SignupRequest("news@fr1f.test", "vibe1234", "newsreader", "JUNIOR"));
        mineConcept = concept("FR1f 내 개념", "PUBLISHED");
        otherConcept = concept("FR1f 다른 개념", "PUBLISHED");
        hiddenConcept = concept("FR1f 숨긴 개념", "HIDDEN");
        // 같은 개념이 두 분석에 나오면 최근 분석을 준다
        long older = analysis(userId, false);
        mineAnalysis = analysis(userId, false);
        for (long analysisId : new long[] {older, mineAnalysis}) {
            jdbc.update(
                    "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)",
                    analysisId,
                    mineConcept);
        }
        // 지운 분석의 개념은 내 개념으로 치지 않는다
        long deleted = analysis(userId, true);
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)",
                deleted,
                otherConcept);
    }

    String bearer() {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    long concept(String name, String status) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'spring', 'JUNIOR', '요약', ?, 'SEED')",
                name,
                status);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    long analysis(long owner, boolean deleted) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, progress, deleted_at) VALUES (?, ?, 'ZIP', 'p', 'p',"
                        + " 'JUNIOR', 'DONE', 100, IF(?, NOW(), NULL))",
                owner,
                TestProjects.zip(jdbc, owner),
                deleted);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    void news(String url, String title, String publishedAt, String keysJson) {
        jdbc.update(
                "INSERT INTO news_items (source, url, title, excerpt, published_at, concept_keys)"
                        + " VALUES ('테스트 블로그', ?, ?, '발췌', ?, ?)",
                url,
                title,
                publishedAt,
                keysJson);
    }

    @Test
    void AC75_내_분석_개념과_겹치는_글이_위이고_그_안에서는_최신순이며_개념_칩을_준다() throws Exception {
        news("https://a.test/1", "가장 새 글", "2026-12-22 09:00:00", "[\"FR1f 다른 개념\"]");
        news(
                "https://a.test/2",
                "겹치는 옛 글",
                "2026-12-20 09:00:00",
                "[\"FR1f 내 개념\", \"FR1f 숨긴 개념\"]");
        news("https://a.test/3", "겹치는 새 글", "2026-12-21 09:00:00", "[\"FR1f 내 개념\", \"없어진 카드\"]");
        news("https://a.test/4", "아직 안 붙인 글", "2026-12-21 12:00:00", null);

        mockMvc.perform(get("/api/news").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath(
                                "$[*].title",
                                contains("겹치는 새 글", "겹치는 옛 글", "가장 새 글", "아직 안 붙인 글")))
                .andExpect(jsonPath("$[0].related").value(true))
                .andExpect(jsonPath("$[0].source").value("테스트 블로그"))
                .andExpect(jsonPath("$[0].url").value("https://a.test/3"))
                .andExpect(jsonPath("$[0].excerpt").value("발췌"))
                .andExpect(jsonPath("$[0].publishedAt").value("2026-12-21T09:00:00+09:00"))
                // 숨긴 카드·없어진 카드는 칩에서 뺀다
                .andExpect(jsonPath("$[0].concepts", hasSize(1)))
                .andExpect(jsonPath("$[0].concepts[0].id").value(mineConcept))
                .andExpect(jsonPath("$[0].concepts[0].name").value("FR1f 내 개념"))
                .andExpect(jsonPath("$[0].concepts[0].mine").value(true))
                // 칩이 그 분석 방의 서랍 카드로 가게 내 최근 완료 분석을 준다
                .andExpect(jsonPath("$[0].concepts[0].analysisId").value(mineAnalysis))
                .andExpect(jsonPath("$[1].concepts", hasSize(1)))
                .andExpect(jsonPath("$[2].related").value(false))
                .andExpect(jsonPath("$[2].concepts[0].id").value(otherConcept))
                .andExpect(jsonPath("$[2].concepts[0].mine").value(false))
                .andExpect(jsonPath("$[2].concepts[0].analysisId").value(nullValue()))
                .andExpect(jsonPath("$[3].concepts", hasSize(0)));
    }

    @Test
    void AC75_limit만큼만_주고_범위_밖이면_400이며_비회원은_401이다() throws Exception {
        for (int i = 1; i <= 3; i++) {
            news("https://b.test/" + i, "글 " + i, "2026-12-2" + i + " 09:00:00", "[]");
        }

        mockMvc.perform(get("/api/news").param("limit", "2").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("글 3", "글 2")));
        mockMvc.perform(get("/api/news").param("limit", "0").header("Authorization", bearer()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.limit").exists());
        mockMvc.perform(get("/api/news").param("limit", "51").header("Authorization", bearer()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/news")).andExpect(status().isUnauthorized());
    }

    @Test
    void UX17_AC39_성인물_제목은_보이지_않고_비슷한_낱말이_든_개발_글은_남는다() throws Exception {
        news("https://c.test/1", "Startup behind 'nudify' apps", "2026-12-21 09:00:00", "[]");
        news("https://c.test/2", "AI Sex chatbots", "2026-12-21 10:00:00", "[]");
        news("https://c.test/3", "Unisex sizing in Essex: CSS units", "2026-12-21 11:00:00", "[]");

        mockMvc.perform(get("/api/news").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Unisex sizing in Essex: CSS units")));
    }

    @Test
    void AC75_모은_글이_없으면_빈_배열이다() throws Exception {
        mockMvc.perform(get("/api/news").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
