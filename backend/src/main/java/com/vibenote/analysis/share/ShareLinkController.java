package com.vibenote.analysis.share;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.share.dto.CreateShareLinkRequest;
import com.vibenote.analysis.share.dto.ShareLinkCreatedResponse;
import com.vibenote.analysis.share.dto.ShareLinkCurrentResponse;
import com.vibenote.analysis.share.dto.ShareLinkResponse;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 비밀 링크 (WP-1 P11·R3). 만들기·목록·취소는 주인만, 토큰 확인({@code /api/share-links/current})은 비회원도 부른다. 토큰은 URL에
 * 넣지 않고 {@code X-Share-Token} 헤더로만 받는다.
 */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
public class ShareLinkController {

    private final ShareLinkService shareLinkService;

    public ShareLinkController(ShareLinkService shareLinkService) {
        this.shareLinkService = shareLinkService;
    }

    @Operation(
            summary = "비밀 링크 만들기",
            description =
                    "내 DONE 분석(공개·비공개 무관)을 링크를 가진 사람만 보게 하는 비밀 링크를 만든다. 토큰 원문은 이 응답에서만 주고 서버는"
                            + " SHA-256 해시만 저장한다. 링크를 가진 사람은 공개 분석의 남과 같은 범위(선별 파일만, 메모 없음)로 본다."
                            + " 활성 링크는 분석당 5개까지.")
    @ApiResponse(responseCode = "201", description = "만듦")
    @ApiResponse(
            responseCode = "400",
            description = "expiresInDays가 1·7·30이 아님 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 DONE이 아님 (ANALYSIS_006), 활성 링크가 이미 5개 (ANALYSIS_012)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/analyses/{id:\\d+}/share-links")
    @ResponseStatus(HttpStatus.CREATED)
    public ShareLinkCreatedResponse create(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @RequestBody CreateShareLinkRequest request) {
        return shareLinkService.create(user.id(), id, request.expiresInDays());
    }

    @Operation(
            summary = "비밀 링크 목록",
            description =
                    "내 분석의 비밀 링크를 만든 최신순으로 준다. 활성 링크는 모두, 만료·취소 링크는 최근 50개만 준다. 토큰·해시는 주지 않는다.")
    @ApiResponse(responseCode = "200", description = "조회 성공 (없으면 빈 배열)")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/analyses/{id:\\d+}/share-links")
    public List<ShareLinkResponse> list(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return shareLinkService.list(user.id(), id);
    }

    @Operation(summary = "비밀 링크 취소", description = "링크를 취소한다(REVOKED). 기록은 남는다. 이미 취소한 링크도 204다.")
    @ApiResponse(responseCode = "204", description = "취소함")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·삭제된 분석·남의 분석 (ANALYSIS_404), 이 분석의 링크가 아님 (ANALYSIS_013)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/api/analyses/{id:\\d+}/share-links/{linkId:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long linkId) {
        shareLinkService.revoke(user.id(), id, linkId);
    }

    @Operation(
            summary = "비밀 링크 확인",
            description =
                    "X-Share-Token 헤더의 토큰이 가리키는 분석 id와 만료 시각. 비회원도 부른다. FE /shared 화면이 분석 화면으로 옮길 때"
                            + " 쓴다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "열린 링크")
    @ApiResponse(
            responseCode = "404",
            description = "토큰 없음, 만료·취소된 링크, 볼 수 없는 분석(삭제·주인 탈퇴) (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/share-links/current")
    public ShareLinkCurrentResponse current(
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 원문")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken) {
        return shareLinkService.current(shareToken);
    }
}
