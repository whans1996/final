package com.vibenote.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 가입 화면 설정 (WP-3 AC5). */
@Schema(description = "가입 화면 설정")
public record SignupOptionsResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "가입에 초대 코드가 필요한지",
                        example = "true")
                boolean inviteRequired,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "지금 고지 버전. 가입 요청의 termsVersion으로 그대로 보낸다",
                        example = "2026-12-07")
                String termsVersion) {}
