package com.vibenote.user;

import com.vibenote.auth.RefreshTokenCookie;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.user.dto.MyProfileResponse;
import com.vibenote.user.dto.UpdateProfileRequest;
import com.vibenote.user.dto.UserProfileResponse;
import com.vibenote.user.dto.UserStatsResponse;
import com.vibenote.user.dto.WithdrawRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 내 프로필 조회·수정·탈퇴, 공개 프로필·학습 통계 (F-03). 공개 GET은 SecurityConfig.PUBLIC_GET_PATHS에 있다. */
@Tag(name = "회원", description = "프로필 조회·수정, 학습 통계, 회원 탈퇴")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserStatsService userStatsService;
    private final UserWithdrawalService userWithdrawalService;
    private final RefreshTokenCookie refreshTokenCookie;

    public UserController(
            UserService userService,
            UserStatsService userStatsService,
            UserWithdrawalService userWithdrawalService,
            RefreshTokenCookie refreshTokenCookie) {
        this.userService = userService;
        this.userStatsService = userStatsService;
        this.userWithdrawalService = userWithdrawalService;
        this.refreshTokenCookie = refreshTokenCookie;
    }

    @Operation(summary = "내 프로필 조회", description = "email·role을 포함한 내 정보를 준다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/me")
    public MyProfileResponse getMe(@AuthenticationPrincipal AuthUser user) {
        return userService.getMe(user.id());
    }

    @Operation(
            summary = "내 프로필 수정",
            description =
                    "닉네임·소개·학습 수준·희망 직무(WP-8) 중 보낸 필드만 바꾼다. null·생략은 그대로, 소개·희망 직무를 빈 문자열로"
                            + " 보내면 지운다.")
    @ApiResponse(responseCode = "200", description = "수정 성공. 수정된 내 프로필")
    @ApiResponse(
            responseCode = "400",
            description = "검증 실패 (COMMON_400, details에 필드별 사유. 희망 직무가 6종 밖이면 details.desiredJob)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "다른 회원이 쓰는 닉네임 (USER_409, details.nickname)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PatchMapping("/me")
    public MyProfileResponse updateMe(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateMe(user.id(), request);
    }

    @Operation(
            summary = "회원 탈퇴",
            description =
                    "현재 비밀번호를 확인한 뒤 비활성화(WITHDRAWN)하고 이메일·닉네임·소개를 마스킹한다. 모든 기기의 Refresh 토큰과 팔로우 관계,"
                        + " 팀 멤버 정보(팀장인 팀은 삭제)를 지우고, 작성한 글·댓글·리뷰와 퀴즈 기록은 남긴다. 같은 이메일로 다시 가입할 수 있다.")
    @ApiResponse(
            responseCode = "204",
            description = "탈퇴 성공",
            headers =
                    @Header(
                            name = "Set-Cookie",
                            description = "refresh_token=; Path=/api/auth; Max-Age=0 (쿠키 삭제)"))
    @ApiResponse(
            responseCode = "400",
            description = "비밀번호 누락 (COMMON_400) 또는 불일치 (USER_001), details.password",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·이미 탈퇴 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "demo 프로필의 시연 계정 (USER_003)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody WithdrawRequest request,
            HttpServletResponse response) {
        userWithdrawalService.withdraw(user.id(), request.password());
        response.addHeader(HttpHeaders.SET_COOKIE, refreshTokenCookie.clear());
    }

    @Operation(summary = "공개 프로필 조회", description = "로그인 없이 볼 수 있다. email·role은 주지 않는다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 회원 또는 탈퇴 회원 (USER_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @SecurityRequirements
    @GetMapping("/{id:\\d+}")
    public UserProfileResponse getProfile(@PathVariable long id) {
        return userService.getPublicProfile(id);
    }

    @Operation(
            summary = "학습 통계",
            description =
                    "완료한 분석 수(삭제 제외. 본인이 아니면 공개 분석만, WP-1 AC21), 학습한 카드 수(퀴즈 정답 카드 ∪ 복습 완료 카드),"
                            + " 퀴즈 정답률(%, 풀이가 없으면 null). 로그인 없이 볼 수 있다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 회원 또는 탈퇴 회원 (USER_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @SecurityRequirements
    @GetMapping("/{id:\\d+}/stats")
    public UserStatsResponse getStats(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return userStatsService.getStats(id, user == null ? null : user.id());
    }
}
