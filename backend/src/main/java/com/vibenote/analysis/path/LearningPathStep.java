package com.vibenote.analysis.path;

import com.vibenote.concept.dto.ConceptSummaryResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 학습 경로 한 단계 (UC-8 L2). */
public record LearningPathStep(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "경로 순서 (1부터)",
                        example = "2")
                int order,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "단계: 경로 안 선수 개념 단계의 최댓값 + 1 (선수 없으면 1)",
                        example = "2")
                int stage,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 코드에 쓰인 개념(CODE)인지, 그 선수 개념으로 더한 카드(PREREQ)인지",
                        allowableValues = {"CODE", "PREREQ"},
                        example = "CODE")
                String origin,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "공개 카드 요약")
                ConceptSummaryResponse concept,
        @Schema(
                        description = "내 코드 파일 ID (PREREQ이거나 파일이 없으면 null)",
                        example = "812",
                        nullable = true)
                Long fileId,
        @Schema(
                        description = "내 코드 파일 경로 (없으면 null)",
                        example = "src/main/java/io/spring/application/ArticleQueryService.java",
                        nullable = true)
                String filePath,
        @Schema(description = "줄 힌트 (없으면 null)", example = "L12-L30", nullable = true)
                String lineHint,
        @Schema(description = "줄 범위 첫 줄 (개념 탭과 같은 값)", example = "12", nullable = true)
                Integer startLine,
        @Schema(description = "줄 범위 끝 줄", example = "30", nullable = true) Integer endLine,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "이 경로 안에 있는 선수 카드 ID")
                List<Long> prerequisiteIds,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "보는 회원의 학습 상태 (LEARNED 학습함, READ 읽음, TODO 아직). 비회원은 모두 TODO",
                        allowableValues = {"LEARNED", "READ", "TODO"},
                        example = "TODO")
                String status) {

    public LearningPathStep {
        prerequisiteIds = List.copyOf(prerequisiteIds);
    }
}
