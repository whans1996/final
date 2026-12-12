package com.vibenote.analysis.version;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 바뀐 파일 하나의 줄 단위 차이 (WP-11 AC17). */
@Schema(description = "파일 줄 단위 차이")
public record FileDiffResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "경로",
                        example = "src/main/java/com/shop/order/OrderService.java")
                String path,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "바뀐 덩어리 (앞뒤 3줄 문맥)")
                List<Hunk> hunks,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "한쪽이 2,000줄을 넘어 앞 2,000줄만 비교했는지",
                        example = "false")
                boolean truncated) {

    @Schema(description = "바뀐 덩어리")
    public record Hunk(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "이전 버전 시작 줄",
                            example = "40")
                    int oldStart,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "이번 버전 시작 줄",
                            example = "40")
                    int newStart,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "줄들")
                    List<Line> lines) {}

    @Schema(description = "차이의 한 줄")
    public record Line(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "CONTEXT 문맥, ADDED 더한 줄, REMOVED 뺀 줄",
                            allowableValues = {"CONTEXT", "ADDED", "REMOVED"},
                            example = "ADDED")
                    String type,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "줄 내용",
                            example = "    return saved;")
                    String text) {}
}
