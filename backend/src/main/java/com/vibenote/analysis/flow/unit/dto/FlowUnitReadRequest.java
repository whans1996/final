package com.vibenote.analysis.flow.unit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 따라 읽음 표시 (UX-8a 3.4절). */
@Schema(description = "따라 읽음 표시 요청")
public record FlowUnitReadRequest(
        @Schema(
                        description = "true 읽음, false 지움",
                        example = "true",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                @NotNull
                Boolean read) {}
