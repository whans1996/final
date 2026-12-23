package com.vibenote.analysis.concept;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 분석에 카드 직접 연결 (WP-7 AC28). */
@Schema(description = "분석에 카드 직접 연결")
public record ConceptLinkCreateRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "공개 카드 ID",
                        example = "31")
                @NotNull(message = "conceptId를 보내 주세요.")
                Long conceptId,
        @Schema(nullable = true, description = "그 개념이 쓰인 이 분석의 파일 ID (없으면 null)", example = "7")
                Long fileId) {}
