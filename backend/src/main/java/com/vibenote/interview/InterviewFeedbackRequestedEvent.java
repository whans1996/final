package com.vibenote.interview;

/** 답 접수·다시 시도 트랜잭션이 커밋된 뒤 피드백 생성을 시작하라는 신호 (I-1b AC1·AC10). */
public record InterviewFeedbackRequestedEvent(long answerId) {}
