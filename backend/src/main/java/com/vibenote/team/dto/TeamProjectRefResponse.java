package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 팀 현황에서 고를 수 있는 팀 프로젝트 (WP-10 AC5). */
@Schema(description = "팀 프로젝트 (ID·이름)")
public record TeamProjectRefResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "팀 프로젝트 ID",
                        example = "12")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "저장소 이름",
                        example = "vibenote")
                String name) {}
