package com.vibenote.job.dto;

import com.vibenote.job.JobRole;
import io.swagger.v3.oas.annotations.media.Schema;

/** 팀 프로젝트의 직무 하나 (WP-8 AC14). 숨김(HIDDEN) 멤버는 세지 않는다. */
@Schema(description = "팀 프로젝트 직무 분포")
public record TeamJobResponse(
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
                        description = "희망 직무가 이 직무인 멤버 수 (숨김 멤버 제외, 합계만 공개 멤버 포함)",
                        example = "2")
                int memberCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "팀 합계 범위의 기준 분석들에서 이 직무 능력단위에 걸린 서로 다른 공개 카드 수",
                        example = "5")
                int conceptCount) {}
