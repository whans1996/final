package com.vibenote.follow.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 추천 회원 목록 (WP-13b AC18). 최대 10명, 팔로잉의 팔로잉 → 팔로워 많은 순. */
@Schema(description = "추천 회원 목록")
public record PeopleRecommendationResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "최대 10명")
                List<RecommendedPersonResponse> items) {}
