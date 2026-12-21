package com.vibenote.analysis.flow.unit.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 흐름 단원 만들기 접수 (UX-8a 3.2절). */
@Schema(description = "흐름 단원 만들기 접수")
public record FlowUnitStartResponse(
        @Schema(description = "접수 상태", example = "PENDING") String status) {}
