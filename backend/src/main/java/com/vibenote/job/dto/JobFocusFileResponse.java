package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 직무 강조에서 파일 하나 (WP-8 AC9). */
@Schema(description = "내 직무와 이어지는 파일")
public record JobFocusFileResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석 파일 ID",
                        example = "41")
                long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일 경로",
                        example = "src/main/resources/mapper/UserMapper.xml")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 파일에서 내 직무에 걸린 개념 수",
                        example = "1")
                int conceptCount) {}
