package com.vibenote.post;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.post.dto.CommunityReportRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 글·댓글 신고 (WP-13b A2 AC23). 로그인 필요. */
@Tag(name = PostApiDocs.TAG, description = PostApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/posts/{postId}")
public class CommunityReportController {

    private final CommunityReportService reportService;

    public CommunityReportController(CommunityReportService reportService) {
        this.reportService = reportService;
    }

    @Operation(summary = "글 신고", description = "남의 글을 신고한다. 같은 회원이 다시 신고하면 사유만 바뀐다(멱등).")
    @ApiResponse(responseCode = "204", description = "신고됨", content = @Content)
    @ApiResponse(
            responseCode = "400",
            description = "사유 허용값 밖 (COMMON_400, details.reason) 또는 내 글 (POST_005)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 글 (POST_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reportPost(
            @Parameter(description = "글 ID", example = "12") @PathVariable long postId,
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody CommunityReportRequest request) {
        reportService.reportPost(postId, user.id(), request.reason());
    }

    @Operation(summary = "댓글 신고", description = "남의 댓글을 신고한다. 같은 회원이 다시 신고하면 사유만 바뀐다(멱등).")
    @ApiResponse(responseCode = "204", description = "신고됨", content = @Content)
    @ApiResponse(
            responseCode = "400",
            description = "사유 허용값 밖 (COMMON_400, details.reason) 또는 내 댓글 (POST_005)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 글 (POST_404) 또는 없는 댓글·자리표시 (POST_003)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/comments/{commentId}/reports")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reportComment(
            @Parameter(description = "글 ID", example = "12") @PathVariable long postId,
            @Parameter(description = "댓글 ID", example = "140") @PathVariable long commentId,
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody CommunityReportRequest request) {
        reportService.reportComment(postId, commentId, user.id(), request.reason());
    }
}
