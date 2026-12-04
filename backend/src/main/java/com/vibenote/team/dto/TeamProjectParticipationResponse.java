package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 팀 프로젝트에 내 분석 연결을 켠 결과 (WP-1 V1 AC10). */
@Schema(description = "팀 프로젝트 참여 상태")
public record TeamProjectParticipationResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 분석을 이 팀 프로젝트에 연결했는지",
                        example = "true")
                boolean participating) {}
