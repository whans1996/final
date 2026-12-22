package com.vibenote.team.dto;

import com.vibenote.team.TeamArea;
import io.swagger.v3.oas.annotations.media.Schema;

/** 개인 레이더 축 하나 (FR-1h AC90). */
@Schema(description = "레이더 축 (영역)")
public record RadarAxisResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "영역", example = "BE")
                TeamArea area,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "영역 이름", example = "백엔드")
                String label,
        @Schema(
                        nullable = true,
                        description = "내 이해 비율 0~100. 이 영역에 푼 문항·설명이 없으면 null",
                        example = "60")
                Integer mine,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 목표 직무의 요구선 0~100",
                        example = "80")
                int required,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "내 이해한 수", example = "3")
                int understood,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "내 전체 수", example = "5")
                int total) {}
