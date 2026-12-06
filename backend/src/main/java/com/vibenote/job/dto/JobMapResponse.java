package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 직무 역량 지도 (WP-8 AC5~AC7). 희망 직무도 {@code job}도 없으면 job·summary·next가 null이고 stations가 비어 있다. */
@Schema(description = "직무 역량 지도")
public record JobMapResponse(
        @Schema(description = "본 직무. 희망 직무도 job 파라미터도 없으면 null", nullable = true)
                JobRefResponse job,
        @Schema(description = "요약. job이 null이면 null", nullable = true)
                JobMapSummaryResponse summary,
        @Schema(
                        description =
                                "다음 역: 순서대로 첫 IN_PROGRESS 역, 없으면 첫 NOT_STARTED 역의 코드. 둘 다 없으면 null",
                        example = "2001020413_19v4",
                        nullable = true)
                String next,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "역 (NCS 수준 오름차순 → 본선 먼저 → 코드 순)")
                List<JobStationResponse> stations) {

    public static JobMapResponse empty() {
        return new JobMapResponse(null, null, null, List.of());
    }
}
