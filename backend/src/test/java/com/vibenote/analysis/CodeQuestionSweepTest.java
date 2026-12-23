package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.qa.CodeQuestion;
import com.vibenote.analysis.qa.CodeQuestionSaveService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * O-1a AC7·AC8 (#446): 서버 재시작·멈춤으로 PENDING에 남은 코드 질문을 FAILED로 바꾸고 사용 기록을 지워 하루 횟수를 돌려준다. 늦게 끝난 정상
 * 완료와 겹치면 PENDING 조건 갱신이라 한쪽만 이긴다.
 */
class CodeQuestionSweepTest extends AnalysisTestSupport {

    @Autowired StuckJobWatchdog watchdog;
    @Autowired AnalysisRecovery recovery;
    @Autowired CodeQuestionSaveService saveService;

    private LocalDateTime minutesAgo(long minutes) {
        return LocalDateTime.now(KST).withNano(0).minusMinutes(minutes);
    }

    /** PENDING 질문과 사용 기록을 그 시각으로 넣는다. */
    private long pendingQuestion(long userId, long analysisId, LocalDateTime createdAt) {
        jdbc.update(
                "INSERT INTO code_questions (analysis_id, user_id, question, status, created_at)"
                        + " VALUES (?, ?, '질문', 'PENDING', ?)",
                analysisId,
                userId,
                createdAt);
        long id =
                jdbc.queryForObject(
                        "SELECT MAX(id) FROM code_questions WHERE user_id = ?", Long.class, userId);
        jdbc.update(
                "INSERT INTO code_question_usages (user_id, question_id, requested_at) VALUES (?,"
                        + " ?, ?)",
                userId,
                id,
                createdAt);
        return id;
    }

    private String status(long questionId) {
        return jdbc.queryForObject(
                "SELECT status FROM code_questions WHERE id = ?", String.class, questionId);
    }

    private long usages(long questionId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM code_question_usages WHERE question_id = ?",
                Long.class,
                questionId);
    }

    private static CodeQuestion question(long id) {
        CodeQuestion q = new CodeQuestion();
        q.setId(id);
        return q;
    }

    @Test
    void AC7_10분_넘은_PENDING은_FAILED와_사용기록_삭제() {
        long userId = createUser("o1aqa1", "JUNIOR");
        long analysisId = insertAnalysis(userId, "DONE", null, false, "qa");
        long stuck = pendingQuestion(userId, analysisId, minutesAgo(11));

        watchdog.sweep();

        assertThat(status(stuck)).isEqualTo("FAILED");
        assertThat(usages(stuck)).isZero();
    }

    @Test
    void AC7_최근_PENDING은_그대로() {
        long userId = createUser("o1aqa2", "JUNIOR");
        long analysisId = insertAnalysis(userId, "DONE", null, false, "qa");
        long recent = pendingQuestion(userId, analysisId, minutesAgo(5));

        watchdog.sweep();

        assertThat(status(recent)).isEqualTo("PENDING");
        assertThat(usages(recent)).isOne();
    }

    @Test
    void AC7_기동_복구는_이어_갈_스레드가_없으므로_최근_PENDING도_FAILED와_사용기록_삭제() {
        long userId = createUser("o1aqa3", "JUNIOR");
        long analysisId = insertAnalysis(userId, "DONE", null, false, "qa");
        long recent = pendingQuestion(userId, analysisId, minutesAgo(1));

        recovery.recover();

        assertThat(status(recent)).isEqualTo("FAILED");
        assertThat(usages(recent)).isZero();
    }

    @Test
    void AC7_DONE_질문의_사용기록은_정리가_지우지_않는다() {
        long userId = createUser("o1aqa4", "JUNIOR");
        long analysisId = insertAnalysis(userId, "DONE", null, false, "qa");
        long done = pendingQuestion(userId, analysisId, minutesAgo(20));
        jdbc.update("UPDATE code_questions SET status = 'DONE' WHERE id = ?", done);

        watchdog.sweep();
        recovery.recover();

        assertThat(status(done)).isEqualTo("DONE");
        assertThat(usages(done)).isOne();
    }

    @Test
    void AC8_정리_뒤_늦은_complete는_0행() {
        long userId = createUser("o1aqa5", "JUNIOR");
        long analysisId = insertAnalysis(userId, "DONE", null, false, "qa");
        long stuck = pendingQuestion(userId, analysisId, minutesAgo(12));
        watchdog.sweep();

        boolean saved = saveService.complete(question(stuck), true, "늦은 답", List.of());

        assertThat(saved).isFalse();
        assertThat(status(stuck)).isEqualTo("FAILED");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT answer FROM code_questions WHERE id = ?",
                                String.class,
                                stuck))
                .isNull();
        assertThat(usages(stuck)).isZero();
    }

    @Test
    void AC8_complete가_먼저면_정리는_0행이라_DONE과_사용기록이_남는다() {
        long userId = createUser("o1aqa6", "JUNIOR");
        long analysisId = insertAnalysis(userId, "DONE", null, false, "qa");
        long late = pendingQuestion(userId, analysisId, minutesAgo(12));

        boolean saved = saveService.complete(question(late), true, "답", List.of());
        watchdog.sweep();

        assertThat(saved).isTrue();
        assertThat(status(late)).isEqualTo("DONE");
        assertThat(usages(late)).isOne();
    }
}
