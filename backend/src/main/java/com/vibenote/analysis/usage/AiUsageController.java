package com.vibenote.analysis.usage;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 오늘 AI 사용량 (F-28a AC1·AC2). */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
public class AiUsageController {

    private final AiUsageService aiUsageService;

    public AiUsageController(AiUsageService aiUsageService) {
        this.aiUsageService = aiUsageService;
    }

    @Operation(
            summary = "오늘 AI 사용량",
            description =
                    "오늘(Asia/Seoul) 기능별 하루 한도·쓴 횟수·남은 횟수를 준다. 실패한 요청은 세지 않고 삭제한 분석은 센다. 시연 계정(설정"
                        + " ai-limits.exempt-user-ids)은 한도가 ai-limits.exempt-limit이다. 횟수는 다음 날 0시에"
                        + " 다시 채워진다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요, 만료·깨진 토큰, 탈퇴 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/users/me/ai-usage")
    public AiUsageResponse today(@AuthenticationPrincipal AuthUser user) {
        return aiUsageService.todayUsage(user.id());
    }
}
