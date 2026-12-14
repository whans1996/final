package com.vibenote.quiz;

import com.vibenote.quiz.domain.QuestionType;
import java.util.List;

/**
 * 검증·셔플을 마친 문항 하나 (F-14 AC3). 저장 순서가 곧 문항 번호다.
 *
 * @param conceptId 이번 개념 목록에 있는 카드 id. 없으면 null
 * @param choices MCQ·CODE_BLANK는 4개(섞은 뒤의 순서), OX는 ["맞다","아니다"]
 * @param answerIndex 섞은 뒤의 정답 위치 (0~3, OX는 0·1)
 * @param type 문항 유형 (WP-7 AC18)
 * @param code CODE_BLANK의 코드 조각 (빈칸 {@code ____} 1개). 그 밖에는 null
 * @param evidence 원문에서 확인한 근거 인용 (UC-2 Q9). 근거 검사 없이 만든 문항(테스트)은 null
 */
public record GeneratedQuestion(
        Long conceptId,
        String question,
        List<String> choices,
        int answerIndex,
        String explanation,
        QuestionType type,
        String code,
        QuizEvidence evidence) {

    /** 근거 없는 문항 (UC-2 전 형식). */
    public GeneratedQuestion(
            Long conceptId,
            String question,
            List<String> choices,
            int answerIndex,
            String explanation,
            QuestionType type,
            String code) {
        this(conceptId, question, choices, answerIndex, explanation, type, code, null);
    }

    /** 4지선다 (WP-7 AC18 전 형식). */
    public GeneratedQuestion(
            Long conceptId,
            String question,
            List<String> choices,
            int answerIndex,
            String explanation) {
        this(conceptId, question, choices, answerIndex, explanation, QuestionType.MCQ, null);
    }
}
