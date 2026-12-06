package com.vibenote.reviewplan.dto;

import com.vibenote.common.Level;
import com.vibenote.concept.domain.Concept;
import io.swagger.v3.oas.annotations.media.Schema;

/** 오늘 복습 카드: 보는 사람 수준의 요약·본문(없으면 공통), 예제 (WP-7 AC9). */
@Schema(description = "오늘 복습 카드")
public record ReviewCardResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 ID", example = "57")
                long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "이름", example = "JWT")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "카테고리",
                        example = "security")
                String category,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "난이도",
                        example = "JUNIOR")
                String difficulty,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "요약 (내 수준, 없으면 공통)")
                String summary,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "본문 Markdown (내 수준, 없으면 공통)")
                String body,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true, description = "예제 코드")
                String exampleCode) {

    public static ReviewCardResponse of(Concept c, Level level) {
        String summary = level == null ? null : c.summaryFor(level);
        String body = level == null ? null : c.bodyFor(level);
        return new ReviewCardResponse(
                c.getId(),
                c.getName(),
                c.getCategory(),
                c.getDifficulty() == null ? null : c.getDifficulty().name(),
                summary == null || summary.isBlank() ? c.getSummary() : summary,
                body == null || body.isBlank() ? c.getBody() : body,
                c.getExampleCode());
    }
}
