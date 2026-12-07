package com.vibenote.reviewplan.dto;

import com.vibenote.reviewplan.ReviewPlanStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** 복습 계획 완료·되돌림 (F-15 AC6) 또는 날짜 바꾸기 (WP-7 AC7). 둘 중 하나만 보낸다. */
@Schema(description = "복습 계획 상태 변경 또는 날짜 바꾸기 (status·planDate 중 하나만)")
public record ReviewPlanStatusRequest(
        @Schema(
                        nullable = true,
                        description = "바꿀 상태 (TODO 되돌림, DONE 완료). planDate와 함께 보내지 않는다",
                        example = "DONE")
                ReviewPlanStatus status,
        @Schema(
                        nullable = true,
                        description = "TODO 계획의 새 날짜 (오늘 ~ 오늘+365일, WP-7 AC7). status와 함께 보내지 않는다",
                        example = "2026-12-10")
                LocalDate planDate) {}
