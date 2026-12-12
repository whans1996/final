package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 직무 강조에서 능력단위 하나 (WP-8 AC9). */
@Schema(description = "내 직무와 이어지는 능력단위")
public record JobFocusUnitResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NCS 능력단위 코드",
                        example = "2001020413_19v4")
                String code,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "능력단위 이름",
                        example = "SQL활용")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 능력단위에 걸린 이 분석의 개념 수",
                        example = "1")
                int conceptCount) {}
