package com.vibenote.analysis.full;

import java.time.LocalDateTime;

/** analysis_full_runs 행. phases는 JSON 문자열 그대로 읽어 {@link FullRunJson}이 바꾼다. */
public record FullRunRow(
        long analysisId,
        String status,
        String phase,
        String phases,
        long tokensUsed,
        String errorCode,
        int attempts,
        LocalDateTime startedAt,
        LocalDateTime updatedAt) {}
