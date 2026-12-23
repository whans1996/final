package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 저장한 내 GitHub 아이디 (FR-1h AC98). */
@Schema(description = "저장한 내 GitHub 아이디")
public record GithubLoginResponse(
        @Schema(nullable = true, example = "minjun-dev") String githubLogin) {}
