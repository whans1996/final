package com.vibenote.follow;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.follow.dto.PeopleRecommendationResponse;
import com.vibenote.follow.dto.PersonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 회원 검색·추천 (WP-13b J4, B). 모두 로그인 필요. */
@Tag(name = "회원", description = "프로필 조회·수정, 학습 통계, 회원 탈퇴")
@RestController
@RequestMapping("/api/users")
public class PeopleController {

    private final PeopleService peopleService;

    public PeopleController(PeopleService peopleService) {
        this.peopleService = peopleService;
    }

    @Operation(
            summary = "회원 검색",
            description =
                    "닉네임에 q(앞뒤 공백 제거, 대소문자 무시, %·_는 글자 그대로)가 든 활동 회원을 닉네임 같음 → 앞 일치 → 포함 다음 id 순으로"
                            + " 준다. 나 자신·탈퇴 회원은 빠진다 (WP-13b AC17).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "q가 비었거나 30자 초과, 페이지 값 오류 (COMMON_400, details.q)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/search")
    public PageResponse<PersonResponse> search(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(description = "닉네임 검색어 (1~30자)", example = "스프링")
                    @RequestParam(required = false)
                    String q,
            @Valid @ParameterObject PageQuery page) {
        return peopleService.search(user.id(), q, page);
    }

    @Operation(
            summary = "추천 회원",
            description =
                    "내 팔로잉이 팔로우한 사람(겹치는 수 많은 순)을 먼저, 모자라면 팔로워 많은 순(같으면 id 순) 회원으로 채워 최대 10명. 나·이미"
                        + " 팔로우한 사람·탈퇴 회원은 없고, 채우기에는 팔로워나 활동 기록이 있는 회원만 쓴다 (WP-13b AC18, #530).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/recommendations")
    public PeopleRecommendationResponse recommendations(@AuthenticationPrincipal AuthUser user) {
        return peopleService.recommendations(user.id());
    }
}
