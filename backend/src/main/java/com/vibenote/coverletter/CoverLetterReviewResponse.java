package com.vibenote.coverletter;

import io.swagger.v3.oas.annotations.media.Schema;

/** 자소서 카드를 면접 전 복습에 넣은 결과 (WP-9 AC28). */
@Schema(description = "면접 전 복습에 추가한 결과")
public record CoverLetterReviewResponse(
        @Schema(description = "새로 복습에 넣은 카드 수", example = "2") int added,
        @Schema(description = "이미 복습 중이라 건너뛴 카드 수", example = "1") int skipped) {}
