package com.vibenote.analysis.concept;

import com.vibenote.analysis.EvidenceGrade;
import com.vibenote.concept.dto.ConceptSummaryResponse;
import io.swagger.v3.oas.annotations.media.Schema;

/** 분석에 연결된 공개 카드 하나와 코드에서 쓰인 위치 (F-08 AC7). */
@Schema(description = "분석 코드에 쓰인 개념 카드와 위치")
public record AnalysisConceptItem(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 요약")
                ConceptSummaryResponse concept,
        @Schema(description = "개념이 쓰인 분석 파일 ID (없으면 null)", example = "102", nullable = true)
                Long fileId,
        @Schema(
                        description = "그 파일 경로 (없으면 null)",
                        example = "src/main/java/com/example/todo/TodoService.java",
                        nullable = true)
                String filePath,
        @Schema(description = "줄 위치 L12 또는 L12-L30 (없으면 null)", example = "L8-L15", nullable = true)
                String lineHint,
        @Schema(
                        description = "이 코드에서 개념이 쓰인 방식 (없으면 null)",
                        example = "생성자로 TodoMapper를 받아 필드에 저장합니다.",
                        nullable = true)
                String contextNote,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "연결 출처 (AI 분석이 찾음, MANUAL 주인이 직접 연결, WP-7 AC28)",
                        allowableValues = {"AI", "MANUAL"},
                        example = "AI")
                String source,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "lineHint 첫 줄 (WP-5 AC3). 줄 범위가 그 파일 안일 때만, 아니면 null",
                        example = "8",
                        nullable = true)
                Integer startLine,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "lineHint 끝 줄. startLine이 null이면 null",
                        example = "15",
                        nullable = true)
                Integer endLine,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "위치 근거 등급 (WP-5 AC3). 줄 범위가 파일 안이면 CODE, 그 밖은 AI",
                        example = "CODE")
                EvidenceGrade grade) {}
