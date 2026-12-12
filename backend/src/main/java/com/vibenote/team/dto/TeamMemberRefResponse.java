package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 팀원 한 명을 가리키는 최소 정보 (WP-10 담당 지도·피어 질문). */
@Schema(description = "팀원 (회원 ID·닉네임)")
public record TeamMemberRefResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "회원 ID", example = "3")
                long userId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "닉네임", example = "동환")
                String nickname) {}
