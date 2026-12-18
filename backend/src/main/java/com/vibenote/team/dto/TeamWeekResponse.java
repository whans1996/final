package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** 팀 현황 주간 추이 한 주 (AU-1 AC50). 숨김 멤버는 세지 않는다 (요약과 같은 규칙). */
@Schema(description = "팀 주간 추이 한 주 (KST 월요일 시작)")
public record TeamWeekResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "2026-11-30")
                LocalDate weekStart,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "퀴즈 답 수", example = "12")
                int quiz,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "복습 평가 수", example = "8")
                int review) {}
