package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 멤버 상세 서랍 (WP-10 AC27). */
@Schema(description = "팀원 상세 현황")
public record MemberStatusResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "최근 4주 (오래된 순, 이번 주 포함)")
                List<MemberWeekResponse> weeks,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "오답 많은 개념 최대 3개 (같으면 conceptId 순)")
                List<WeakConceptResponse> weakConcepts) {}
