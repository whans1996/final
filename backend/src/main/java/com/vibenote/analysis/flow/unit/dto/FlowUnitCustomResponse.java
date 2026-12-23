package com.vibenote.analysis.flow.unit.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 선택 단원 만들기 접수 (FR-1d AC46). 상세 GET으로 status가 PENDING이 아닐 때까지 다시 부른다. */
@Schema(description = "선택 단원 만들기 접수")
public record FlowUnitCustomResponse(
        @Schema(
                        description =
                                "만들 단원 ID (흐름 단원 상세 GET /api/analyses/{id}/flow-units/{unitId})",
                        example = "57")
                long unitId,
        @Schema(
                        description = "생성 상태. 접수 직후는 PENDING",
                        allowableValues = {"PENDING", "DONE", "FAILED"},
                        example = "PENDING")
                String status) {}
