package com.vibenote.analysis.flow;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 실행 흐름 요청 (F-07 AC8). 중복 (method, path, scenario)는 FlowService가 COMMON_400으로 막는다. */
@Schema(description = "실행 흐름 요청")
public record CreateFlowsRequest(
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "흐름을 만들 API (개요 apis에서 1~3개, 중복 불가)"),
                        minItems = 1,
                        maxItems = 3)
                @NotEmpty(message = "실행 흐름을 만들 API를 하나 이상 고르세요.")
                @Size(min = 1, max = 3, message = "API는 한 번에 1~3개를 고를 수 있습니다.")
                List<@NotNull(message = "API를 입력하세요.") @Valid Endpoint> endpoints) {

    @Schema(name = "FlowEndpoint", description = "API 하나 (개요 apis의 method·path 그대로)")
    public record Endpoint(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "HTTP 메서드 (개요 apis 값, ANY 포함)",
                            example = "POST")
                    @NotBlank(message = "method를 입력하세요.")
                    String method,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "경로",
                            example = "/api/todos")
                    @NotBlank(message = "path를 입력하세요.")
                    String path,
            @Schema(
                            description =
                                    "시나리오 (WP-5 AC23). NORMAL 정상 경로(기본), FAILURE 검증 실패·예외 경로. 같은"
                                            + " API의 둘은 따로 만들 수 있다",
                            example = "NORMAL",
                            nullable = true)
                    FlowScenario scenario) {

        public Endpoint(String method, String path) {
            this(method, path, null);
        }

        /** 빠지면 NORMAL. */
        public FlowScenario scenarioOrNormal() {
            return scenario == null ? FlowScenario.NORMAL : scenario;
        }

        /** 개요 apis와 맞춰 보는 키 ({@code "POST /api/todos"}). */
        String endpoint() {
            return method + " " + path;
        }

        /** 중복 검사 키 ({@code "POST /api/todos FAILURE"}, {@link AnalysisFlow#key()}와 같다). */
        String key() {
            return endpoint() + " " + scenarioOrNormal();
        }
    }
}
