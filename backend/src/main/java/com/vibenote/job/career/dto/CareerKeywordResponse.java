package com.vibenote.job.career.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 공고가 원하는 것 한 줄 (UX-7 AC83): 공고에서 찾은 말과 그 카드, 내 상태. */
@Schema(description = "공고 키워드 하나")
public record CareerKeywordResponse(
        @Schema(description = "공고에서 찾은 말", example = "Spring") String keyword,
        @Schema(description = "카드 id", example = "12") long conceptId,
        @Schema(description = "카드 이름", example = "IoC 컨테이너와 빈") String name,
        @Schema(description = "내 상태") CareerCardStatus status) {}
