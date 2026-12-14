package com.vibenote.quiz.report;

import java.time.LocalDateTime;

/** quiz_question_reports 행 (V68). */
public record QuizReport(
        long id,
        long userId,
        long questionId,
        QuizReportReason reason,
        String comment,
        QuizReportStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
