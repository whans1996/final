package com.vibenote.analysis.flow.unit.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 따라 읽음 표시 결과 (UX-8a 3.4절). */
@Schema(description = "따라 읽음 표시 결과")
public record FlowUnitReadResponse(
        @Schema(description = "지금 읽음 상태", example = "true") boolean read) {}
