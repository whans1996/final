package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 능력단위 코드·이름 (WP-8 AC9 개념의 units). */
@Schema(description = "능력단위")
public record JobUnitRefResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NCS 능력단위 코드",
                        example = "2001020413_19v4")
                String code,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "능력단위 이름",
                        example = "SQL활용")
                String name) {}
