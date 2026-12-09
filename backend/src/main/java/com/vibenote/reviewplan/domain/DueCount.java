package com.vibenote.reviewplan.domain;

/** 활성 회원 한 명의 오늘 복습할 공개 카드 수 (밀린 것 포함, NT-2 AC5). */
public record DueCount(long userId, int count) {}
