package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 파일 하나의 만든 사람 한 명 (FR-1h AC92·AC93). 팀원과 짝지었으면 userId·nickname이 있다. */
@Schema(description = "만든 사람")
public record FileAuthorResponse(
        @Schema(nullable = true, description = "짝지은 팀원 (짝이 없으면 null)", example = "12") Long userId,
        @Schema(nullable = true, description = "팀원 닉네임", example = "민준") String nickname,
        @Schema(nullable = true, description = "GitHub 아이디", example = "minjun-dev")
                String githubLogin,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 파일의 커밋 수 (직접 지정이면 GitHub에서 가져온 값이 없을 때 0)",
                        example = "7")
                int commits) {}
