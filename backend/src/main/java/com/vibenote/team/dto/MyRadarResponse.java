package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 나 vs 내 역할 요구선 레이더 (FR-1h AC90). 본인만 본다. */
@Schema(description = "개인 레이더 (본인만)")
public record MyRadarResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "요구선을 정한 목표 직무 BACKEND · FRONTEND · FULLSTACK · DATA · UNDECIDED",
                        example = "BACKEND")
                String jobRole,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "목표 직무 이름",
                        example = "백엔드")
                String jobRoleLabel,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 기준 분석이 이 팀 프로젝트에 연결되어 있는지",
                        example = "true")
                boolean participating,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "영역 순서대로 축 5개")
                List<RadarAxisResponse> axes) {}
