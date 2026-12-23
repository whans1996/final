package com.vibenote.analysis.dto;

import com.vibenote.analysis.domain.AnalysisFile;
import io.swagger.v3.oas.annotations.media.Schema;

/** 분석 파일 목록 항목 (F-06 AC10). 코드 내용은 단건 조회에서만 준다. */
@Schema(description = "분석 파일 목록 항목")
public record AnalysisFileSummaryResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 ID", example = "101")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "프로젝트 루트 기준 경로",
                        example = "src/main/java/com/example/todo/TodoController.java")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "레이어",
                        example = "controller",
                        allowableValues = {
                            "controller",
                            "service",
                            "mapper",
                            "vue",
                            "js",
                            "config",
                            "domain",
                            "other",
                            "test",
                            "migration",
                            "deploy",
                            "doc"
                        })
                String layer,
        @Schema(
                        description = "한 줄 역할. 설명을 만들지 못했으면 null",
                        example = "할 일 목록·등록·완료 API를 제공하는 컨트롤러",
                        nullable = true)
                String role,
        @Schema(
                        description = "파일 설명. 설명을 만들지 못했으면 null",
                        example = "@RestController가 붙어 있어 메서드의 반환값이 JSON으로 응답됩니다.",
                        nullable = true)
                String summary,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 때 설명 대상으로 선별됨 (F-26a). false면 인덱스에만 있는 파일 (F-28b)",
                        example = "true")
                boolean selected,
        @Schema(
                        description = "요청 시 설명 상태 (F-28b). 요청한 적 없거나 분석 파이프라인이 만든 설명이면 null",
                        nullable = true,
                        allowableValues = {"PENDING", "DONE", "FAILED"})
                String explainStatus,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "AI가 앞부분만 읽고 설명했는지 (WP-4 C3). 선별 파일의 원문이 파일당 프롬프트 상한(6,000자)보다 길면"
                                        + " true. 선별 밖 파일은 항상 false",
                        example = "false")
                boolean truncated,
        @Schema(
                        description = "AI가 읽은 앞부분 글자 수 (WP-4 C3). truncated가 아니면 null",
                        example = "6000",
                        nullable = true)
                Integer aiReadChars) {

    /**
     * @param maxFileChars 파일당 프롬프트 상한 ({@code explain.max-file-chars}, WP-4 AC18)
     */
    public static AnalysisFileSummaryResponse from(AnalysisFile f, int maxFileChars) {
        boolean truncated = isTruncated(f, maxFileChars);
        return new AnalysisFileSummaryResponse(
                f.getId(),
                f.getPath(),
                f.getLayer(),
                f.getRole(),
                f.getSummary(),
                f.isSelected(),
                f.getExplainStatus(),
                truncated,
                truncated ? maxFileChars : null);
    }

    /** 선별 파일이고 원문이 상한보다 길면 AI가 앞부분만 읽었다 (WP-4 AC18, {@code ExplainPrompts.truncate}와 같은 기준). */
    static boolean isTruncated(AnalysisFile f, int maxFileChars) {
        Integer length = f.getContentLength();
        return f.isSelected() && length != null && length > maxFileChars;
    }
}
