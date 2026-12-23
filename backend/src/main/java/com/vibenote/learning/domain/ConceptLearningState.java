package com.vibenote.learning.domain;

/**
 * 한 회원의 개념 하나에 대한 학습 상태 (L-1c 2절 정의).
 *
 * @param quizRequired 지금 열 수 있는 퀴즈에 그 개념 문항이 있다
 * @param learned 학습함
 * @param read 읽음 (퀴즈 필요인데 복습 체크만 함)
 */
public record ConceptLearningState(
        long conceptId, boolean quizRequired, boolean learned, boolean read) {}
