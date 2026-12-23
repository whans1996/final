package com.vibenote.quiz.domain;

import com.vibenote.quiz.QuizEvidence;

/**
 * quiz_questions 행 (V1). 문항 번호는 같은 퀴즈 안에서 id 오름차순 순서다.
 *
 * @param conceptId 문항이 다루는 카드. 없거나 카드가 지워졌으면 null
 * @param choices 선택지 (JSON 문자열 배열). MCQ·CODE_BLANK 4개, OX 2개 (WP-7 AC18)
 * @param answerIndex 정답 위치 (0부터)
 * @param origin PIPELINE(분석 퀴즈) 또는 EXPANDED(전체 파일 보강 문항, AX-1 AC29)
 * @param evidence 근거 인용 (UC-2 Q9). 없으면 null
 * @param flowUnitId 흐름 확인 문항이면 그 흐름 (UX-8a AC6, origin=FLOW). 없으면 null
 * @param stepOrder 틀리면 돌아갈 흐름 단계 (UX-8a AC6). 없으면 null
 */
public record QuizQuestion(
        long id,
        long quizId,
        Long conceptId,
        String question,
        String[] choices,
        int answerIndex,
        String explanation,
        QuestionType type,
        String code,
        String origin,
        QuizEvidence evidence,
        Long flowUnitId,
        Integer stepOrder) {

    public QuizQuestion(
            long id,
            long quizId,
            Long conceptId,
            String question,
            String[] choices,
            int answerIndex,
            String explanation,
            QuestionType type,
            String code,
            String origin,
            QuizEvidence evidence) {
        this(
                id,
                quizId,
                conceptId,
                question,
                choices,
                answerIndex,
                explanation,
                type,
                code,
                origin,
                evidence,
                null,
                null);
    }

    public QuizQuestion(
            long id,
            long quizId,
            Long conceptId,
            String question,
            String[] choices,
            int answerIndex,
            String explanation,
            QuestionType type,
            String code) {
        this(
                id,
                quizId,
                conceptId,
                question,
                choices,
                answerIndex,
                explanation,
                type,
                code,
                "PIPELINE",
                null);
    }

    public QuizQuestion(
            long id,
            long quizId,
            Long conceptId,
            String question,
            String[] choices,
            int answerIndex,
            String explanation) {
        this(
                id,
                quizId,
                conceptId,
                question,
                choices,
                answerIndex,
                explanation,
                QuestionType.MCQ,
                null);
    }
}
