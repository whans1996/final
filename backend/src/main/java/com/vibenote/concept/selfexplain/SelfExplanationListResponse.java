package com.vibenote.concept.selfexplain;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 그 카드의 내 설명 (지운 것 빼고 최근 순 5개, WP-7b 구현 중 추가). */
@Schema(description = "그 카드의 내 설명 목록")
public record SelfExplanationListResponse(
        @Schema(description = "최근 요청 순, 최대 5개") List<SelfExplanationResponse> items) {}
