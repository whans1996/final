package com.vibenote.news.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "뉴스에 연결된 개념 카드")
public record NewsConceptResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 ID", example = "12")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "개념 이름",
                        example = "JWT 인증")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 분석에 나온 개념인지",
                        example = "true")
                boolean mine,
        @Schema(
                        nullable = true,
                        description = "이 개념이 나온 내 최근 완료 분석 ID (그 분석 방에서 서랍 카드로 연다). 내 분석에 없으면 null",
                        example = "12")
                Long analysisId) {}
