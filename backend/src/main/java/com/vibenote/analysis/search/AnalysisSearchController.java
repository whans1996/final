package com.vibenote.analysis.search;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.share.ShareTokens;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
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
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 분석 안 코드 검색·Markdown 내보내기 (docs/specs/WP-11-qa-search.md K3 AC12·AC13·AC15). 경로가 분석 아래라 Tag는 분석이다.
 */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}")
public class AnalysisSearchController {

    static final int QUERY_MIN = 2;
    static final int QUERY_MAX = 50;
    private static final MediaType MARKDOWN =
            new MediaType("text", "markdown", StandardCharsets.UTF_8);

    private final CodeSearchService searchService;
    private final AnalysisExportService exportService;

    public AnalysisSearchController(
            CodeSearchService searchService, AnalysisExportService exportService) {
        this.searchService = searchService;
        this.exportService = exportService;
    }

    @Operation(
            summary = "분석 안 코드 검색",
            description =
                    "경로나 줄 내용에 검색어가 글자 그대로(대소문자 무시, 정규식 아님) 들어간 곳. 주인은 인덱스 전체(선정 밖 포함), 그 밖(공개"
                            + " 분석·비밀 링크)은 선정 파일만 찾는다. 파일마다 줄 5개·전체 50개까지 (WP-11 K3).")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "검색 성공")
    @ApiResponse(
            responseCode = "400",
            description = "검색어가 2자 미만·50자 초과 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 볼 수 없는 분석, 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 끝나지 않음 (ANALYSIS_031)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/search")
    public CodeSearchResponse search(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @Parameter(description = "검색어 (trim 후 2~50자)", example = "transaction")
                    @RequestParam(name = "q", required = false)
                    String q) {
        String query = q == null ? "" : q.strip();
        if (query.length() < QUERY_MIN || query.length() > QUERY_MAX) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("q", "검색어는 2자 이상 50자 이하로 입력하세요."));
        }
        return searchService.search(AnalysisViewer.of(user, shareToken), id, query);
    }

    @Operation(
            summary = "분석 Markdown 내보내기",
            description =
                    "내 DONE 분석을 Markdown 파일로 준다. 제목·저장소·수준·만든 날, 개요, 선정 파일 설명, 실행 흐름 단계, 연결된 개념 카드"
                            + " 이름 순서 (WP-11 K3).")
    @ApiResponse(
            responseCode = "200",
            description = "Markdown 파일 (Content-Disposition attachment, filename*=UTF-8)",
            content = @Content(mediaType = "text/markdown", schema = @Schema(type = "string")))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석(공개여도), 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 끝나지 않음 (ANALYSIS_031)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/export")
    public ResponseEntity<String> export(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        AnalysisExport export = exportService.export(user.id(), id);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(export.filename(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .contentType(MARKDOWN)
                .body(export.markdown());
    }
}
