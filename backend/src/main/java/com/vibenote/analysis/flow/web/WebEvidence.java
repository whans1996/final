package com.vibenote.analysis.flow.web;

import io.swagger.v3.oas.annotations.media.Schema;

/** 웹 단계의 코드 근거 위치 (W-1 3절). */
@Schema(description = "웹 단계의 코드 근거 위치")
public record WebEvidence(
        @Schema(
                        description = "파일 ID. 선별 밖 파일이면 null (파일 탭 링크 없음)",
                        example = "131",
                        nullable = true)
                Long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일 경로",
                        example = "frontend/src/views/TodoList.vue")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "근거가 처음 나온 줄 (1부터)",
                        example = "42")
                int line) {}
