package com.vibenote.team.dto;

import com.vibenote.team.ShareLevel;
import io.swagger.v3.oas.annotations.media.Schema;

/** 바뀐 내 팀 공개 수준 (WP-1 T1 AC12). */
@Schema(description = "내 팀 공개 수준")
public record ShareLevelResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "DETAIL · SUMMARY · HIDDEN",
                        example = "SUMMARY")
                ShareLevel shareLevel) {}
