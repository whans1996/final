package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 팀 프로젝트를 등록한 회원 (T-1a AC3). */
@Schema(description = "팀 프로젝트를 등록한 회원")
public record TeamProjectCreatorResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "회원 ID", example = "3")
                long userId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "닉네임", example = "백엔드담당")
                String nickname) {}
