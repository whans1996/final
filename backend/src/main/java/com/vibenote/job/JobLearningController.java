package com.vibenote.job;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.job.dto.JobMapResponse;
import com.vibenote.job.dto.JobRecommendationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 직무 역량 지도·직무 추천 (WP-8 H2·H4). Tag 설명은 UserController에 있다. */
@Tag(name = "회원")
@RestController
@RequestMapping("/api/users/me")
public class JobLearningController {

    private final JobLearningService jobLearningService;

    public JobLearningController(JobLearningService jobLearningService) {
        this.jobLearningService = jobLearningService;
    }

    @Operation(
            summary = "내 직무 역량 지도",
            description =
                    "직무의 능력단위 전부(본선 = 그 NCS 세분류)와 환승역(다른 세분류에서 함께 쓰는 능력단위)마다 연결 공개 카드 수, 학습함·읽음 수,"
                        + " 오답 노트 문항 수, 진척, 상태를 준다. 만나지 않은 능력단위도 있다. job이 없으면 희망 직무로 보고, 둘 다 없으면 빈"
                        + " 지도다 (WP-8).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "job이 6종 밖 (COMMON_400, details.job)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/job-map")
    public JobMapResponse getMap(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            description =
                                    "볼 직무 (APP_SW·DB·SECURITY·UI_UX·ARCHITECTURE·TEST). 없으면 희망 직무",
                            example = "DB")
                    @RequestParam(required = false)
                    String job) {
        return jobLearningService.getMap(user.id(), job);
    }

    @Operation(
            summary = "직무 추천",
            description =
                    "6개 직무마다 학습함·읽음 카드 수와 내 완료 분석의 개념 수로 점수(학습함×2 + 읽음 + 내 코드 개념)를 내 높은 순으로"
                            + " 준다. 점수가 가장 높고 0보다 큰 직무 하나만 recommended다 (WP-8).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/job-recommendations")
    public List<JobRecommendationResponse> recommend(@AuthenticationPrincipal AuthUser user) {
        return jobLearningService.recommend(user.id());
    }
}
