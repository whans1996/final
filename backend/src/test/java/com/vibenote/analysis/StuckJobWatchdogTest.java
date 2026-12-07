package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.flow.FlowResult;
import com.vibenote.analysis.flow.FlowService;
import com.vibenote.common.TestBlobs;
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

    private String status(String table, long id) {
        return jdbc.queryForObject(
                "SELECT status FROM " + table + " WHERE id = ?", String.class, id);
    }

    private long lastId(String table) {
        return jdbc.queryForObject("SELECT MAX(id) FROM " + table, Long.class);
    }

    private long interview(long analysisId, LocalDateTime updatedAt) {
        jdbc.update(
                "INSERT INTO analysis_interviews (analysis_id, status, created_at, updated_at)"
                        + " VALUES (?, 'PENDING', ?, ?)",
                analysisId,
                updatedAt,
                updatedAt);
        return lastId("analysis_interviews");
    }

    private long pitch(long analysisId, LocalDateTime updatedAt) {
        jdbc.update(
                "INSERT INTO analysis_pitches (analysis_id, status, created_at, updated_at)"
                        + " VALUES (?, 'PENDING', ?, ?)",
                analysisId,
                updatedAt,
                updatedAt);
        return lastId("analysis_pitches");
    }

    private long answer(long userId, long interviewId, int no, LocalDateTime updatedAt) {
        jdbc.update(
                "INSERT INTO interview_questions (interview_id, no, category, question, key_points,"
                        + " evidence, concept_ids) VALUES (?, ?, 'STRUCTURE', '질문', '[\"a\"]',"
                        + " '[]', '[]')",
                interviewId,
                no);
        jdbc.update(
                "INSERT INTO interview_answers (question_id, user_id, answer, status, created_at,"
                        + " updated_at) VALUES (?, ?, '내 답입니다 열 글자 이상', 'PENDING', ?, ?)",
                lastId("interview_questions"),
                userId,
                updatedAt,
                updatedAt);
        return lastId("interview_answers");
    }

    private long fileExplain(long analysisId, String path, LocalDateTime requestedAt) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash,"
                        + " explain_status, explain_requested_at) VALUES (?, ?, 'other', FALSE,"
                        + " SHA2(?, 256), 'PENDING', ?)",
                analysisId,
                path,
                TestBlobs.put(jdbc, "class " + path + " {}"),
                requestedAt);
        return lastId("analysis_files");
    }

    private long levelRun(long analysisId, long userId, String level, LocalDateTime requestedAt) {
        jdbc.update(
                "INSERT INTO analysis_level_runs (analysis_id, level, status, requested_by,"
                        + " requested_at) VALUES (?, ?, 'RUNNING', ?, ?)",
                analysisId,
                level,
                userId,
                requestedAt);
        return lastId("analysis_level_runs");
    }

    @Test
    void WP2_AC25_면접_질문_소개_자료_답_피드백_파일_설명은_15분_수준_전환은_30분보다_오래된_것만_FAILED() {
        long userId = createUser("wp2stuck5", "JUNIOR");
        long a1 = analysis(userId, "DONE", minutesAgo(0), false);
        long a2 = analysis(userId, "DONE", minutesAgo(0), false);
        long oldInterview = interview(a1, minutesAgo(16));
        long newInterview = interview(a2, minutesAgo(5));
        long oldPitch = pitch(a1, minutesAgo(16));
        long newPitch = pitch(a2, minutesAgo(5));
        long oldAnswer = answer(userId, newInterview, 1, minutesAgo(16));
        long newAnswer = answer(userId, newInterview, 2, minutesAgo(5));
        long oldFile = fileExplain(a1, "Old.java", minutesAgo(16));
        long newFile = fileExplain(a1, "New.java", minutesAgo(5));
        // 수준 전환은 긴 작업이라 분석과 같은 30분 (spec AC25 구현 때 바꿈)
        long oldRun = levelRun(a1, userId, "BEGINNER", minutesAgo(31));
        long newRun = levelRun(a1, userId, "SENIOR", minutesAgo(20));

        watchdog.sweep();

        assertThat(status("analysis_interviews", oldInterview)).isEqualTo("FAILED");
        assertThat(status("analysis_interviews", newInterview)).isEqualTo("PENDING");
        assertThat(status("analysis_pitches", oldPitch)).isEqualTo("FAILED");
        assertThat(status("analysis_pitches", newPitch)).isEqualTo("PENDING");
        assertThat(status("interview_answers", oldAnswer)).isEqualTo("FAILED");
        assertThat(status("interview_answers", newAnswer)).isEqualTo("PENDING");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT explain_status FROM analysis_files WHERE id = ?",
                                String.class,
                                oldFile))
                .isEqualTo("FAILED");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT explain_status FROM analysis_files WHERE id = ?",
                                String.class,
                                newFile))
                .isEqualTo("PENDING");
        assertThat(status("analysis_level_runs", oldRun)).isEqualTo("FAILED");
        assertThat(status("analysis_level_runs", newRun)).isEqualTo("RUNNING");
    }

    @Test
    void WP9_AC5_15분보다_오래_PENDING인_자소서_검증은_FAILED가_되고_저장_안_할_원문을_지운다() {
        long userId = createUser("wp9stuck", "JUNIOR");
        long analysisId = analysis(userId, "DONE", minutesAgo(0), false);
        long old = coverLetter(userId, analysisId, false, minutesAgo(16));
        long kept = coverLetter(userId, analysisId, true, minutesAgo(16));
        long recent = coverLetter(userId, analysisId, false, minutesAgo(5));

        watchdog.sweep();

        assertThat(status("cover_letter_checks", old)).isEqualTo("FAILED");
        assertThat(originalText(old)).isNull();
        assertThat(status("cover_letter_checks", kept)).isEqualTo("FAILED");
        assertThat(originalText(kept)).isEqualTo("자소서 원문");
        assertThat(status("cover_letter_checks", recent)).isEqualTo("PENDING");
        assertThat(originalText(recent)).isEqualTo("자소서 원문");
    }

    private long coverLetter(
            long userId, long analysisId, boolean saveOriginal, LocalDateTime requestedAt) {
        jdbc.update(
                "INSERT INTO cover_letter_checks (user_id, analysis_id, mode, status,"
                        + " save_original, original_text, sentence_count, requested_at)"
                        + " VALUES (?, ?, 'CHECK', 'PENDING', ?, '자소서 원문', 1, ?)",
                userId,
                analysisId,
                saveOriginal,
                requestedAt);
        return jdbc.queryForObject("SELECT MAX(id) FROM cover_letter_checks", Long.class);
    }

    private String originalText(long id) {
        return jdbc.queryForObject(
                "SELECT original_text FROM cover_letter_checks WHERE id = ?", String.class, id);
    }
}
