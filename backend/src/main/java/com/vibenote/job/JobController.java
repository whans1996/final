package com.vibenote.job;

import com.vibenote.job.dto.JobResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 직무 목록·채용공고 (WP-8 H1·H5). Tag 설명은 UserController에 있다. */
@Tag(name = "회원")
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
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
}
