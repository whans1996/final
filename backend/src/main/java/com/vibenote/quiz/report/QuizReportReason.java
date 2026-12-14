package com.vibenote.quiz.report;

/** 퀴즈 문항 신고 사유 (UC-2 R1). */
public enum QuizReportReason {
    /** 표시된 정답이 틀렸다. */
    WRONG_ANSWER,
    /** 정답이 둘 이상이다. */
    AMBIGUOUS,
    /** 코드에 없는 내용을 묻거나 해설이 지어냈다. */
    NOT_IN_CODE,
    /** 그 밖의 문제. */
    OTHER
}
