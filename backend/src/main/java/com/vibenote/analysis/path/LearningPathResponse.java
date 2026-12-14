package com.vibenote.analysis.path;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 분석별 학습 경로 (UC-8 L2). */
public record LearningPathResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "경로 순서대로의 단계. 개념이 없으면 빈 배열")
                List<LearningPathStep> steps,
        @Schema(
                        description = "다음에 배울 카드 ID: 첫 LEARNED 아닌 단계 (모두 학습함이거나 비었으면 null)",
                        example = "35",
                        nullable = true)
                Long nextConceptId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "단계 수", example = "8")
                int total,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "학습함 단계 수",
                        example = "3")
                int learned) {

    public LearningPathResponse {
        steps = List.copyOf(steps);
    }
}
