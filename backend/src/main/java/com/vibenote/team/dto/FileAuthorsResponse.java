package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 핵심 파일 하나와 만든 사람들 (FR-1h AC92·AC93). */
@Schema(description = "핵심 파일의 만든 사람")
public record FileAuthorsResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        example = "backend/src/main/java/com/demo/auth/AuthController.java")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일이 든 모듈",
                        example = "backend/src/main/java/com/demo/auth")
                String module,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "팀이 확인·저장했는지 (false면 GitHub 초안이거나 아직 없음)",
                        example = "false")
                boolean confirmed,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "커밋 많은 순")
                List<FileAuthorResponse> authors) {}
