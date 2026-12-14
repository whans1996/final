package com.vibenote.quiz.report;

import com.vibenote.quiz.QuizEvidence;
import com.vibenote.quiz.domain.QuestionType;
import java.time.LocalDateTime;

/** 관리자 신고 목록의 문항 한 행 (그 상태의 신고를 문항마다 묶음, UC-2 AC9). */
public record ReportedQuestion(
        long questionId,
        long analysisId,
        QuestionType type,
        String question,
        String[] choices,
        int answerIndex,
        String code,
        String explanation,
        QuizEvidence evidence,
        int reportCount,
        LocalDateTime lastReportedAt) {}
