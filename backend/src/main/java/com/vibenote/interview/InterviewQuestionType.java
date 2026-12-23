package com.vibenote.interview;

import java.util.Locale;

/**
 * 면접 질문 유형 (AU-1 AC42, spec 2.6절): 설계 이유·문제 해결·기초 개념·개선. 옛 질문(유형 없음)은 범주로 매핑한다 —
 * STRUCTURE·TECH_CHOICE → 설계 이유, FLOW·NOT_MINE → 기초 개념, LIMITATION → 개선.
 */
public enum InterviewQuestionType {
    DESIGN,
    TROUBLESHOOT,
    FUNDAMENTAL,
    IMPROVEMENT;

    /** 범주의 기본 유형. */
    public static InterviewQuestionType of(InterviewCategory category) {
        if (category == null) {
            return FUNDAMENTAL;
        }
        return switch (category) {
            case STRUCTURE, TECH_CHOICE -> DESIGN;
            case FLOW, NOT_MINE -> FUNDAMENTAL;
            case LIMITATION -> IMPROVEMENT;
        };
    }

    /** 문자열 유형. 없거나 모르는 값이면 null. */
    static InterviewQuestionType parse(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
