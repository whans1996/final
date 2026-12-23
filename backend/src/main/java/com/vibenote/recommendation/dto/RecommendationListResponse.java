package com.vibenote.recommendation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 맞춤 추천 목록 (F-16 3.1절). */
@Schema(description = "맞춤 추천 목록")
public record RecommendationListResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "추천 카드 (점수 → 찜 수 → 평점 → id 순, 최대 size개)")
                List<RecommendationItemResponse> items,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "AI 이유를 아직 만드는 중인지 (WP-4 AC1·AC2). true면 RULE 이유로 먼저 답한 것이고, 화면은"
                                        + " 20초 뒤 한 번만 다시 불러 이유를 바꾼다. 하루 한도·실패 유예·비상 스위치로 부르지 않았으면"
                                        + " false",
                        example = "false")
                boolean aiPending) {}
