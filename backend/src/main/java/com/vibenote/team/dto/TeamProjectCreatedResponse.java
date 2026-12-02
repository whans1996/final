package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 등록한 팀 프로젝트 (T-1a AC1). */
@Schema(description = "등록한 팀 프로젝트")
public record TeamProjectCreatedResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "팀 프로젝트 ID",
                        example = "7")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이름 (주소의 마지막 조각)",
                        example = "study-mate")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "정규화한 저장소 주소",
                        example = "https://github.com/demo/study-mate")
                String sourceUrl,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "등록 시각",
                        example = "2026-12-03T10:00:00+09:00")
                OffsetDateTime createdAt) {}
