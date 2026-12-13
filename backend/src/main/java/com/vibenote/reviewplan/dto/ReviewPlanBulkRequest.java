package com.vibenote.reviewplan.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 복습 여러 장 담기 (WP-7 AC29). */
@Schema(description = "복습 여러 장 담기")
public record ReviewPlanBulkRequest(
        @ArraySchema(
                        schema = @Schema(description = "카드 ID", example = "31"),
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "담을 카드 ID (1~50개, 중복은 한 번만)"))
                @NotEmpty(message = "담을 카드를 골라 주세요.")
                @Size(min = 1, max = 50, message = "한 번에 1~50개를 담을 수 있습니다.")
                List<@NotNull(message = "카드 ID를 보내 주세요.") Long> conceptIds) {}
