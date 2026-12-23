package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.analysis.level.ExplanationFeedbackMapper;
import com.vibenote.common.Level;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import tools.jackson.databind.JsonNode;

/** WP-6 F4 관리자 설명 신고·수준 지표 (AC25). 다른 테스트가 남긴 행과 섞이지 않게 넣기 전·후 값의 차이를 본다. */
class AdminExplanationStatsControllerTest extends ExplanationFeedbackTestSupport {

    @Autowired ExplanationFeedbackMapper feedbackMapper;

    private String adminBearer(long adminId) {
        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE id = ?", adminId);
        return "Bearer " + tokenProvider.createAccessToken(adminId, "ADMIN");
    }

    private JsonNode stats(String admin, String days) throws Exception {
        var request =
                get("/api/admin/explanation-reports/stats")
                        .header(HttpHeaders.AUTHORIZATION, admin);
        if (days != null) {
            request.param("days", days);
        }
        String body =
                mockMvc.perform(request)
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(body);
    }

    private static JsonNode level(JsonNode stats, String level) {
        for (JsonNode l : stats.path("levels")) {
            if (l.path("level").asString().equals(level)) {
                return l;
            }
        }
        throw new AssertionError(level);
    }

    private static long switchCount(JsonNode stats, String from, String to) {
        for (JsonNode s : stats.path("switches")) {
            if (s.path("from").asString().equals(from) && s.path("to").asString().equals(to)) {
                return s.path("count").asLong();
            }
        }
        return 0;
    }

    private void insertReport(
            long userId,
            long analysisId,
            String level,
            long targetId,
            String field,
            String reason,
            LocalDateTime at) {
        jdbc.update(
                "INSERT INTO explanation_reports (user_id, analysis_id, level, target_type,"
                        + " target_id, field, reason, created_at, updated_at) VALUES (?, ?, ?,"
                        + " 'FILE', ?, ?, ?, ?, ?)",
                userId,
                analysisId,
                level,
                targetId,
                field,
                reason,
                at,
                at);
    }

    @Test
    void AC25_수준별_묶음_이유별_신고_수준_안_맞음_비율과_전환_방향() throws Exception {
        long owner = createUser("wp6s25", "JUNIOR");
        long reporter = createUser("wp6s25b", "JUNIOR");
        String admin = adminBearer(createUser("wp6s25admin", "JUNIOR"));
        JsonNode before = stats(admin, null);

        // JUNIOR 원래 분석 2개 (각각 SENIOR 전환 DONE 1개), 하나는 BEGINNER 전환이 FAILED
        Fixture a = fixture(owner, true);
        Fixture b = fixture(owner, true);
        run(b.id(), owner, "BEGINNER", "FAILED");
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        insertReport(reporter, a.id(), "JUNIOR", a.fileA(), "summary", "LEVEL_MISMATCH", now);
        insertReport(reporter, a.id(), "JUNIOR", a.fileA(), "whyThisWay", "LEVEL_MISMATCH", now);
        insertReport(owner, a.id(), "JUNIOR", a.fileA(), "summary", "CODE_MISMATCH", now);
        insertReport(reporter, b.id(), "SENIOR", b.fileA(), "summary", "HARD_TO_UNDERSTAND", now);
        // 기간 밖 신고는 세지 않는다
        insertReport(
                owner, b.id(), "JUNIOR", b.fileA(), "summary", "LEVEL_MISMATCH", now.minusDays(40));

        JsonNode after = stats(admin, null);

        assertThat(after.path("days").asInt()).isEqualTo(30);
        assertThat(after.path("levels"))
                .extracting(l -> l.path("level").asString())
                .containsExactly("BEGINNER", "JUNIOR", "SENIOR");
        JsonNode junior = level(after, "JUNIOR");
        JsonNode juniorBefore = level(before, "JUNIOR");
        assertThat(
                        junior.path("explanationSets").asLong()
                                - juniorBefore.path("explanationSets").asLong())
                .isEqualTo(2);
        assertThat(
                        junior.at("/reports/LEVEL_MISMATCH").asLong()
                                - juniorBefore.at("/reports/LEVEL_MISMATCH").asLong())
                .isEqualTo(2);
        assertThat(
                        junior.at("/reports/CODE_MISMATCH").asLong()
                                - juniorBefore.at("/reports/CODE_MISMATCH").asLong())
                .isEqualTo(1);
        JsonNode senior = level(after, "SENIOR");
        JsonNode seniorBefore = level(before, "SENIOR");
        assertThat(
                        senior.path("explanationSets").asLong()
                                - seniorBefore.path("explanationSets").asLong())
                .isEqualTo(2);
        assertThat(
                        senior.at("/reports/HARD_TO_UNDERSTAND").asLong()
                                - seniorBefore.at("/reports/HARD_TO_UNDERSTAND").asLong())
                .isEqualTo(1);
        assertThat(switchCount(after, "JUNIOR", "SENIOR") - switchCount(before, "JUNIOR", "SENIOR"))
                .isEqualTo(2);
        assertThat(
                        switchCount(after, "JUNIOR", "BEGINNER")
                                - switchCount(before, "JUNIOR", "BEGINNER"))
                .isZero();
        assertThat(junior.path("levelMismatchRate").asDouble()).isBetween(0.001, 1.0);
    }

    @Test
    void AC25_days는_1부터_90이고_관리자만() throws Exception {
        String admin = adminBearer(createUser("wp6s25c", "JUNIOR"));
        long user = createUser("wp6s25d", "JUNIOR");

        assertThat(stats(admin, "7").path("days").asInt()).isEqualTo(7);
        assertThat(stats(admin, "90").path("days").asInt()).isEqualTo(90);
        for (String days : new String[] {"0", "91", "-1"}) {
            mockMvc.perform(
                            get("/api/admin/explanation-reports/stats")
                                    .param("days", days)
                                    .header(HttpHeaders.AUTHORIZATION, admin))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"));
        }
        mockMvc.perform(
                        get("/api/admin/explanation-reports/stats")
                                .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/explanation-reports/stats"))
                .andExpect(status().isUnauthorized());
    }

    private static long count(Iterable<ExplanationFeedbackMapper.LevelCount> counts, Level level) {
        for (ExplanationFeedbackMapper.LevelCount c : counts) {
            if (c.level() == level) {
                return c.count();
            }
        }
        return 0;
    }

    @Test
    void AC25_지운_분석은_묶음_신고_전환_어디에도_세지_않는다() throws Exception {
        long owner = createUser("wp6s25e", "JUNIOR");
        String admin = adminBearer(createUser("wp6s25admin2", "JUNIOR"));
        // 기간 밖에 끝난 분석: 지우면 updated_at이 오늘로 바뀌어도 기간 안 묶음이 되면 안 된다
        Fixture old = fixture(owner, true);
        jdbc.update(
                "UPDATE analyses SET updated_at = ? WHERE id = ?",
                LocalDateTime.now(KST).minusDays(60),
                old.id());
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        insertReport(owner, old.id(), "JUNIOR", old.fileA(), "summary", "LEVEL_MISMATCH", now);
        JsonNode before = stats(admin, null);

        jdbc.update(
                "UPDATE analyses SET deleted_at = ?, updated_at = ? WHERE id = ?",
                now,
                now,
                old.id());
        JsonNode after = stats(admin, null);

        for (String lv : new String[] {"JUNIOR", "SENIOR"}) {
            assertThat(
                            level(before, lv).path("explanationSets").asLong()
                                    - level(after, lv).path("explanationSets").asLong())
                    .as(lv + " 묶음")
                    .isEqualTo("SENIOR".equals(lv) ? 1 : 0);
        }
        assertThat(
                        level(before, "JUNIOR").at("/reports/LEVEL_MISMATCH").asLong()
                                - level(after, "JUNIOR").at("/reports/LEVEL_MISMATCH").asLong())
                .isEqualTo(1);
        assertThat(switchCount(before, "JUNIOR", "SENIOR") - switchCount(after, "JUNIOR", "SENIOR"))
                .isEqualTo(1);
    }

    @Test
    void AC25_같은_분석의_수준_안_맞음_신고_여러_건은_묶음_하나로_센다() {
        long owner = createUser("wp6s25f", "JUNIOR");
        long reporter = createUser("wp6s25g", "JUNIOR");
        LocalDateTime since = LocalDateTime.now(KST).minusDays(1);
        long before = count(feedbackMapper.countMismatchSets(since), Level.JUNIOR);
        Fixture a = fixture(owner, true);
        Fixture b = fixture(owner, true);
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        insertReport(reporter, a.id(), "JUNIOR", a.fileA(), "summary", "LEVEL_MISMATCH", now);
        insertReport(reporter, a.id(), "JUNIOR", a.fileA(), "whyThisWay", "LEVEL_MISMATCH", now);
        insertReport(owner, a.id(), "JUNIOR", a.fileB(), "summary", "LEVEL_MISMATCH", now);

        assertThat(count(feedbackMapper.countMismatchSets(since), Level.JUNIOR) - before)
                .isEqualTo(1);

        insertReport(reporter, b.id(), "JUNIOR", b.fileA(), "summary", "LEVEL_MISMATCH", now);

        assertThat(count(feedbackMapper.countMismatchSets(since), Level.JUNIOR) - before)
                .isEqualTo(2);
    }
}
