package com.vibenote.analysis.path;

import com.vibenote.concept.dto.ConceptSummaryResponse;
import io.swagger.v3.oas.annotations.media.Schema;

/** 대시보드 "다음에 배울 개념" (UC-8 L3): 최근 완료 분석 중 학습 경로에 다음 개념이 있는 첫 분석의 그 단계. */
public record NextConceptResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "42")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 제목 (없으면 프로젝트 이름)",
                        example = "realworld")
                String analysisTitle,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "학습 경로의 단계",
                        example = "2")
                int stage,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "공개 카드 요약")
                ConceptSummaryResponse concept,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 코드 개념(CODE)인지 선수 개념(PREREQ)인지",
                        allowableValues = {"CODE", "PREREQ"},
                        example = "CODE")
                String origin,
        @Schema(
                        description = "내 코드 파일 경로 (없으면 null)",
                        example = "src/main/java/a/ArticleService.java",
                        nullable = true)
                String filePath,
        @Schema(description = "줄 힌트 (없으면 null)", example = "L12-L30", nullable = true)
                String lineHint) {}
