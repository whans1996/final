package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 내용 공개 변경 결과 (WP-10 AC18). */
@Schema(description = "팀 공유 분석 내용 공개 변경 결과")
public record TeamAnalysisContentResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "42")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "바뀐 내용 공개 여부",
                        example = "false")
                boolean openContent) {}
