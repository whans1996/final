package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 질문 보내기 결과 (WP-10 AC21). */
@Schema(description = "피어 질문 보내기 결과")
public record PeerQuestionCreatedResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "질문 ID", example = "31")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "보낸 시각",
                        example = "2026-12-08T10:00:00+09:00")
                OffsetDateTime createdAt) {}
