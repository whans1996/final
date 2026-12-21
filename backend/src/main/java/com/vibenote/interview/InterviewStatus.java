package com.vibenote.interview;

/** 면접 질문 생성 상태 (I-1a 3절). {@code NONE}은 질문을 아직 만들지 않음: 행이 없거나 흐름 질문만 붙은 행 (UX-8a AC17·AC18). */
public enum InterviewStatus {
    NONE,
    PENDING,
    DONE,
    FAILED
}
