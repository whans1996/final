package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 직무 강조에서 개념 하나 (WP-8 AC9). */
@Schema(description = "내 직무와 이어지는 개념")
public record JobFocusConceptResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 ID", example = "7")
                long conceptId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "카드 이름",
                        example = "MyBatis 동적 SQL")
                String name,
        @Schema(description = "쓰인 파일 ID. 없으면 null", example = "41", nullable = true) Long fileId,
        @Schema(
                        description = "쓰인 파일 경로. 없으면 null",
                        example = "src/main/resources/mapper/UserMapper.xml",
                        nullable = true)
                String filePath,
        @Schema(description = "줄 위치. 없으면 null", example = "L12-L30", nullable = true)
                String lineHint,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 카드가 연결된 내 직무 능력단위 (코드 순)")
                List<JobUnitRefResponse> units) {}
