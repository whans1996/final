package com.vibenote.quiz.report;

/** 퀴즈 문항 신고 상태 (UC-2 R1). */
public enum QuizReportStatus {
    /** 관리자 처리 전. 신고한 사람이 사유·설명을 바꿀 수 있다. */
    OPEN,
    /** 관리자가 인정해 문항이 무효가 되었다. */
    ACCEPTED,
    /** 관리자가 기각했다. */
    REJECTED
}
