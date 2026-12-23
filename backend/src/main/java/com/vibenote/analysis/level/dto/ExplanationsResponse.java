package com.vibenote.analysis.level.dto;

import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.AnalysisOverview.LayerRole;
import com.vibenote.analysis.explain.AnalysisOverview.ReadingStep;
import com.vibenote.common.Level;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 한 수준의 설명 (WP-6 AC6). 그 수준에서 만든 단위만 들어간다. 개요의 techStack·apis는 수준과 무관하므로 분석 상세 응답 값을 쓴다. */
@Schema(description = "한 수준의 개요·파일·흐름 설명")
public record ExplanationsResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "수준", example = "SENIOR")
                Level level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "ORIGINAL(원래 수준), NONE(작업 없음), 그 밖은 수준 전환 작업 상태",
                        example = "RUNNING",
                        allowableValues = {
                            "ORIGINAL",
                            "NONE",
                            "PENDING",
                            "RUNNING",
                            "DONE",
                            "FAILED",
                            "CANCELED"
                        })
                String status,
        @Schema(description = "개요. 이 수준에서 아직 만들지 않았으면 null", nullable = true)
                OverviewExplanation overview,
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "만든 파일 설명 (id 순). 남·비회원·링크 열람자에게는 선별 파일만"))
                List<FileExplanationItem> files,
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "만든 흐름 설명 (id 순)"))
                List<FlowExplanationItem> flows) {

    @Schema(description = "수준별 개요")
    public record OverviewExplanation(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "요약 문단")
                    ExplanationParagraph summary,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "레이어별 역할"))
                    List<LayerRole> layers,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description = "처음 읽을 파일 순서"))
                    List<ReadingStep> readingOrder,
            @Schema(description = "프로젝트를 관통하는 비유 (WP-6 F2). 입문 개요에만 있고 없으면 null", nullable = true)
                    AnalysisOverview.Metaphor metaphor) {}

    @Schema(description = "수준별 파일 설명")
    public record FileExplanationItem(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "파일 ID",
                            example = "12")
                    long fileId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "파일 경로",
                            example = "src/main/java/com/example/todo/TodoService.java")
                    String path,
            @Schema(description = "파일 layer", example = "service", nullable = true) String layer,
            @Schema(description = "파일 역할 한 줄", example = "할 일 저장 규칙을 맡는 서비스", nullable = true)
                    String role,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "설명 문단")
                    ExplanationParagraph summary,
            @Schema(description = "왜 이렇게 짰나 문단", nullable = true) ExplanationParagraph whyThisWay,
            @Schema(description = "흔한 오해 문단", nullable = true)
                    ExplanationParagraph commonMisconception) {}

    @Schema(description = "수준별 실행 흐름 설명")
    public record FlowExplanationItem(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "흐름 ID",
                            example = "3")
                    long flowId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "API",
                            example = "POST /api/todos")
                    String endpoint,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "흐름 요약 문단")
                    ExplanationParagraph summary,
            @ArraySchema(
                            arraySchema =
                                    @Schema(
                                            requiredMode = Schema.RequiredMode.REQUIRED,
                                            description =
                                                    "단계. 개수·순서·layer·path·symbol은 원래 흐름과 같다 (AC4)"))
                    List<FlowStepExplanation> steps) {}

    @Schema(description = "수준별 흐름 단계")
    public record FlowStepExplanation(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "단계 번호 (1부터)",
                            example = "1")
                    int no,
            @Schema(description = "파일 layer", example = "controller", nullable = true) String layer,
            @Schema(
                            description =
                                    "파일 ID. 분석에 없는 경로면 null. 주인에게는 선별 밖 파일에도 붙고, 남에게는 선별 밖 파일이면"
                                            + " null (#468)",
                            example = "101",
                            nullable = true)
                    Long fileId,
            @Schema(
                            nullable = true,
                            description = "파일 경로. 남(주인이 아닌 사람·비회원)에게는 선별 밖 파일 단계면 null (#468)",
                            example = "src/main/java/com/example/todo/TodoController.java")
                    String path,
            @Schema(description = "클래스.메서드", example = "TodoController.create", nullable = true)
                    String symbol,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "단계 이름",
                            example = "요청 받기")
                    String title,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "단계 설명 문단")
                    ExplanationParagraph description) {}
}
