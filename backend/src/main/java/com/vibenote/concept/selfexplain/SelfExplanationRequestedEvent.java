package com.vibenote.concept.selfexplain;

/** 설명 피드백이 접수됨. 요청 트랜잭션이 커밋된 뒤 처리를 시작하는 데 쓴다. */
public record SelfExplanationRequestedEvent(long explanationId) {}
