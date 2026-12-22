package com.vibenote.job;

import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.share.ShareTokens;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.job.dto.JobFocusResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 분석의 직무별 강조 (WP-8 H3). 분석 API와 같은 경로에 두지만 직무 도메인이라 따로 둔다. Tag 설명은 AnalysisController에 있다. */
@Tag(name = "분석")
@RestController
@RequestMapping("/api/analyses")
public class AnalysisJobFocusController {

    private final AnalysisJobFocusService analysisJobFocusService;

    public AnalysisJobFocusController(AnalysisJobFocusService analysisJobFocusService) {
        this.analysisJobFocusService = analysisJobFocusService;
    }

    @Operation(
            summary = "분석의 직무별 강조",
            description =
                    "분석 개념 카드(GET /concepts와 같은 범위) 중 카드의 NCS 능력단위가 직무 능력단위(세분류 + 환승역) 안인 개념, 그 파일,"
                        + " 능력단위를 준다. job이 없으면 보는 회원의 희망 직무로 보고, 비회원이거나 희망 직무가 없으면 빈 목록이다. 규칙 기반이며"
                        + " LLM을 부르지 않는다 (WP-8). FR-1f: 보는 회원이 목표 공고를 넣었으면(hasPosting) 공고 요구 스킬마다 이"
                        + " 분석의 코드 근거(파일·줄)·내 이해도(설명 통과·학습함)를 주고, 빈칸이면 개념 카드와 흐름 단원을 추천한다(skills)."
                        + " 공고와 이해도는 보는 회원 것이다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "job이 6종 밖 (COMMON_400, details.job)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id:\\d+}/job-focus")
    public JobFocusResponse getFocus(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @Parameter(description = "볼 직무. 없으면 희망 직무", example = "DB")
                    @RequestParam(required = false)
                    String job) {
        return analysisJobFocusService.getFocus(AnalysisViewer.of(user, shareToken), id, job);
    }
}
