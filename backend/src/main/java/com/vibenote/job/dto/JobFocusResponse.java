package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 분석에서 내 직무와 이어지는 개념·파일 (WP-8 AC9~AC11). job이 null이면 목록이 모두 비어 있다. */
@Schema(description = "분석의 직무별 강조")
public record JobFocusResponse(
        @Schema(description = "본 직무. job 파라미터도 희망 직무도 없으면 null", nullable = true)
                JobRefResponse job,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "능력단위 (개념 수 내림차순 → 코드 순)")
                List<JobFocusUnitResponse> units,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 (개념 수 내림차순 → 경로 순)")
                List<JobFocusFileResponse> files,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "개념 (파일 경로 → 개념 이름 순, 파일 없는 개념은 뒤)")
                List<JobFocusConceptResponse> concepts) {

    public static JobFocusResponse empty() {
        return new JobFocusResponse(null, List.of(), List.of(), List.of());
    }
}
