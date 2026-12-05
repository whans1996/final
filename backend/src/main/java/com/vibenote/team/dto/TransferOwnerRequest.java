package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 팀장 넘기기 (WP-3 AC12). */
@Schema(description = "팀장 넘기기 요청")
public record TransferOwnerRequest(
        @Schema(description = "새 팀장이 될 팀원의 회원 ID", example = "7") @NotNull(message = "새 팀장을 고르세요.")
                Long userId) {}
