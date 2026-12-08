package com.vibenote.analysis.concept;

import io.swagger.v3.oas.annotations.media.Schema;

/** 개념 다시 뽑기 접수 결과 (WP-5 AC35). */
@Schema(description = "개념 다시 뽑기 접수 결과")
public record ConceptRerunResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "개념 추출 상태 (접수 직후 RUNNING)",
                        example = "RUNNING")
                ConceptStatus conceptStatus,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "남은 다시 뽑기 횟수",
                        example = "1")
                int conceptRerunsLeft) {}
