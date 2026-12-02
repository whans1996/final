package com.vibenote.reviewplan.domain;

/**
 * 능력단위에 연결된 공개 카드 하나와 내 계획 상태 (K-2b AC5). {@code planned}는 그 카드의 TODO가 날짜와 상관없이 있거나 그 날짜에 계획(DONE
 * 포함)이 있음이다.
 */
public record NcsCandidate(long conceptId, boolean planned) {}
