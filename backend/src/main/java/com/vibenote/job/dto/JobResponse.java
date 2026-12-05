package com.vibenote.job.dto;

import com.vibenote.job.JobRole;
import io.swagger.v3.oas.annotations.media.Schema;

/** 직무 하나 (WP-8 AC1). */
@Schema(description = "직무 (NCS 세분류)")
public record JobResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "직무 코드",
                        example = "DB",
                        allowableValues = {
                            "APP_SW",
                            "DB",
                            "SECURITY",
                            "UI_UX",
                            "ARCHITECTURE",
                            "TEST"
                        })
                JobRole code,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "직무 이름",
                        example = "DB 엔지니어")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NCS 세분류",
                        example = "DB엔지니어링")
                String subClass,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "한 줄 설명",
                        example = "데이터 모델을 설계하고 SQL로 데이터를 다루며 성능과 품질을 관리해요.")
                String description,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "본선 능력단위 수 (그 세분류의 능력단위 수)",
                        example = "13")
                int unitCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "환승역(다른 세분류에서 함께 쓰는 능력단위) 수, 0~3",
                        example = "3")
                int relatedCount,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "채용 검색 링크 (H5)")
                JobSearchResponse jobSearch) {}
