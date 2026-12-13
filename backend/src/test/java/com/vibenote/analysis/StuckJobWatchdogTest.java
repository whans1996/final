package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.flow.FlowResult;
import com.vibenote.analysis.flow.FlowService;
import com.vibenote.common.TestBlobs;
import com.vibenote.quiz.QuizStatus;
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
                "INSERT INTO analysis_flows (analysis_id, endpoint, status, created_at, updated_at,"
                        + " started_at) VALUES (?, ?, 'PENDING', ?, ?, ?)",
                analysisId,
                endpoint,
                updatedAt,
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
                "INSERT INTO analysis_interviews (analysis_id, status, created_at, updated_at,"
                        + " started_at) VALUES (?, 'PENDING', ?, ?, ?)",
                analysisId,
                updatedAt,
                updatedAt,
                updatedAt);
        return lastId("analysis_interviews");
    }

    private long pitch(long analysisId, LocalDateTime updatedAt) {
        jdbc.update(
                "INSERT INTO analysis_pitches (analysis_id, status, created_at, updated_at,"
                        + " started_at) VALUES (?, 'PENDING', ?, ?, ?)",
                analysisId,
                updatedAt,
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
                        + " updated_at, started_at) VALUES (?, ?, '내 답입니다 열 글자 이상', 'PENDING', ?,"
                        + " ?, ?)",
                lastId("interview_questions"),
                userId,
                updatedAt,
                updatedAt,
                updatedAt);
        return lastId("interview_answers");
    }

    private long fileExplain(long analysisId, String path, LocalDateTime requestedAt) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash,"
                        + " explain_status, explain_requested_at, explain_started_at) VALUES (?, ?,"
                        + " 'other', FALSE, SHA2(?, 256), 'PENDING', ?, ?)",
                analysisId,
                path,
                TestBlobs.put(jdbc, "class " + path + " {}"),
                requestedAt,
                requestedAt);
        return lastId("analysis_files");
    }

    private long levelRun(long analysisId, long userId, String level, LocalDateTime requestedAt) {
        jdbc.update(
                "INSERT INTO analysis_level_runs (analysis_id, level, status, requested_by,"
                        + " requested_at, started_at) VALUES (?, ?, 'RUNNING', ?, ?, ?)",
                analysisId,
                level,
                userId,
                requestedAt,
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
                        + " save_original, original_text, sentence_count, requested_at, started_at)"
                        + " VALUES (?, ?, 'CHECK', 'PENDING', ?, '자소서 원문', 1, ?, ?)",
                userId,
                analysisId,
                saveOriginal,
                requestedAt,
                requestedAt);
        return jdbc.queryForObject("SELECT MAX(id) FROM cover_letter_checks", Long.class);
    }

    private String originalText(long id) {
        return jdbc.queryForObject(
                "SELECT original_text FROM cover_letter_checks WHERE id = ?", String.class, id);
    }

    // ── #386: 감시 FAILED → 다시 시도 → 옛 스레드의 늦은 저장은 0행, 새 시도 결과만 남는다 ──

    @Autowired com.vibenote.analysis.flow.FlowMapper flowMapper;
    @Autowired com.vibenote.interview.InterviewMapper interviewMapper;
    @Autowired com.vibenote.interview.PitchMapper pitchMapper;
    @Autowired com.vibenote.analysis.AnalysisMapper analysisMapper;
    @Autowired com.vibenote.interview.InterviewSaveService interviewSaveService;
    @Autowired com.vibenote.interview.PitchSaveService pitchSaveService;
    @Autowired com.vibenote.interview.InterviewFeedbackSaveService feedbackSaveService;
    @Autowired com.vibenote.analysis.explain.FileExplainRequestService fileExplainService;

    private int attempt(String table, String column, long id) {
        return jdbc.queryForObject(
                "SELECT " + column + " FROM " + table + " WHERE id = ?", Integer.class, id);
    }

    @Test
    void 이슈386_다시_시도한_흐름에_옛_스레드의_늦은_실패와_결과는_저장되지_않고_새_시도만_저장된다() {
        long userId = createUser("wp2att1", "JUNIOR");
        long analysisId = analysis(userId, "DONE", minutesAgo(0), false);
        long id = flow(analysisId, "GET /api/retry", minutesAgo(20));
        int old = attempt("analysis_flows", "attempt", id);
        watchdog.sweep();
        assertThat(flowMapper.resetFailed(id, 3, minutesAgo(0))).isEqualTo(1);
        assertThat(attempt("analysis_flows", "attempt", id)).isEqualTo(old + 1);

        flowService.markFailed(id, com.vibenote.common.exception.ErrorCode.LLM_503, old);
        flowService.complete(id, new FlowResult("옛 요약", List.of()), old);
        assertThat(flowStatus(id)).isEqualTo("PENDING");

        flowService.complete(id, new FlowResult("새 요약", List.of()), old + 1);
        assertThat(flowStatus(id)).isEqualTo("DONE");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT summary FROM analysis_flows WHERE id = ?",
                                String.class,
                                id))
                .isEqualTo("새 요약");
    }

    @Test
    void 이슈386_다시_시도한_면접_질문_소개_자료에_옛_스레드의_늦은_저장은_0행이다() {
        long userId = createUser("wp2att2", "JUNIOR");
        long analysisId = analysis(userId, "DONE", minutesAgo(0), false);
        long interviewId = interview(analysisId, minutesAgo(20));
        long pitchId = pitch(analysisId, minutesAgo(20));
        int oldInterview = attempt("analysis_interviews", "attempt", interviewId);
        int oldPitch = attempt("analysis_pitches", "attempt", pitchId);
        watchdog.sweep();
        assertThat(interviewMapper.resetFailed(interviewId, 3, minutesAgo(0))).isEqualTo(1);
        assertThat(pitchMapper.resetFailed(pitchId, 3, minutesAgo(0))).isEqualTo(1);

        interviewSaveService.markFailed(
                interviewId, com.vibenote.common.exception.ErrorCode.LLM_503, oldInterview);
        assertThat(interviewSaveService.complete(interviewId, List.of(), List.of(), oldInterview))
                .isFalse();
        pitchSaveService.markFailed(
                pitchId, com.vibenote.common.exception.ErrorCode.LLM_503, oldPitch);
        assertThat(pitchSaveService.complete(pitchId, null, oldPitch)).isFalse();
        assertThat(status("analysis_interviews", interviewId)).isEqualTo("PENDING");
        assertThat(status("analysis_pitches", pitchId)).isEqualTo("PENDING");

        assertThat(
                        interviewSaveService.complete(
                                interviewId, List.of(), List.of(), oldInterview + 1))
                .isTrue();
        assertThat(status("analysis_interviews", interviewId)).isEqualTo("DONE");
        assertThat(pitchSaveService.complete(pitchId, null, oldPitch + 1)).isTrue();
        assertThat(status("analysis_pitches", pitchId)).isEqualTo("DONE");
    }

    @Test
    void 이슈386_다시_요청한_답_피드백과_파일_설명에_옛_스레드의_늦은_저장은_0행이다() {
        long userId = createUser("wp2att3", "JUNIOR");
        long analysisId = analysis(userId, "DONE", minutesAgo(0), false);
        long interviewId = interview(analysisId, minutesAgo(0));
        jdbc.update("UPDATE analysis_interviews SET status = 'DONE' WHERE id = ?", interviewId);
        long answerId = answer(userId, interviewId, 1, minutesAgo(20));
        long fileId = fileExplain(analysisId, "Retry.java", minutesAgo(20));
        // 복습에 넣을 공개 카드 (옛 시도의 늦은 저장이면 복습 계획도 넣지 않아야 한다).
        // source는 SEED가 아니게 둔다: DB를 같이 쓰는 시드 검사(SeedConceptsTest·NcsUnitSeedTest)에 섞이지 않게
        jdbc.update("DELETE FROM concepts WHERE name = '이슈386 카드'");
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source) VALUES"
                        + " ('이슈386 카드', 'spring', 'JUNIOR', '요약', 'PUBLISHED', 'AI')");
        long concept = lastId("concepts");
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id) VALUES (?, ?)",
                analysisId,
                concept);
        int oldAnswer = attempt("interview_answers", "attempt", answerId);
        int oldFile = attempt("analysis_files", "explain_attempt", fileId);
        watchdog.sweep();
        assertThat(interviewMapper.resetAnswerFailed(answerId, minutesAgo(0))).isEqualTo(1);
        analysisMapper.startFileExplain(fileId, minutesAgo(0));
        assertThat(attempt("interview_answers", "attempt", answerId)).isEqualTo(oldAnswer + 1);
        assertThat(attempt("analysis_files", "explain_attempt", fileId)).isEqualTo(oldFile + 1);

        var parsed =
                new com.vibenote.interview.InterviewFeedbackParser.Parsed(
                        List.of(1),
                        List.of(),
                        List.of(),
                        List.of(concept),
                        "옛 조언",
                        com.vibenote.interview.FeedbackGrade.GOOD,
                        null,
                        null,
                        List.of());
        assertThat(feedbackSaveService.complete(answerId, analysisId, parsed, oldAnswer)).isFalse();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id = ?",
                                Integer.class,
                                userId))
                .isZero();
        feedbackSaveService.markFailed(
                answerId, com.vibenote.common.exception.ErrorCode.LLM_503, oldAnswer);
        fileExplainService.markDone(
                analysisId,
                new com.vibenote.analysis.explain.FileExplanation(fileId, "옛 역할", "옛 요약"),
                oldFile);
        fileExplainService.markFailed(fileId, oldFile);

        assertThat(status("interview_answers", answerId)).isEqualTo("PENDING");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT explain_status FROM analysis_files WHERE id = ?",
                                String.class,
                                fileId))
                .isEqualTo("PENDING");

        assertThat(feedbackSaveService.complete(answerId, analysisId, parsed, oldAnswer + 1))
                .isTrue();
        assertThat(status("interview_answers", answerId)).isEqualTo("DONE");
    }

    // ── UC-1 S1·S2·S5: 대기열에서 기다린 시간은 세지 않는다 ──

    @Autowired com.vibenote.analysis.concept.ConceptRerunService conceptRerunService;

    @Test
    void UC1_AC1_오래_대기한_QUEUED_분석은_감시가_건드리지_않고_재시작_복구만_FAILED로_바꾼다() {
        long userId = createUser("uc1queued", "JUNIOR");
        long queued = analysis(userId, "QUEUED", minutesAgo(90), false);
        long running = analysis(userId, "FETCHING", minutesAgo(31), false);

        watchdog.sweep();

        assertThat(analysisRow(queued).get("status")).isEqualTo("QUEUED");
        assertThat(analysisRow(running).get("status")).isEqualTo("FAILED");
        assertThat(analysisService.failInterrupted("재시작")).isPositive();
        assertThat(analysisRow(queued).get("status")).isEqualTo("FAILED");
    }

    @Test
    void UC1_AC3_AC4_시작하지_않은_대기_작업은_오래돼도_남고_시작한_뒤_오래된_것만_FAILED() {
        long userId = createUser("uc1wait", "JUNIOR");
        long analysisId = analysis(userId, "DONE", minutesAgo(0), false);
        long waiting = flow(analysisId, "GET /api/wait", minutesAgo(40));
        jdbc.update("UPDATE analysis_flows SET started_at = NULL WHERE id = ?", waiting);
        long startedLate = flow(analysisId, "GET /api/late-start", minutesAgo(40));
        jdbc.update(
                "UPDATE analysis_flows SET started_at = ? WHERE id = ?",
                minutesAgo(3),
                startedLate);
        long stuck = flow(analysisId, "GET /api/stuck", minutesAgo(40));
        long waitingAnswer =
                answer(userId, interview(analysisId, minutesAgo(0)), 1, minutesAgo(40));
        jdbc.update("UPDATE interview_answers SET started_at = NULL WHERE id = ?", waitingAnswer);
        long waitingLetter = coverLetter(userId, analysisId, false, minutesAgo(40));
        jdbc.update("UPDATE cover_letter_checks SET started_at = NULL WHERE id = ?", waitingLetter);

        watchdog.sweep();

        assertThat(flowStatus(waiting)).isEqualTo("PENDING");
        assertThat(flowStatus(startedLate)).isEqualTo("PENDING");
        assertThat(flowStatus(stuck)).isEqualTo("FAILED");
        assertThat(status("interview_answers", waitingAnswer)).isEqualTo("PENDING");
        assertThat(status("cover_letter_checks", waitingLetter)).isEqualTo("PENDING");
        // 재시작 복구는 대기 중인 것도 모두 실패시킨다
        assertThat(flowService.failInterrupted()).isPositive();
        assertThat(flowStatus(waiting)).isEqualTo("FAILED");
    }

    @Test
    void UC1_AC4_실행기가_시작하면_시작_시각을_채우고_다시_요청하면_비운다() {
        long userId = createUser("uc1mark", "JUNIOR");
        long analysisId = analysis(userId, "DONE", minutesAgo(0), false);
        long id = flow(analysisId, "GET /api/mark", minutesAgo(40));
        jdbc.update("UPDATE analysis_flows SET started_at = NULL WHERE id = ?", id);

        flowService.markStarted(id);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT started_at FROM analysis_flows WHERE id = ?",
                                LocalDateTime.class,
                                id))
                .isAfter(minutesAgo(1));

        jdbc.update("UPDATE analysis_flows SET status = 'FAILED' WHERE id = ?", id);
        assertThat(flowMapper.resetFailed(id, 3, minutesAgo(0))).isEqualTo(1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT started_at FROM analysis_flows WHERE id = ?",
                                LocalDateTime.class,
                                id))
                .isNull();

        // 개념 다시 뽑기·퀴즈 재생성·파일 설명 다시 요청도 시작 시각을 비운다 (UC-1 리뷰 권장 1)
        jdbc.update(
                "UPDATE analyses SET concept_started_at = ?, quiz_status = 'FAILED',"
                        + " quiz_started_at = ? WHERE id = ?",
                minutesAgo(30),
                minutesAgo(30),
                analysisId);
        conceptMapper.startRerun(analysisId);
        assertThat(analysisMapper.startQuizRegeneration(analysisId, userId, 3)).isEqualTo(1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT concept_started_at IS NULL AND quiz_started_at IS NULL"
                                        + " FROM analyses WHERE id = ?",
                                Boolean.class,
                                analysisId))
                .isTrue();
    }

    @Autowired com.vibenote.analysis.concept.AnalysisConceptMapper conceptMapper;

    @Test
    void UC1_AC6_감시로_실패한_옛_실행은_다시_요청한_결과를_덮지_못한다() {
        long userId = createUser("uc1attempt", "JUNIOR");
        long id = analysis(userId, "DONE", minutesAgo(0), false);
        // 옛 실행: 퀴즈 재생성 1번째·개념 다시 뽑기 1번째로 시작했다가 감시가 FAILED로 바꿈
        jdbc.update(
                "UPDATE analyses SET quiz_status = 'FAILED', quiz_regenerations = 1,"
                        + " concept_status = 'FAILED', concept_reruns = 1 WHERE id = ?",
                id);
        // 다시 요청 → 2번째 실행
        assertThat(analysisMapper.startQuizRegeneration(id, userId, 3)).isEqualTo(1);
        conceptMapper.startRerun(id);

        // 늦게 끝난 옛 실행(번호 1)은 저장도 실패 기록도 하지 못한다
        assertThat(analysisService.finishQuizRegeneration(id, QuizStatus.READY, 1)).isFalse();
        analysisService.failQuizRegeneration(id, 1);
        assertThat(conceptMapper.lockRerunning(id, 1)).isEmpty();
        assertThat(conceptMapper.finishRerun(id, true, 1)).isZero();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT CONCAT(quiz_status, '/', concept_status) FROM analyses"
                                        + " WHERE id = ?",
                                String.class,
                                id))
                .isEqualTo("GENERATING/RUNNING");

        // 새 실행(번호 2)은 그대로 끝낸다
        assertThat(analysisService.quizAttempt(id)).isEqualTo(2);
        assertThat(analysisService.finishQuizRegeneration(id, QuizStatus.READY, 2)).isTrue();
        assertThat(conceptMapper.lockRerunning(id, 2)).isPresent();
        assertThat(conceptMapper.finishRerun(id, true, 2)).isEqualTo(1);
    }

    @Test
    void UC1_AC6_개념_다시_뽑기와_퀴즈_재생성은_시작한_뒤_15분이_지나면_FAILED_시작_전이면_그대로() {
        long userId = createUser("uc1rerun", "JUNIOR");
        long stuck = analysis(userId, "DONE", minutesAgo(0), false);
        long waiting = analysis(userId, "DONE", minutesAgo(0), false);
        jdbc.update(
                "UPDATE analyses SET concept_status = 'RUNNING', concept_started_at = ?,"
                        + " quiz_status = 'GENERATING', quiz_started_at = ? WHERE id = ?",
                minutesAgo(16),
                minutesAgo(16),
                stuck);
        jdbc.update(
                "UPDATE analyses SET concept_status = 'RUNNING', quiz_status = 'GENERATING'"
                        + " WHERE id = ?",
                waiting);

        watchdog.sweep();

        assertThat(analysisRow(stuck).get("concept_status")).isEqualTo("FAILED");
        assertThat(analysisRow(stuck).get("quiz_status")).isEqualTo("FAILED");
        assertThat(analysisRow(waiting).get("concept_status")).isEqualTo("RUNNING");
        assertThat(analysisRow(waiting).get("quiz_status")).isEqualTo("GENERATING");

        conceptRerunService.markStarted(waiting);
        analysisService.markQuizStarted(waiting);
        assertThat(analysisRow(waiting).get("concept_started_at")).isNotNull();
        assertThat(analysisRow(waiting).get("quiz_started_at")).isNotNull();
    }
}
