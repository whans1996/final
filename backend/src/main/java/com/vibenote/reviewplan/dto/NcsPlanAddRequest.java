package com.vibenote.reviewplan.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** 능력단위로 복습 담기 (K-2b AC5). 본문을 생략해도 된다. */
@Schema(description = "능력단위로 복습 담기")
public record NcsPlanAddRequest(
        @Schema(
                        nullable = true,
                        description = "복습할 날짜 (오늘 ~ 오늘+365일). 생략하면 내일",
                        example = "2026-12-05")
                LocalDate planDate) {}
