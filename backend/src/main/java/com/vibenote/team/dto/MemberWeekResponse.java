package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** 멤버 상세 서랍의 한 주 (WP-10 AC27). KST 월요일~일요일. */
@Schema(description = "주별 퀴즈 정답")
public record MemberWeekResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "주 시작(월요일)",
                        example = "2026-11-16")
                LocalDate from,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "주 끝(일요일)",
                        example = "2026-11-22")
                LocalDate to,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "맞힌 문항 수", example = "3")
                int correct,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "푼 문항 수", example = "5")
                int total) {}
