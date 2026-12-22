package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 팀 프로젝트에서 쓸 내 GitHub 아이디 (FR-1h AC98). 빈 값·null이면 지운다. */
@Schema(description = "내 GitHub 아이디")
public record GithubLoginRequest(
        @Schema(
                        nullable = true,
                        description = "GitHub 아이디 (영문·숫자·하이픈 1~39자). 비우면 지운다",
                        example = "minjun-dev")
                String githubLogin) {}
