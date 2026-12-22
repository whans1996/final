package com.vibenote.user.onboarding;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 가입 직후 3질문·말풍선 도움말 기록 (FR-1b AC26). 본인 것만 다룬다. Tag 설명은 UserController에 있다. */
@Tag(name = "회원")
@RestController
@RequestMapping("/api/users/me")
public class OnboardingController {

    private final OnboardingService onboardingService;

    public OnboardingController(OnboardingService onboardingService) {
        this.onboardingService = onboardingService;
    }

    @Operation(
            summary = "내 첫 안내 기록",
            description =
                    "가입 직후 3질문을 마친 시각·내 프로젝트가 있나·본 말풍선 key를 준다. 아무것도 안 했으면"
                            + " welcomeDoneAt·hasProject가 null, coachSeen이 빈 배열이다 (FR-1b"
                            + " AC19·AC21~AC23·AC26).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/onboarding")
    public UserOnboardingResponse getOnboarding(@AuthenticationPrincipal AuthUser user) {
        return onboardingService.get(user.id());
    }

    @Operation(
            summary = "내 첫 안내 기록 바꾸기",
            description =
                    "보낸 필드만 바꾼다. welcomeDone=true는 처음 시각을 지킨다(다시 묻지 않음, AC19). coachSeen은 새로 본 말풍선"
                            + " key를 이미 본 것에 더하고, 빈 배열이면 \"도움말 다시 보기\"로 모두 지운다 (AC23).")
    @ApiResponse(responseCode = "200", description = "저장 성공. 저장된 기록")
    @ApiResponse(
            responseCode = "400",
            description = "검증 실패 (COMMON_400, details.coachSeen: key 형식·100개 넘음. 더한 뒤 100개를 넘어도)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/onboarding")
    public UserOnboardingResponse saveOnboarding(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody UserOnboardingRequest request) {
        return onboardingService.put(user.id(), request);
    }
}
