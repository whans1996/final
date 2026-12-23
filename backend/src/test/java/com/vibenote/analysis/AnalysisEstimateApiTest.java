package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * WP-4 AC21 예상 시간 (docs/specs/WP-4-analysis-request.md). 최근 DONE 분석 20개(전체 회원)의 소요 시간 중앙값. 다른 테스트가
 * 남긴 분석과 섞이지 않게 완료 시각을 먼 미래로 둔 20개로 표본 창을 채운다.
 */
class AnalysisEstimateApiTest extends AnalysisTestSupport {

    private static final LocalDateTime FUTURE = LocalDateTime.of(2099, 1, 1, 0, 0);

    @Autowired AnalysisService analysisService;

    /** 소요 시간 10, 20, …, 200초인 DONE 20개 → 중앙값 (100 + 110) / 2 = 105. */
    private void fillWindow(long userId) {
        for (int i = 1; i <= 20; i++) {
            LocalDateTime created = FUTURE.plusMinutes(i);
            long id = insertAnalysis(userId, "DONE", created, false, "a" + i);
            jdbc.update(
                    "UPDATE analyses SET progress = 100, completed_at = ? WHERE id = ?",
                    created.plusSeconds(10L * i),
                    id);
        }
    }

    @Test
    void AC21_최근_DONE_20개의_소요_시간_중앙값과_표본_수를_준다() throws Exception {
        long userId = createUser("wp4ac21", "JUNIOR");
        fillWindow(userId);

        mockMvc.perform(get("/api/analyses/estimate").header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.typicalSeconds").value(105))
                .andExpect(jsonPath("$.sampleSize").value(20));
    }

    @Test
    void AC21_진행_중_상태는_남은_시간을_주고_대기_중이나_끝난_분석은_null이다() throws Exception {
        long userId = createUser("wp4ac21s", "JUNIOR");
        fillWindow(userId);
        long running = insertAnalysis(userId, "EXPLAINING", null, false, "running");
        jdbc.update("UPDATE analyses SET progress = 40 WHERE id = ?", running);
        long queued = insertAnalysis(userId, "QUEUED", null, false, "queued");

        // round(105 × (100 − 40) / 100) = 63
        mockMvc.perform(
                        get("/api/analyses/{id}/status", running)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedSecondsLeft").value(63));
        mockMvc.perform(
                        get("/api/analyses/{id}/status", queued)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedSecondsLeft").doesNotExist());
        long done =
                jdbc.queryForObject(
                        "SELECT MIN(id) FROM analyses WHERE user_id = ?", Long.class, userId);
        mockMvc.perform(
                        get("/api/analyses/{id}/status", done)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedSecondsLeft").doesNotExist());
    }

    @Test
    void AC21_DONE이_되면_완료_시각을_남긴다() {
        long userId = createUser("wp4ac21c", "JUNIOR");
        long id = insertAnalysis(userId, "QUIZ", null, false, "quiz");

        analysisService.complete(id);

        assertThat(analysisRow(id).get("completed_at")).isNotNull();
    }

    @Test
    void AC21_예상은_로그인이_필요하다() throws Exception {
        mockMvc.perform(get("/api/analyses/estimate")).andExpect(status().isUnauthorized());
    }

    @Test
    void AC21_중앙값은_표본이_3개_미만이면_null이고_짝수면_가운데_둘의_평균을_반올림한다() {
        assertThat(AnalysisService.typicalSeconds(List.of())).isNull();
        assertThat(AnalysisService.typicalSeconds(List.of(10L, 20L))).isNull();
        assertThat(AnalysisService.typicalSeconds(List.of(30L, 10L, 20L))).isEqualTo(20);
        assertThat(AnalysisService.typicalSeconds(List.of(41L, 10L, 31L, 20L))).isEqualTo(26);
    }
}
