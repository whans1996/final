package com.vibenote.job.career;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.job.career.dto.CareerGoalRequest;
import com.vibenote.job.career.dto.CareerGoalResponse;
import com.vibenote.job.career.dto.CareerReadinessResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 취업 목표·목표 직무 준비도 (UX-7 AC81~AC87). 모두 본인 것만 다룬다. Tag 설명은 UserController에 있다. */
@Tag(name = "회원")
@RestController
@RequestMapping("/api/users/me")
public class CareerGoalController {

    private final CareerGoalService careerGoalService;
    private final CareerReadinessService careerReadinessService;

    public CareerGoalController(
            CareerGoalService careerGoalService, CareerReadinessService careerReadinessService) {
        this.careerGoalService = careerGoalService;
        this.careerReadinessService = careerReadinessService;
    }

    @Operation(
            summary = "내 취업 목표",
            description =
                    "희망 직무(채용 직무명)·뒤에서 매핑한 NCS 직무·목표 회사·채용 공고 본문·면접일(학습 목표의 면접일)을 준다. 정하지 않았으면"
                            + " set=false다 (UX-7 AC81·AC82·AC84).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/career-goal")
    public CareerGoalResponse getCareerGoal(@AuthenticationPrincipal AuthUser user) {
        return careerGoalService.get(user.id());
    }

    @Operation(
            summary = "내 취업 목표 저장",
            description =
                    "희망 직무·목표 회사(100자)·채용 공고 본문(5,000자)을 통째로 바꾼다. 회사·공고가 빈 값이면 지운다. 직무를 처음 정하거나 바꾸면"
                            + " NCS 희망 직무도 매핑 값(백엔드·풀스택 → APP_SW, 프론트엔드 → UI_UX, 데이터 → DB, 아직 모름 →"
                            + " 지움)으로 바꾼다 (UX-7 AC81·AC82).")
    @ApiResponse(responseCode = "200", description = "저장 성공. 저장된 목표")
    @ApiResponse(
            responseCode = "400",
            description = "검증 실패 (COMMON_400, details.jobRole·company·postingText)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/career-goal")
    public CareerGoalResponse saveCareerGoal(
            @AuthenticationPrincipal AuthUser user, @Valid @RequestBody CareerGoalRequest request) {
        return careerGoalService.put(user.id(), request);
    }

    @Operation(
            summary = "채용 공고 지우기",
            description = "목표 회사와 채용 공고 본문을 지운다. 희망 직무는 남는다. 목표가 없어도 200이다 (UX-7 AC82).")
    @ApiResponse(responseCode = "200", description = "지움. 남은 목표")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/career-goal")
    public CareerGoalResponse clearPosting(@AuthenticationPrincipal AuthUser user) {
        return careerGoalService.clearPosting(user.id());
    }

    @Operation(
            summary = "목표 직무 준비도",
            description =
                    "공고 본문에서 개념 카드 이름·별칭 사전으로 뽑은 키워드(AI 없음)와 직무 트랙 카드마다 내 상태(PROVEN 내 코드에 있음 ·"
                        + " STUDIED 공부함 · TODO 아직)를 준다. 공고 본문 자체는 담지 않는다 (UX-7 AC83·AC86·AC87).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료·탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/career-readiness")
    public CareerReadinessResponse careerReadiness(@AuthenticationPrincipal AuthUser user) {
        return careerReadinessService.get(user.id());
    }
}
