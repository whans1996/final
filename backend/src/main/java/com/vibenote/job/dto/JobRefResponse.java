package com.vibenote.job.dto;

import com.vibenote.job.JobDefinition;
import com.vibenote.job.JobRole;
import io.swagger.v3.oas.annotations.media.Schema;

/** 응답 안의 직무 표시 (WP-8 AC5·AC9). */
@Schema(description = "직무 요약")
public record JobRefResponse(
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
                String subClass) {

    public static JobRefResponse of(JobDefinition def) {
        return new JobRefResponse(def.role(), def.name(), def.subClass());
    }
}
