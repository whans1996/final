package com.vibenote.analysis.share.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 비밀 링크 토큰이 가리키는 분석 (WP-1 AC18·AC19). FE가 /shared에서 분석 화면으로 옮길 때 쓴다. */
public record ShareLinkCurrentResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 id", example = "42")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "링크 만료 시각",
                        example = "2026-12-12T14:00:00+09:00")
                OffsetDateTime expiresAt) {}
