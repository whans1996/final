package com.vibenote.analysis.structure;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 구조 그래프의 파일 하나 (F-21a 3절). */
@Schema(description = "분석 파일 (scope=all이면 선별 밖 파일도)")
public record StructureNode(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 ID", example = "101")
                long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "저장소 기준 경로",
                        example = "src/main/java/com/example/todo/TodoController.java")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일 이름",
                        example = "TodoController.java")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "레이어 (analysis_files.layer 소문자). test·migration·deploy·doc은"
                                        + " scope=all의 선별 밖 파일에서만 온다 (WP-5 AC15)",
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
                        },
                        example = "controller")
                String layer,
        @Schema(
                        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                        nullable = true,
                        description = "한 줄 역할 (F-06). 없으면 null",
                        example = "할 일 API 요청을 받아 서비스로 넘깁니다")
                String role,
        @Schema(
                        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                        nullable = true,
                        description = "파일 설명 요약 (F-06 summary, WP-5 AC4). 설명이 없으면 null",
                        example = "할 일 목록·생성·삭제 API를 받습니다. 검증은 @Valid로 합니다.")
                String summary,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "층 태그 자리 (WP-5 AC4, 학습설계 10.1절). 지금은 언제나 빈 배열",
                        example = "[]")
                List<String> tags,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "선별(설명 대상) 파일인가 (WP-5 AC15). scope=all에서만 false가 온다",
                        example = "true")
                boolean selected) {

    public StructureNode {
        tags = tags == null ? List.of() : List.copyOf(tags);
    }

    /** 설명 요약·태그 없는 선별 노드. */
    public StructureNode(long fileId, String path, String name, String layer, String role) {
        this(fileId, path, name, layer, role, null, List.of(), true);
    }
}
