package com.vibenote.learning.domain;

/** 공개 카드 중 학습함·읽음 수 (L-1c AC2·AC11). */
public record LearningCounts(long learned, long read) {}
