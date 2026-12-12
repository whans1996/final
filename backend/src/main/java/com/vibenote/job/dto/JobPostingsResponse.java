package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 직무별 공채 (WP-8 AC17~AC19). 키가 없거나 고용24 조회가 실패하면 available=false이고 items가 비어 있다. */
@Schema(description = "직무별 공채속보")
public record JobPostingsResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "공채를 받아 왔는지",
                        example = "true")
                boolean available,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "출처",
                        example = "고용24 공채속보")
                String source,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "조회 시각 (캐시면 처음 받은 시각)",
                        example = "2026-12-06T10:00:00+09:00")
                OffsetDateTime fetchedAt,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그 직무의 고용24 채용정보 검색 주소",
                        example =
                                "https://www.work24.go.kr/wk/a/b/1200/retriveDtlEmpSrchList.do?srcKeyword=%EB%B0%B1%EC%97%94%EB%93%9C%20%EA%B0%9C%EB%B0%9C%EC%9E%90")
                String searchUrl,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "마감 전 공고 최대 5건. 제목에 직무 키워드가 있는 공고 먼저, 그 안에서 마감일 빠른 순")
                List<JobPostingResponse> items) {

    public static final String SOURCE = "고용24 공채속보";
}
