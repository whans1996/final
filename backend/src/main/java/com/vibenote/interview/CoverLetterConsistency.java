package com.vibenote.interview;

/** 자소서 문장과 면접 답이 같은 이야기인지 (FR-1f AC68). 자소서 질문의 답에만 있다. */
public enum CoverLetterConsistency {
    /** 같은 이야기 */
    SAME,
    /** 일부만 같음 */
    PARTIAL,
    /** 다른 이야기 */
    DIFFERENT
}
