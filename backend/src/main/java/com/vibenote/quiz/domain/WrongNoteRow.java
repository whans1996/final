package com.vibenote.quiz.domain;

import com.vibenote.quiz.QuizEvidence;
import java.time.LocalDateTime;

/**
 * 오답 노트 쿼리의 행 (L-1b, {@code QuizMapper.findWrongNotes}). 마지막 답이 틀린 문항 하나. {@code analysisTitle}은 분석
 * 제목 → 프로젝트 이름이고 둘 다 비면 null이다. {@code code}는 CODE_BLANK만 있다 (#416). {@code evidence}는 근거 인용이고 없으면
 * null (NU-3 AC2).
 */
public record WrongNoteRow(
        long questionId,
        long quizId,
        long analysisId,
        String analysisTitle,
        Long conceptId,
        String question,
        String[] choices,
        int answerIndex,
        String explanation,
        int selectedIndex,
        int wrongCount,
        LocalDateTime lastAnsweredAt,
        QuestionType type,
        String code,
        QuizEvidence evidence,
        Long flowUnitId,
        Integer stepOrder) {

    public WrongNoteRow(
            long questionId,
            long quizId,
            long analysisId,
            String analysisTitle,
            Long conceptId,
            String question,
            String[] choices,
            int answerIndex,
            String explanation,
            int selectedIndex,
            int wrongCount,
            LocalDateTime lastAnsweredAt,
            QuestionType type,
            String code,
            QuizEvidence evidence) {
        this(
                questionId,
                quizId,
                analysisId,
                analysisTitle,
                conceptId,
                question,
                choices,
                answerIndex,
                explanation,
                selectedIndex,
                wrongCount,
                lastAnsweredAt,
                type,
                code,
                evidence,
                null,
                null);
    }
}
