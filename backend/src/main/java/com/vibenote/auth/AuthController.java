package com.vibenote.auth;

import com.vibenote.auth.dto.ChangePasswordRequest;
import com.vibenote.auth.dto.LoginRequest;
import com.vibenote.auth.dto.LoginResponse;
import com.vibenote.auth.dto.SignupOptionsResponse;
import com.vibenote.common.config.OpenApiConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import com.vibenote.user.dto.SignupResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 회원가입(F-01), 로그인·재발급·로그아웃(F-02), 가입 설정·비밀번호 변경·모든 기기 로그아웃(WP-3). 비밀번호 변경과 모든 기기 로그아웃만 로그인이 필요하다.
 */
@Tag(name = "인증", description = "회원가입, 로그인, 토큰 재발급, 로그아웃, 비밀번호 변경")
@RestController
@RequestMapping("/api/auth")
@SecurityRequirements
public class AuthController {

    private static final String SET_COOKIE_ISSUE =
            "refresh_token=<토큰>; Path=/api/auth; Max-Age=1209600; HttpOnly; SameSite=Strict (운영은"
                    + " Secure)";
    private static final String SET_COOKIE_CLEAR =
            "refresh_token=; Path=/api/auth; Max-Age=0 (쿠키 삭제)";

    private final UserService userService;
    private final AuthService authService;
    private final RefreshTokenCookie refreshTokenCookie;

    public AuthController(
            UserService userService,
            AuthService authService,
            RefreshTokenCookie refreshTokenCookie) {
        this.userService = userService;
        this.authService = authService;
        this.refreshTokenCookie = refreshTokenCookie;
    }

    @Operation(
            summary = "가입 화면 설정",
            description = "초대 코드가 필요한지와 지금 고지 버전을 준다 (WP-3 AC5). 가입 요청의 termsVersion으로 이 값을 보낸다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @GetMapping("/signup-options")
    public SignupOptionsResponse signupOptions() {
        return new SignupOptionsResponse(userService.inviteRequired(), userService.termsVersion());
    }

    @Operation(
            summary = "회원가입",
            description =
                    "이메일·비밀번호·닉네임·학습 수준과 고지 동의·만 14세 확인·고지 버전, 필요하면 초대 코드로 가입한다. 로그인은 따로 호출한다."
                            + " 초대 코드는 이메일·닉네임 중복보다 먼저 본다 (WP-3).")
    @ApiResponse(responseCode = "201", description = "가입 성공")
    @ApiResponse(
            responseCode = "400",
            description =
                    "검증 실패·동의 안 함·고지 버전 다름 (COMMON_400, details에 필드별 사유), 초대 코드 없음·틀림·만료·취소·소진"
                            + " (USER_004, details.inviteCode)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "이메일 또는 닉네임 중복 (USER_409, details에 해당 필드)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "같은 IP의 요청이 너무 많음 (COMMON_429, Retry-After 헤더, WP-2)",
            headers = @Header(name = "Retry-After", description = "다시 시도할 수 있을 때까지 남은 초"),
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public SignupResponse signup(@Valid @RequestBody SignupRequest request) {
        return new SignupResponse(userService.register(request));
    }

    @Operation(
            summary = "로그인",
            description =
                    "Access 토큰과 회원 정보를 본문으로, Refresh 토큰을 HttpOnly 쿠키 refresh_token(Path=/api/auth,"
                            + " 14일)으로 준다.")
    @ApiResponse(
            responseCode = "200",
            description = "로그인 성공",
            headers = @Header(name = "Set-Cookie", description = SET_COOKIE_ISSUE))
    @ApiResponse(
            responseCode = "400",
            description = "이메일·비밀번호 누락 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "이메일 없음·비밀번호 불일치·탈퇴 회원 (AUTH_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "같은 IP의 요청이 너무 많음 (COMMON_429, Retry-After 헤더, WP-2)",
            headers = @Header(name = "Retry-After", description = "다시 시도할 수 있을 때까지 남은 초"),
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        AuthService.IssuedTokens tokens = authService.login(request);
        response.addHeader(HttpHeaders.SET_COOKIE, refreshTokenCookie.issue(tokens.refreshToken()));
        return tokens.body();
    }

    @Operation(
            summary = "토큰 재발급",
            description =
                    "refresh_token 쿠키로 새 Access 토큰을 받고, Refresh 토큰도 새로 바꾼다(회전). 앱 시작 시 세션 복원에도 쓴다.")
    @ApiResponse(
            responseCode = "200",
            description = "재발급 성공",
            headers = @Header(name = "Set-Cookie", description = SET_COOKIE_ISSUE))
    @ApiResponse(
            responseCode = "401",
            description =
                    "쿠키 없음·무효·만료·이미 사용·탈퇴 회원 (AUTH_002). 만료·탈퇴면 쿠키를 지우고, 없거나 이미 회전된 토큰이면 다른 탭이 받은 새"
                            + " 쿠키를 지키려고 그대로 둔다",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "같은 IP의 요청이 너무 많음 (COMMON_429, Retry-After 헤더, WP-2)",
            headers = @Header(name = "Retry-After", description = "다시 시도할 수 있을 때까지 남은 초"),
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/refresh")
    public LoginResponse refresh(
            @CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken,
            HttpServletResponse response) {
        try {
            AuthService.IssuedTokens tokens = authService.refresh(refreshToken);
            response.addHeader(
                    HttpHeaders.SET_COOKIE, refreshTokenCookie.issue(tokens.refreshToken()));
            return tokens.body();
        } catch (AuthService.UnknownRefreshTokenException e) {
            // 없거나 이미 회전된 토큰: 다른 탭이 먼저 회전해 받은 새 쿠키일 수 있어 지우지 않는다
            throw e;
        } catch (BusinessException e) {
            // 쓸 수 없는 쿠키(만료·탈퇴)는 브라우저에서도 지운다. 본문은 GlobalExceptionHandler가 만든다
            response.addHeader(HttpHeaders.SET_COOKIE, refreshTokenCookie.clear());
            throw e;
        }
    }

    @Operation(summary = "로그아웃", description = "이 기기의 Refresh 토큰을 폐기하고 쿠키를 지운다. 쿠키가 없어도 204.")
    @ApiResponse(
            responseCode = "204",
            description = "로그아웃 완료",
            headers = @Header(name = "Set-Cookie", description = SET_COOKIE_CLEAR))
    @ApiResponse(
            responseCode = "429",
            description = "같은 IP의 요청이 너무 많음 (COMMON_429, Retry-After 헤더, WP-2)",
            headers = @Header(name = "Retry-After", description = "다시 시도할 수 있을 때까지 남은 초"),
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(
            @CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken,
            HttpServletResponse response) {
        authService.logout(refreshToken);
        response.addHeader(HttpHeaders.SET_COOKIE, refreshTokenCookie.clear());
    }

    @Operation(
            summary = "비밀번호 변경",
            description =
                    "현재 비밀번호를 확인하고 바꾼다. 이 회원의 모든 Refresh 토큰을 폐기하고 새로 로그인한 것처럼 Access 토큰과"
                            + " refresh_token 쿠키를 다시 준다. 다른 기기는 Access 토큰이 끝나면(최대 30분) 로그아웃된다 (WP-3"
                            + " AC17).")
    @SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
    @ApiResponse(
            responseCode = "200",
            description = "변경 성공",
            headers = @Header(name = "Set-Cookie", description = SET_COOKIE_ISSUE))
    @ApiResponse(
            responseCode = "400",
            description =
                    "현재 비밀번호 틀림 (USER_001, details.currentPassword), 새 비밀번호가 규칙에 안 맞거나 현재와 같음"
                            + " (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "시연 계정 (USER_005)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "같은 IP의 요청이 너무 많음 (COMMON_429, Retry-After 헤더, 10분에 5회)",
            headers = @Header(name = "Retry-After", description = "다시 시도할 수 있을 때까지 남은 초"),
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/password")
    public LoginResponse changePassword(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletResponse response) {
        AuthService.IssuedTokens tokens = authService.changePassword(user.id(), request);
        response.addHeader(HttpHeaders.SET_COOKIE, refreshTokenCookie.issue(tokens.refreshToken()));
        return tokens.body();
    }

    @Operation(
            summary = "모든 기기에서 로그아웃",
            description =
                    "이 회원의 모든 Refresh 토큰을 폐기하고 이 브라우저의 쿠키를 지운다. 다른 기기는 Access 토큰이 끝나면 로그아웃된다 (WP-3"
                            + " AC18).")
    @SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
    @ApiResponse(
            responseCode = "204",
            description = "로그아웃 완료",
            headers = @Header(name = "Set-Cookie", description = SET_COOKIE_CLEAR))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/logout-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logoutAll(@AuthenticationPrincipal AuthUser user, HttpServletResponse response) {
        authService.logoutAll(user.id());
        response.addHeader(HttpHeaders.SET_COOKIE, refreshTokenCookie.clear());
    }
}
