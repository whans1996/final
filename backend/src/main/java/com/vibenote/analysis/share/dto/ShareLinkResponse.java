package com.vibenote.analysis.share.dto;

import com.vibenote.analysis.share.ShareLinkStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 비밀 링크 목록의 한 줄 (WP-1 AC17). 토큰·해시는 없다. */
public record ShareLinkResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "링크 id", example = "12")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "만든 시각",
                        example = "2026-12-05T14:00:00+09:00")
                OffsetDateTime createdAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "만료 시각",
                        example = "2026-12-12T14:00:00+09:00")
                OffsetDateTime expiresAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "ACTIVE(열림)·EXPIRED(만료)·REVOKED(취소)",
                        example = "ACTIVE")
                ShareLinkStatus status) {}
