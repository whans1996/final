package com.vibenote.analysis.share.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 만든 비밀 링크 (WP-1 AC16). 토큰 원문은 이 응답에서만 준다. */
public record ShareLinkCreatedResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "링크 id", example = "12")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "토큰 원문 (43자 base64url). 이 응답에서만 주고 서버는 해시만 저장한다. 링크는"
                                        + " {origin}/shared#{token}",
                        example = "q3Zx0hW9mY4c1tP8aLk2sV7nB5dR6fJ0uE3iO9wQxYz")
                String token,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "만료 시각",
                        example = "2026-12-12T14:00:00+09:00")
                OffsetDateTime expiresAt) {}
