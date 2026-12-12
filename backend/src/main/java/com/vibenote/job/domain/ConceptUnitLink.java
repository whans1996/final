package com.vibenote.job.domain;

/** 카드 하나 × 연결 능력단위 하나 (WP-8 AC9·AC12·AC14). */
public record ConceptUnitLink(long conceptId, String code, String name, String subClass) {}
