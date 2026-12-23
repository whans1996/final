package com.vibenote.reviewplan.dto;

import com.vibenote.reviewplan.ReviewPlanBulkAction;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** 복습 여러 장 담기 결과 (WP-7 AC29). 요청 순서(중복 뺌)대로. */
@Schema(description = "복습 여러 장 담기 결과")
public record ReviewPlanBulkResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드별 결과 (요청 순서)")
                List<Result> results) {

    @Schema(description = "카드 하나의 담기 결과")
    public record Result(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "카드 ID",
                            example = "31")
                    long conceptId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description =
                                    "ADDED 새로 담음, ALREADY_PLANNED 이미 복습에 있음, NOT_PUBLISHED 공개 카드가"
                                            + " 아님",
                            example = "ADDED")
                    ReviewPlanBulkAction action,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            nullable = true,
                            description = "담은 날짜 또는 이미 있던 TODO 날짜. NOT_PUBLISHED면 null",
                            example = "2026-12-08")
                    LocalDate planDate) {}
}
