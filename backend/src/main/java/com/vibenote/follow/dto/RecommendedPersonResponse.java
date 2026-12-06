package com.vibenote.follow.dto;

import com.vibenote.common.Level;
import com.vibenote.follow.domain.Person;
import io.swagger.v3.oas.annotations.media.Schema;

/** 추천 회원 한 명 (WP-13b AC18). 이미 팔로우한 사람은 추천하지 않으므로 following은 늘 false다. */
@Schema(description = "추천 회원")
public record RecommendedPersonResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "회원 ID", example = "31")
                long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "닉네임", example = "자바고수")
                String nickname,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "학습 수준",
                        example = "SENIOR")
                Level level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "소개",
                        example = "바이브노트 운영")
                String bio,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "팔로워 수", example = "7")
                long followerCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내가 팔로우 중인지 (추천은 늘 false)",
                        example = "false")
                boolean following,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "추천 이유. FOLLOWED_BY_FOLLOWING = 내가 팔로우한 사람이 팔로우함, POPULAR = 팔로워가"
                                        + " 많음",
                        allowableValues = {"FOLLOWED_BY_FOLLOWING", "POPULAR"},
                        example = "FOLLOWED_BY_FOLLOWING")
                String reason,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 사람을 팔로우하는 내 팔로잉 수 (POPULAR면 0)",
                        example = "2")
                long mutualCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "이 사람을 팔로우하는 내 팔로잉 중 닉네임 순 첫 사람 (POPULAR면 null)")
                RecommendationVia via) {

    public static final String FOLLOWED_BY_FOLLOWING = "FOLLOWED_BY_FOLLOWING";
    public static final String POPULAR = "POPULAR";

    @Schema(description = "추천 이유가 된 내 팔로잉")
    public record RecommendationVia(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "회원 ID",
                            example = "12")
                    long id,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "닉네임",
                            example = "스프링러버")
                    String nickname) {}

    public static RecommendedPersonResponse followedByFollowing(Person row) {
        return new RecommendedPersonResponse(
                row.getId(),
                row.getNickname(),
                row.getLevel(),
                row.getBio(),
                row.getFollowerCount(),
                false,
                FOLLOWED_BY_FOLLOWING,
                row.getMutualCount(),
                row.getViaId() == null
                        ? null
                        : new RecommendationVia(row.getViaId(), row.getViaNickname()));
    }

    public static RecommendedPersonResponse popular(Person row) {
        return new RecommendedPersonResponse(
                row.getId(),
                row.getNickname(),
                row.getLevel(),
                row.getBio(),
                row.getFollowerCount(),
                false,
                POPULAR,
                0,
                null);
    }
}
