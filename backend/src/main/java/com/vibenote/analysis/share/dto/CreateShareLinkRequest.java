package com.vibenote.analysis.share.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 비밀 링크 만들기 (WP-1 AC16). 기간은 1·7·30일만 받고 그 밖(없음 포함)은 서비스가 COMMON_400으로 거절한다. */
public record CreateShareLinkRequest(
        @Schema(
                        description = "링크가 열려 있는 기간(일). 1·7·30 중 하나",
                        example = "7",
                        allowableValues = {"1", "7", "30"},
                        requiredMode = Schema.RequiredMode.REQUIRED)
                Integer expiresInDays) {}
