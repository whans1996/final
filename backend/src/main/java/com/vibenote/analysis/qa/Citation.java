package com.vibenote.analysis.qa;

import io.swagger.v3.oas.annotations.media.Schema;

/** 답의 출처 한 곳 (WP-11 AC18·AC21). 프롬프트에 넣은 조각 안의 줄 범위만 남는다. */
@Schema(description = "답의 출처 (파일:줄 범위)")
public record Citation(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일 ID",
                        example = "4120")
                long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "경로 (파일을 넣고 빼도 남는 정본)",
                        example = "src/main/java/com/shop/order/OrderService.java")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "시작 줄 (1부터)",
                        example = "41")
                int startLine,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "끝 줄 (포함)",
                        example = "55")
                int endLine) {}
