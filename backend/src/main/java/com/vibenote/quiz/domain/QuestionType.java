package com.vibenote.quiz.domain;

/** 퀴즈 문항 유형 (WP-7 AC18, G11). 옛 문항·type 없는 응답은 MCQ. */
public enum QuestionType {
    /** 4지선다. */
    MCQ,
    /** 맞다/아니다 2지. 선지를 섞지 않는다. */
    OX,
    /** 코드 조각의 빈칸 {@code ____} 하나에 들어갈 것을 4지에서 고른다. */
    CODE_BLANK,
    /** 흐름 단원 예측 문항 (UX-8a AC7): 코드 조각 다음에 실행되는 곳({@code 파일 이름 · 메서드})을 4지에서 고른다. */
    PREDICT_NEXT
}
