package com.vibenote.job.career;

/** 목표 공고에서 찾은 키워드 하나와 맞춘 공개 카드 (FR-1f AC70 job-focus가 읽음 상태 계산 없이 쓴다). */
public record PostingKeyword(String keyword, long conceptId, String name) {}
