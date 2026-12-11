package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.common.exception.ErrorCode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** I-1a AC6(질문 교체)·AC4(FAILED는 질문 없음). */
class InterviewSaveServiceTest extends InterviewTestSupport {

    @Autowired InterviewSaveService saveService;

    static GeneratedQuestion question(int no, long fileId) {
        return new GeneratedQuestion(
                no,
                InterviewCategory.TECH_CHOICE,
                "새 질문 " + no,
                List.of("새 포인트"),
                List.of(new InterviewEvidence(fileId, "A.java", 3, 4)),
                List.of(12L));
    }

    @Test
    void AC6_성공하면_이전_질문을_새_질문으로_바꾸고_DONE과_generated_at을_기록한다() {
        long userId = createUser("save1");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long fileId = fileIds(analysisId).get(0);
        long interviewId = insertInterview(analysisId, "PENDING", 1, null);
        insertQuestion(interviewId, 1, fileId, "[]");
        insertQuestion(interviewId, 2, fileId, "[]");
        jdbc.update("UPDATE analysis_interviews SET generated_at = NULL WHERE id = ?", interviewId);

        boolean saved =
                saveService.complete(
                        interviewId,
                        List.of(question(1, fileId), question(2, fileId), question(3, fileId)),
                        List.of());

        assertThat(saved).isTrue();
        Map<String, Object> row = interviewRow(analysisId);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("generated_at")).isNotNull();
        assertThat(row.get("regenerations")).isEqualTo(1);
        List<Map<String, Object>> questions = questionRows(interviewId);
        assertThat(questions)
                .extracting(q -> q.get("question"))
                .containsExactly("새 질문 1", "새 질문 2", "새 질문 3");
        assertThat(questions.get(0).get("category")).isEqualTo("TECH_CHOICE");
        assertThat(questions.get(0).get("generation")).isEqualTo(2);
        // #460 I-4: 이전 묶음은 지우지 않고 보관한다 (답·피드백이 FK CASCADE로 사라지지 않게)
        assertThat(archivedQuestionRows(interviewId))
                .extracting(q -> q.get("generation"))
                .containsExactly(1, 1);
    }

    @Test
    void AC6_이슈460_다시_만들기가_성공해도_이전_묶음의_답은_남는다() {
        long userId = createUser("save4");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long fileId = fileIds(analysisId).get(0);
        long interviewId = insertInterview(analysisId, "PENDING", 1, null);
        insertQuestion(interviewId, 1, fileId, "[]");
        long old = (Long) questionRows(interviewId).get(0).get("id");
        jdbc.update(
                "INSERT INTO interview_answers (question_id, user_id, answer, status, requested_at,"
                        + " created_at, updated_at) VALUES (?, ?, '내 답입니다 열 자 넘게', 'DONE', NOW(),"
                        + " NOW(), NOW())",
                old,
                userId);

        saveService.complete(interviewId, List.of(question(1, fileId)), List.of());

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM interview_answers WHERE question_id = ?",
                                Integer.class,
                                old))
                .isEqualTo(1);
        assertThat(archivedQuestionRows(interviewId))
                .extracting(q -> q.get("id"))
                .containsExactly(old);
    }

    @Test
    void AC6_이미_끝났으면_바꾸지_않는다() {
        long userId = createUser("save2");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long fileId = fileIds(analysisId).get(0);
        long interviewId = insertInterview(analysisId, "FAILED", 0, "ANALYSIS_500");

        boolean saved = saveService.complete(interviewId, List.of(question(1, fileId)), List.of());

        assertThat(saved).isFalse();
        assertThat(interviewRow(analysisId).get("status")).isEqualTo("FAILED");
        assertThat(questionRows(interviewId)).isEmpty();
    }

    @Test
    void AC6_이슈460_실패하면_이전_질문을_그대로_두고_FAILED다() {
        long userId = createUser("save3");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long fileId = fileIds(analysisId).get(0);
        long interviewId = insertInterview(analysisId, "PENDING", 1, null);
        insertQuestion(interviewId, 1, fileId, "[]");

        saveService.markFailed(interviewId, ErrorCode.LLM_502);

        Map<String, Object> row = interviewRow(analysisId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("error_code")).isEqualTo("LLM_502");
        // #460 I-4 (AC6 개정): 다시 만들기가 실패해도 이전 묶음·답이 그대로 보인다
        assertThat(questionRows(interviewId)).hasSize(1);
    }
}
