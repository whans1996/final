package com.vibenote.interview;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 내 프로젝트별 설명 준비도 (NU-3 AC17). Tag 설명은 UserController에 있다. */
@Tag(name = "회원")
@RestController
public class InterviewReadinessController {

    private final InterviewReadinessService readinessService;

    public InterviewReadinessController(InterviewReadinessService readinessService) {
        this.readinessService = readinessService;
    }

    @Operation(
            summary = "내 프로젝트별 설명 준비도",
            description =
                    "최근에 분석한 내 프로젝트 순으로, 프로젝트마다 가장 최근(미삭제) 분석의 지금 면접 질문 수·답한 질문 수·잘 답한(가장 최근 DONE"
                            + " 피드백이 GOOD) 질문 수를 준다. 질문을 만들지 않았으면 셋 다 0이다 (NU-3 AC17).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "limit가 1~10 밖이거나 숫자가 아님 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요, 만료·깨진 토큰 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/users/me/interview-readiness")
    public InterviewReadinessResponse readiness(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(description = "프로젝트 수 (1~10, 기본 3)", example = "3")
                    @RequestParam(defaultValue = "3")
                    int limit) {
        return readinessService.find(user.id(), limit);
    }
}
