package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 파일 하나의 만든 사람 확정 (FR-1h AC93). */
@Schema(description = "파일 하나의 만든 사람")
public record SaveFileAuthorsRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        example = "backend/src/main/java/com/demo/auth/AuthController.java")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "만든 팀원 ID (0~10명). 비우면 이 파일의 지정을 지운다")
                List<Long> userIds) {}
