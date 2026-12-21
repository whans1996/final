package com.vibenote.analysis.flow.unit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 흐름 내 말로 설명 목록 (UX-8a 3.7절, 내 최근 5개). */
@Schema(description = "흐름 내 말로 설명 목록")
public record FlowSelfExplanationListResponse(
        @Schema(description = "최근 순") List<FlowSelfExplanationResponse> items) {}
