package com.vibenote.post;

import com.vibenote.common.AdminApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.post.dto.CommunityReportResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 커뮤니티 신고 대기열 (WP-13b A2 AC24·AC25). /api/admin/**은 ADMIN만 (SecurityConfig). 대상 삭제는 글·댓글 DELETE
 * API를 쓴다.
 */
@Tag(name = AdminApiDocs.TAG, description = AdminApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/admin/community-reports")
public class AdminCommunityReportController {

    private final CommunityReportService reportService;

    public AdminCommunityReportController(CommunityReportService reportService) {
        this.reportService = reportService;
    }

    @Operation(summary = "커뮤니티 신고 대기열", description = "신고된 글·댓글을 대상마다 한 행으로 묶어 최근 신고 시각 순으로 준다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "페이지 값 오류 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "관리자 아님 (AUTH_403)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public PageResponse<CommunityReportResponse> queue(@Valid @ParameterObject PageQuery page) {
        return reportService.queue(page);
    }

    @Operation(summary = "커뮤니티 신고 무시", description = "그 대상의 신고를 모두 지워 대기열에서 뺀다. 없어도 204.")
    @ApiResponse(responseCode = "204", description = "처리됨", content = @Content)
    @ApiResponse(
            responseCode = "400",
            description = "대상 종류 허용값 밖 (COMMON_400, details.targetType)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "관리자 아님 (AUTH_403)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dismiss(
            @Parameter(description = "대상 종류 (POST | COMMENT)", example = "POST") @RequestParam
                    String targetType,
            @Parameter(description = "대상 ID", example = "12") @RequestParam long targetId) {
        reportService.dismiss(targetType, targetId);
    }
}
