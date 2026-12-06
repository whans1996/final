package com.vibenote.follow.dto;

import com.vibenote.common.Level;
import com.vibenote.follow.domain.Person;
import io.swagger.v3.oas.annotations.media.Schema;

/** 회원 검색 결과 한 명 (WP-13b AC17). */
@Schema(description = "회원 검색 결과")
public record PersonResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "회원 ID", example = "12")
                long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "닉네임", example = "스프링러버")
                String nickname,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "학습 수준",
                        example = "JUNIOR")
                Level level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "소개",
                        example = "백엔드 공부 중")
                String bio,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "팔로워 수", example = "4")
                long followerCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내가 팔로우 중인지",
                        example = "false")
                boolean following) {

    public static PersonResponse from(Person row) {
        return new PersonResponse(
                row.getId(),
                row.getNickname(),
                row.getLevel(),
                row.getBio(),
                row.getFollowerCount(),
                row.isFollowing());
    }
}
