package com.vibenote.coverletter;

/** 자소서 검증이 접수됨. 요청 트랜잭션이 커밋된 뒤 처리를 시작하는 데 쓴다. */
public record CoverLetterRequestedEvent(long checkId) {}
