package com.vibenote.learning.domain;

import java.time.LocalDateTime;

/** 아직 풀지 않은 내 퀴즈 하나 (L-1c AC11). {@code analysisTitle}은 분석 제목 → 프로젝트 이름이고 둘 다 비면 null이다. */
public record UnsolvedQuizRow(
        long analysisId,
        String analysisTitle,
        long quizId,
        int questionCount,
        LocalDateTime analysisCreatedAt) {}
