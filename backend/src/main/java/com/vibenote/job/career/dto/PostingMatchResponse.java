package com.vibenote.job.career.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 공고 대조 (UX-7 AC83·AC86 "공고 키워드 n개 중 m개"). */
@Schema(description = "공고 키워드 대조")
public record PostingMatchResponse(
        @Schema(description = "공고 본문을 넣었는지", example = "true") boolean hasPosting,
        @Schema(description = "찾은 키워드 수 (n)", example = "8") int total,
        @Schema(description = "증명됨이거나 공부한 키워드 수 (m)", example = "5") int ready,
        @Schema(description = "코드로 증명된 키워드 수", example = "2") int proven,
        @Schema(description = "공고에 처음 나온 순서") List<CareerKeywordResponse> keywords,
        @Schema(
                        description =
                                "공고에 나왔지만 아직 개념 카드가 없어 준비도 계산에 넣지 않은 기술 (TR-1 AC4, 공고에 처음 나온 순서, 최대"
                                        + " 10개)",
                        example = "[\"Kafka\", \"Kubernetes\"]")
                List<String> uncovered) {}
