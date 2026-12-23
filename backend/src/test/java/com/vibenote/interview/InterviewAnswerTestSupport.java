package com.vibenote.interview;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * I-1b 통합 테스트 공통. DONE 면접과 질문 하나(근거 = controller 파일 L1-L2, 포인트 1개)를 만든다. 정리는 {@link
 * InterviewTestSupport}가 회원을 지워 CASCADE로 한다 (답·복습 계획 포함).
 */
abstract class InterviewAnswerTestSupport extends InterviewTestSupport {

    static final String VALID_ANSWER = "TodoController가 요청을 받아 TodoService에 넘깁니다.";

    /** DONE 분석·DONE 면접·질문 1개. */
    record Fixture(long userId, long analysisId, long interviewId, long questionId) {}

    Fixture done(String name, Long... conceptIds) {
        long userId = createUser(name);
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "DONE", 0, null);
        StringBuilder ids = new StringBuilder("[");
        for (int i = 0; i < conceptIds.length; i++) {
            ids.append(i == 0 ? "" : ",").append(conceptIds[i]);
            link(analysisId, conceptIds[i], "쓰임 " + i);
        }
        ids.append(']');
        insertQuestion(interviewId, 1, fileIds(analysisId).get(0), ids.toString());
        long questionId =
                jdbc.queryForObject(
                        "SELECT id FROM interview_questions WHERE interview_id = ?",
                        Long.class,
                        interviewId);
        return new Fixture(userId, analysisId, interviewId, questionId);
    }

    long insertAnswer(long questionId, long userId, String status, String errorCode) {
        return insertAnswer(questionId, userId, status, errorCode, null, null);
    }

    long insertAnswer(
            long questionId,
            long userId,
            String status,
            String errorCode,
            String grade,
            String feedbackJson) {
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        jdbc.update(
                "INSERT INTO interview_answers (question_id, user_id, answer, status, error_code,"
                        + " grade, feedback, feedback_at, requested_at, created_at, updated_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                questionId,
                userId,
                VALID_ANSWER,
                status,
                errorCode,
                grade,
                feedbackJson,
                status.equals("DONE") ? now : null,
                now,
                now,
                now);
        long id =
                jdbc.queryForObject(
                        "SELECT MAX(id) FROM interview_answers WHERE question_id = ?",
                        Long.class,
                        questionId);
        // 실제 접수처럼 하루 한도 사용 기록도 남긴다 (V92, FAILED는 세지 않는다)
        if (!status.equals("FAILED")) {
            jdbc.update(
                    "INSERT INTO interview_feedback_usages (user_id, answer_id, requested_at)"
                            + " VALUES (?, ?, ?)",
                    userId,
                    id,
                    now);
        }
        return id;
    }

    Map<String, Object> answerRow(long answerId) {
        return jdbc.queryForMap("SELECT * FROM interview_answers WHERE id = ?", answerId);
    }

    /**
     * 그 회원의 답 id 전체. 비동기 피드백 생성은 앞 테스트가 접수한 것이 늦게 공유 목에 닿을 수 있어 {@code never()} 검증을 이 테스트의 답 id로 좁힐
     * 때 쓴다 (#404, WP-9 AC43).
     */
    List<Long> answerIdsOf(long userId) {
        return jdbc.queryForList(
                "SELECT id FROM interview_answers WHERE user_id = ?", Long.class, userId);
    }

    int answerCount(long questionId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM interview_answers WHERE question_id = ?",
                Integer.class,
                questionId);
    }
}
