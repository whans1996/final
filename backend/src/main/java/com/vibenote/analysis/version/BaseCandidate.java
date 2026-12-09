package com.vibenote.analysis.version;

import com.vibenote.common.Level;
import java.time.LocalDateTime;

/** 비교 기준으로 고를 수 있는 이전 분석 (WP-11 AC16). */
public record BaseCandidate(
        long analysisId, Integer versionNumber, Level level, LocalDateTime createdAt) {}
