package com.vibenote.job.domain;

/**
 * 직무 지도의 능력단위 하나와 내 학습 집계 (WP-8 AC5). 공개 카드만 센다 (K-2b 2절).
 *
 * @param metCount 내가 만난(학습함·읽음·퀴즈 필요인) 연결 공개 카드 수
 */
public record StationRow(
        String code,
        String name,
        int level,
        String subClass,
        long conceptCount,
        long metCount,
        long learnedCount,
        long readCount,
        long wrongNoteCount) {}
