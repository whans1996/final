package com.vibenote.analysis.sample.dto;

import com.vibenote.analysis.sample.SampleSummary;
import com.vibenote.common.Level;
import io.swagger.v3.oas.annotations.media.Schema;

/** 비회원 샘플 체험 목록 한 항목 (WP-4 AC14). */
@Schema(description = "샘플 체험 분석")
public record SampleResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "분석 ID", example = "7")
                long analysisId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 제목",
                        example = "spring-boot-starter (MyBatis 샘플)")
                String title,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "프로젝트 이름",
                        example = "spring-boot-starter")
                String projectName,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "설명 수준",
                        example = "BEGINNER")
                Level level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "선별 파일 수",
                        example = "24")
                int fileCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "연결된 개념 카드 수",
                        example = "9")
                int conceptCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "퀴즈 문항 수 (퀴즈가 없으면 0)",
                        example = "5")
                int quizQuestionCount) {

    public static SampleResponse from(SampleSummary s) {
        return new SampleResponse(
                s.analysisId(),
                s.title(),
                s.projectName(),
                s.level(),
                s.fileCount(),
                s.conceptCount(),
                s.quizQuestionCount());
    }
}
