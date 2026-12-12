package com.vibenote.job.domain;

/** 내가 만난 공개 카드 하나 × 연결 능력단위 하나 (WP-8 AC12). */
public record LearnedLink(
        long conceptId, boolean learned, boolean readOnly, String code, String subClass) {}
