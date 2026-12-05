package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.flow.FlowResult;
import com.vibenote.analysis.flow.FlowService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** WP-2 AC25·AC26 (N3): 오래 멈춘 작업을 감시가 FAILED로 바꾸고, 늦게 끝난 작업의 저장은 FAILED를 덮지 못한다. */
class StuckJobWatchdogTest extends AnalysisTestSupport {

    @Autowired StuckJobWatchdog watchdog;
    @Autowired AnalysisService analysisService;
    @Autowired FlowService flowService;

    private LocalDateTime minutesAgo(long minutes) {
        return LocalDateTime.now(KST).withNano(0).minusMinutes(minutes);
    }

    private long analysis(long userId, String status, LocalDateTime updatedAt, boolean deleted) {
        long id = insertAnalysis(userId, status, null, deleted, "stuck");
        jdbc.update("UPDATE analyses SET updated_at = ? WHERE id = ?", updatedAt, id);
        return id;
    }

    private long flow(long analysisId, String endpoint, LocalDateTime updatedAt) {
        jdbc.update(
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, created_at, updated_at)"
                        + " VALUES (?, ?, 'PENDING', ?, ?)",
                analysisId,
                endpoint,
                updatedAt,
                updatedAt);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analysis_flows WHERE analysis_id = ?", Long.class, analysisId);
    }

    private String flowStatus(long flowId) {
        return jdbc.queryForObject(
                "SELECT status FROM analysis_flows WHERE id = ?", String.class, flowId);
    }

    @Test
    void WP2_AC25_30분보다_오래_멈춘_분석만_FAILED가_되고_최근_분석과_지운_분석은_그대로다() {
        long userId = createUser("wp2stuck1", "JUNIOR");
        long stuck = analysis(userId, "EXPLAINING", minutesAgo(31), false);
        long recent = analysis(userId, "EXPLAINING", minutesAgo(10), false);
        long deleted = analysis(userId, "EXPLAINING", minutesAgo(60), true);

        watchdog.sweep();

        Map<String, Object> row = analysisRow(stuck);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("ANALYSIS_500");
        assertThat(row.get("error_message")).isEqualTo("작업이 너무 오래 걸려 중단했습니다. 다시 요청해 주세요.");
        assertThat(analysisRow(recent).get("status")).isEqualTo("EXPLAINING");
        assertThat(analysisRow(deleted).get("status")).isEqualTo("EXPLAINING");
    }

    @Test
    void WP2_AC25_15분보다_오래_PENDING인_실행_흐름만_FAILED가_된다() {
        long userId = createUser("wp2stuck2", "JUNIOR");
        long analysisId = analysis(userId, "DONE", minutesAgo(0), false);
        long stuck = flow(analysisId, "GET /api/a", minutesAgo(16));
        long recent = flow(analysisId, "GET /api/b", minutesAgo(5));

        watchdog.sweep();

        assertThat(flowStatus(stuck)).isEqualTo("FAILED");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT error_code FROM analysis_flows WHERE id = ?",
                                String.class,
                                stuck))
                .isEqualTo("ANALYSIS_500");
        assertThat(flowStatus(recent)).isEqualTo("PENDING");
    }

    @Test
    void WP2_AC26_감시가_FAILED로_바꾼_분석에_늦은_단계_저장과_완료는_0행이라_FAILED가_남는다() {
        long userId = createUser("wp2stuck3", "JUNIOR");
        long stuck = analysis(userId, "EXPLAINING", minutesAgo(45), false);
        watchdog.sweep();

        assertThat(analysisService.advance(stuck, AnalysisStatus.QUIZ, 90)).isFalse();
        analysisService.complete(stuck);

        assertThat(analysisRow(stuck).get("status")).isEqualTo("FAILED");
    }

    @Test
    void WP2_AC26_감시가_FAILED로_바꾼_흐름에_늦게_온_결과는_저장되지_않는다() {
        long userId = createUser("wp2stuck4", "JUNIOR");
        long analysisId = analysis(userId, "DONE", minutesAgo(0), false);
        long stuck = flow(analysisId, "GET /api/late", minutesAgo(20));
        watchdog.sweep();

        flowService.complete(stuck, new FlowResult("늦은 요약", List.of()));

        assertThat(flowStatus(stuck)).isEqualTo("FAILED");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT summary FROM analysis_flows WHERE id = ?",
                                String.class,
                                stuck))
                .isNull();
    }
}
