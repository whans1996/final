package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 초대 코드 재발급 응답 (F-20a AC7). 이전 코드는 바로 무효다. */
@Schema(description = "초대 코드 재발급 응답")
public record InviteCodeResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "새 초대 코드 8자",
                        example = "P4ZR8NWE")
                String inviteCode,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "새 코드 만료 시각 (다시 만든 뒤 7일, WP-3)",
                        example = "2026-12-14T10:00:00+09:00")
                OffsetDateTime inviteCodeExpiresAt) {}
