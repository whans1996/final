package com.vibenote.concept.selfexplain;

import io.swagger.v3.oas.annotations.media.Schema;

/** 설명 피드백 접수 (202). */
@Schema(description = "설명 피드백 접수")
public record SelfExplanationAcceptedResponse(
        @Schema(description = "설명 ID", example = "9") long id,
        @Schema(description = "처리 상태 (접수 직후 PENDING)", example = "PENDING")
                SelfExplanationStatus status) {}
