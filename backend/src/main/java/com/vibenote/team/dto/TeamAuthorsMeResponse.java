package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 작성 지도에서 본 나 (FR-1h AC98). */
@Schema(description = "나의 참여·GitHub 아이디")
public record TeamAuthorsMeResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
                boolean participating,
        @Schema(nullable = true, example = "minjun-dev") String githubLogin) {}
