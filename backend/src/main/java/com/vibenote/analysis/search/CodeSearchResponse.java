package com.vibenote.analysis.search;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 분석 안 코드 검색 결과 (WP-11 AC12). */
@Schema(description = "분석 안 코드 검색 결과")
public record CodeSearchResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "trim한 검색어",
                        example = "transaction")
                String query,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "찾은 곳. 선정 파일 먼저 경로순, 파일마다 줄 5개·전체 50개까지")
                List<Hit> hits,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "50개를 넘어 잘렸는지",
                        example = "false")
                boolean truncated) {

    @Schema(description = "찾은 곳 하나")
    public record Hit(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "파일 ID",
                            example = "4120")
                    long fileId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "경로",
                            example = "src/main/java/com/shop/order/OrderService.java")
                    String path,
            @Schema(description = "줄 번호 (1부터). 경로만 맞으면 null", example = "42", nullable = true)
                    Integer line,
            @Schema(
                            description = "그 줄 내용 (200자까지). 경로만 맞으면 null",
                            example = "    @Transactional",
                            nullable = true)
                    String preview) {}
}
