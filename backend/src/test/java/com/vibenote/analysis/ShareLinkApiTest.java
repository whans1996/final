package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** WP-1 AC16·AC17 (P11 비밀 링크): 만들기·목록·취소. 원문 토큰은 만들 때 응답에만 있고 DB에는 SHA-256 해시만 남는다. */
class ShareLinkApiTest extends AnalysisTestSupport {

    private ResultActions create(long analysisId, long userId, String body) throws Exception {
        return mockMvc.perform(
                post("/api/analyses/{id}/share-links", analysisId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    private long createdId(ResultActions result) throws Exception {
        return ((Number)
                        JsonPath.read(
                                result.andReturn().getResponse().getContentAsString(), "$.id"))
                .longValue();
    }

    @Test
    void AC16_주인은_DONE_분석의_비밀_링크를_만들고_DB에는_해시만_남는다() throws Exception {
        long o = createUser("wp1ac16", "JUNIOR");
        long a = insertAnalysis(o, "DONE", null, false, "todo-app"); // 비공개여도 된다

        ResultActions result =
                create(a, o, "{\"expiresInDays\":7}")
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.id").isNumber())
                        .andExpect(jsonPath("$.token").isString())
                        .andExpect(jsonPath("$.expiresAt").isString());
        String json = result.andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(json, "$.token");
        assertThat(token).hasSize(43).matches("[A-Za-z0-9_-]{43}");
        OffsetDateTime expiresAt = OffsetDateTime.parse(JsonPath.read(json, "$.expiresAt"));
        assertThat(expiresAt.toLocalDateTime())
                .isCloseTo(LocalDateTime.now(KST).plusDays(7), within60s());

        String hash =
                jdbc.queryForObject(
                        "SELECT token_hash FROM analysis_share_links WHERE analysis_id = ?",
                        String.class,
                        a);
        assertThat(hash).hasSize(64).isNotEqualTo(token).doesNotContain(token);
        Integer raw =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM analysis_share_links WHERE token_hash = ? OR"
                                + " token_hash LIKE CONCAT('%', ?, '%')",
                        Integer.class, token, token);
        assertThat(raw).isZero();
    }

    private static org.assertj.core.data.TemporalUnitOffset within60s() {
        return new org.assertj.core.data.TemporalUnitWithinOffset(60, ChronoUnit.SECONDS);
    }

    @Test
    void AC16_기간은_1_7_30만_받는다() throws Exception {
        long o = createUser("wp1ac16d", "JUNIOR");
        long a = insertAnalysis(o, "DONE", null, false, "todo-app");

        for (String body :
                new String[] {
                    "{\"expiresInDays\":3}", "{\"expiresInDays\":0}", "{}", "{\"expiresInDays\":-7}"
                }) {
            create(a, o, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"));
        }
        create(a, o, "{\"expiresInDays\":1}").andExpect(status().isCreated());
        create(a, o, "{\"expiresInDays\":30}").andExpect(status().isCreated());
    }

    @Test
    void AC16_활성_링크가_5개면_409_DONE이_아니면_409_남은_404_비회원은_401() throws Exception {
        long o = createUser("wp1ac16l", "JUNIOR");
        long w = createUser("wp1ac16w", "JUNIOR");
        long a = insertAnalysis(o, "DONE", null, false, "todo-app");
        long running = insertAnalysis(o, "EXPLAINING", null, false, "running");
        long deleted = insertAnalysis(o, "DONE", null, true, "deleted");

        for (int i = 0; i < 5; i++) {
            create(a, o, "{\"expiresInDays\":7}").andExpect(status().isCreated());
        }
        create(a, o, "{\"expiresInDays\":7}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_012"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("5개")));

        // 만료되거나 취소된 링크는 한도에 들지 않는다
        jdbc.update(
                "UPDATE analysis_share_links SET expires_at = ? WHERE analysis_id = ? ORDER BY id"
                        + " LIMIT 1",
                LocalDateTime.now(KST).minusMinutes(1),
                a);
        create(a, o, "{\"expiresInDays\":7}").andExpect(status().isCreated());

        create(running, o, "{\"expiresInDays\":7}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ANALYSIS_006"));
        create(a, w, "{\"expiresInDays\":7}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        create(deleted, o, "{\"expiresInDays\":7}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(
                        post("/api/analyses/{id}/share-links", a)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"expiresInDays\":7}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    @Test
    void AC17_목록은_최신순_상태를_주고_토큰이_없다_취소는_204_행은_남는다() throws Exception {
        long o = createUser("wp1ac17", "JUNIOR");
        long a = insertAnalysis(o, "DONE", null, false, "todo-app");
        long l1 = createdId(create(a, o, "{\"expiresInDays\":7}").andExpect(status().isCreated()));
        long l2 = createdId(create(a, o, "{\"expiresInDays\":1}").andExpect(status().isCreated()));
        long l3 = createdId(create(a, o, "{\"expiresInDays\":30}").andExpect(status().isCreated()));
        // 만든 순서를 시각으로 분명히 한다: l1이 가장 오래, l3이 가장 최근
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        jdbc.update(
                "UPDATE analysis_share_links SET created_at = ? WHERE id = ?",
                now.minusHours(3),
                l1);
        jdbc.update(
                "UPDATE analysis_share_links SET created_at = ?, expires_at = ? WHERE id = ?",
                now.minusHours(2),
                now.minusMinutes(1),
                l2); // 만료
        jdbc.update(
                "UPDATE analysis_share_links SET created_at = ? WHERE id = ?",
                now.minusHours(1),
                l3);

        mockMvc.perform(
                        delete("/api/analyses/{id}/share-links/{linkId}", a, l3)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isNoContent());
        assertThat(
                        jdbc.queryForObject(
                                "SELECT revoked_at IS NOT NULL FROM analysis_share_links WHERE id ="
                                        + " ?",
                                Boolean.class,
                                l3))
                .isTrue();
        // 두 번 취소해도 204 (이미 REVOKED)
        mockMvc.perform(
                        delete("/api/analyses/{id}/share-links/{linkId}", a, l3)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isNoContent());

        mockMvc.perform(
                        get("/api/analyses/{id}/share-links", a)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value(l3))
                .andExpect(jsonPath("$[0].status").value("REVOKED"))
                .andExpect(jsonPath("$[1].id").value(l2))
                .andExpect(jsonPath("$[1].status").value("EXPIRED"))
                .andExpect(jsonPath("$[2].id").value(l1))
                .andExpect(jsonPath("$[2].status").value("ACTIVE"))
                .andExpect(jsonPath("$[2].createdAt").isString())
                .andExpect(jsonPath("$[2].expiresAt").isString())
                .andExpect(jsonPath("$[0]", not(hasKey("token"))))
                .andExpect(jsonPath("$[0]", not(hasKey("tokenHash"))));
    }

    /**
     * 만들기·취소를 되풀이해도 목록이 끝없이 길어지지 않게 만료·취소 링크는 최근 50개만 준다. 활성 링크(최대 5개)는 오래됐어도 늘 들어가 취소할 수 있다 (PR②
     * reviewer).
     */
    @Test
    void AC17_목록은_활성_링크를_모두_주고_만료_취소_링크는_최근_50개만() throws Exception {
        long o = createUser("wp1ac17cap", "JUNIOR");
        long a = insertAnalysis(o, "DONE", null, false, "todo-app");
        long active =
                createdId(create(a, o, "{\"expiresInDays\":30}").andExpect(status().isCreated()));
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        jdbc.update(
                "UPDATE analysis_share_links SET created_at = ? WHERE id = ?",
                now.minusDays(3), // 취소 링크 51개(51시간 전~1시간 전)보다 오래됐다
                active);
        for (int i = 0; i < 51; i++) {
            jdbc.update(
                    "INSERT INTO analysis_share_links"
                            + " (analysis_id, token_hash, expires_at, created_at, revoked_at)"
                            + " VALUES (?, ?, ?, ?, ?)",
                    a,
                    String.format("%064d", i),
                    now.plusDays(7),
                    now.minusHours(51 - i),
                    now.minusMinutes(1));
        }

        mockMvc.perform(
                        get("/api/analyses/{id}/share-links", a)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(51))
                .andExpect(jsonPath("$[0].status").value("REVOKED"))
                .andExpect(jsonPath("$[49].status").value("REVOKED"))
                .andExpect(jsonPath("$[50].id").value(active))
                .andExpect(jsonPath("$[50].status").value("ACTIVE"));
    }

    @Test
    void AC17_다른_분석의_링크는_404_ANALYSIS_013_남은_404() throws Exception {
        long o = createUser("wp1ac17o", "JUNIOR");
        long w = createUser("wp1ac17w", "JUNIOR");
        long a = insertAnalysis(o, "DONE", null, false, "a");
        long b = insertAnalysis(o, "DONE", null, false, "b");
        long wa = insertAnalysis(w, "DONE", null, false, "wa");
        long lb = createdId(create(b, o, "{\"expiresInDays\":7}").andExpect(status().isCreated()));
        long lw = createdId(create(wa, w, "{\"expiresInDays\":7}").andExpect(status().isCreated()));

        mockMvc.perform(
                        delete("/api/analyses/{id}/share-links/{linkId}", a, lb)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_013"));
        mockMvc.perform(
                        delete("/api/analyses/{id}/share-links/{linkId}", a, lw)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_013"));
        // 남의 분석이면 링크 id와 관계없이 ANALYSIS_404
        mockMvc.perform(
                        delete("/api/analyses/{id}/share-links/{linkId}", wa, lw)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(
                        get("/api/analyses/{id}/share-links", wa)
                                .header(HttpHeaders.AUTHORIZATION, bearer(o)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT revoked_at IS NULL FROM analysis_share_links WHERE id = ?",
                                Boolean.class,
                                lw))
                .isTrue();
        assertThat(List.of(lb, lw)).doesNotHaveDuplicates();
    }
}
