package com.vibenote.learning.domain;

/** 능력단위 하나의 내 학습 집계 (K-2b AC1). 공개 카드만 센다. */
public record NcsProgressRow(
        String code,
        String name,
        int level,
        String subClass,
        long conceptCount,
        long learnedCount,
        long readCount,
        long wrongNoteCount) {}
