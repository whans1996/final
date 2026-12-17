package com.vibenote.analysis.full.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 분석 지도: 층 → 모듈 → 파일 (AX-1 AC18~AC21) + 기준 분석과 비교한 변경 표시 (AC32·AC33, 주인만). */
@Schema(description = "분석 지도 (층 → 모듈 → 파일)")
public record AnalysisMapResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        allowableValues = {
                            "OFF", "PENDING", "RUNNING", "DONE", "PARTIAL", "FAILED"
                        })
                String fullRunStatus,
        @Schema(nullable = true, description = "비교한 기준 분석 (주인이고 이전 분석이 있을 때만, AC32)") Base base,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Layer> layers,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기준 분석에 있었지만 지금은 없는 파일 (doc 제외, AC33)")
                List<DeletedFile> deletedFiles) {

    @Schema(description = "비교 기준 분석")
    public record Base(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "41") long analysisId,
            @Schema(nullable = true, description = "기준 분석의 버전 번호", example = "2")
                    Integer versionNumber) {}

    @Schema(description = "지워진 파일")
    public record DeletedFile(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            example =
                                    "backend/src/main/java/com/example/todo/web/LegacyController.java")
                    String path,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "기준 분석에서 속했던 모듈 키",
                            example = "backend/src/main/java/com/example/todo/web")
                    String moduleKey) {}

    @Schema(description = "층 묶음")
    public record Layer(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            allowableValues = {
                                "SCREEN", "API", "SERVICE", "DATA", "CONFIG", "TEST", "OTHER"
                            },
                            example = "API")
                    String group,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "API 입구") String label,
            @Schema(nullable = true, description = "층 요약 2문장 (아직 없으면 null)") String summary,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean grounded,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "4") int fileCount,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Module> modules) {}

    @Schema(description = "모듈 (코드가 정한 폴더 묶음)")
    public record Module(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            example = "backend/src/main/java/com/example/todo/web")
                    String key,
            @Schema(nullable = true, description = "AI가 붙인 이름 (아직 없으면 null)", example = "할 일 API")
                    String name,
            @Schema(nullable = true, description = "한 줄 요약") String summary,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean grounded,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "2") int fileCount,
            @Schema(
                            nullable = true,
                            description = "모듈 변화: 파일이 모두 새것이면 ADDED, 하나라도 바뀌면 MODIFIED, 그대로면 null",
                            allowableValues = {"ADDED", "MODIFIED"})
                    String changed,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<File> files) {}

    @Schema(description = "지도의 파일")
    public record File(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "101") long fileId,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String path,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "TodoController.java")
                    String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "controller")
                    String layer,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            allowableValues = {"CODE", "TEST", "MIGRATION", "CONFIG"})
                    String kind,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "선별 30개에 든 파일")
                    boolean selected,
            @Schema(nullable = true, description = "역할 한 줄") String role,
            @Schema(
                            nullable = true,
                            description =
                                    "역할이 어디서 왔나: EXPLANATION(선별 파일 설명)·DIGEST(간단 해설)·null(아직 없음)",
                            allowableValues = {"EXPLANATION", "DIGEST"})
                    String summarySource,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> tags,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean grounded,
            @Schema(
                            nullable = true,
                            description = "기준 분석과 비교: ADDED(새 파일)·MODIFIED(내용 바뀜)·null(같거나 기준 없음)",
                            allowableValues = {"ADDED", "MODIFIED"})
                    String change) {}
}
