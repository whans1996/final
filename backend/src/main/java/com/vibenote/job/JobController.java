package com.vibenote.job;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.job.dto.JobPostingsResponse;
import com.vibenote.job.dto.JobResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 직무 목록·채용공고 (WP-8 H1·H5). Tag 설명은 UserController에 있다. */
@Tag(name = "회원")
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;
    private final JobPostingService jobPostingService;

    public JobController(JobService jobService, JobPostingService jobPostingService) {
        this.jobService = jobService;
        this.jobPostingService = jobPostingService;
    }

    @Operation(
            summary = "직무 목록",
            description =
                    "희망 직무로 고를 수 있는 6개 직무(NCS 세분류)를 고정 순서로 준다. 본선 능력단위 수, 환승역 수, 고용24 채용 검색 링크가"
                            + " 있다 (WP-8). 로그인하지 않아도 된다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @GetMapping
    public List<JobResponse> list() {
        return jobService.list();
    }

    @Operation(
            summary = "직무별 공채속보",
            description =
                    "고용24 공채속보(한국고용정보원, 공공누리 제4유형)에서 그 직무 직종의 마감 전 공고를 최대 5건 준다."
                            + " 제목에 직무 키워드가 있는 공고를 먼저, 그 안에서 마감일 빠른 순 (#396)."
                            + " 받은 값을 고치지 않고 DB에 저장하지 않는다(직무별 메모리 캐시: 성공 1시간·실패 5분). 키가 없거나 조회가"
                            + " 실패하면 available=false와 검색 주소만 준다 (WP-8 H5).")
    @ApiResponse(responseCode = "200", description = "조회 성공 (실패해도 200, available=false)")
    @ApiResponse(
            responseCode = "400",
            description = "code가 6종 밖 (COMMON_400, details.code)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{code}/postings")
    public JobPostingsResponse postings(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(description = "직무 코드", example = "DB") @PathVariable String code) {
        return jobPostingService.getPostings(user.id(), code);
    }
}
