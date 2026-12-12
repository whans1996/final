package com.vibenote.showcase.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 공개 분석 주인 (WP-13a AC16). */
@Schema(description = "공개 분석 주인")
public record PublicAnalysisOwnerResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "회원 ID", example = "7")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "닉네임",
                        example = "vibecoder")
                String nickname) {}
