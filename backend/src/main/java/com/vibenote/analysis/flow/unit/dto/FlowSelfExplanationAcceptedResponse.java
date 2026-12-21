package com.vibenote.analysis.flow.unit.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 흐름 내 말로 설명 접수 (UX-8a 3.6절). */
@Schema(description = "흐름 내 말로 설명 접수")
public record FlowSelfExplanationAcceptedResponse(
        @Schema(description = "설명 ID", example = "931") long id,
        @Schema(description = "처리 상태", example = "PENDING") String status) {}
