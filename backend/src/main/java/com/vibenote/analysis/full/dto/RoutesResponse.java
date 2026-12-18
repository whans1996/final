package com.vibenote.analysis.full.dto;

import com.vibenote.analysis.full.RouteStep;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 모든 요청 경로 (AX-1 AC24). */
@Schema(description = "모든 요청 경로")
public record RoutesResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "요청 경로 단계 상태. OFF는 모든 파일 해설을 끈 분석, SKIPPED는 찾은 API가 없거나 단계를 끔",
                        allowableValues = {
                            "OFF", "PENDING", "RUNNING", "DONE", "PARTIAL", "SKIPPED", "FAILED"
                        },
                        example = "DONE")
                String status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "엔드포인트별 경로 (없으면 빈 배열)")
                List<Route> routes) {

    @Schema(description = "엔드포인트 하나의 요청 경로")
    public record Route(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "POST") String method,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "/api/todos")
                    String path,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "모든 단계 문장 속 이름을 코드에서 찾았는가",
                            example = "true")
                    boolean grounded,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "FE 호출 → 컨트롤러 → 서비스 → 매퍼 → XML 순 단계 (코드로 이은 것만)")
                    List<RouteStep> steps) {}
}
