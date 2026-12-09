package com.vibenote.analysis.version;

import com.vibenote.analysis.AnalysisApiDocs;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 이번 버전에서 바뀐 부분 (P-1b). 경로가 분석 아래라 Tag는 AnalysisController와 같다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}/changes")
public class AnalysisChangesController {

    private final AnalysisChangesService changesService;

    public AnalysisChangesController(AnalysisChangesService changesService) {
        this.changesService = changesService;
    }

    @Operation(
            summary = "이번 버전에서 바뀐 부분",
            description =
                    "내 DONE 분석을 같은 프로젝트·같은 수준의 이전 분석(기준)과 비교한 결과. 새·바뀐 파일, 지워진 경로, 이어받은 설명 수, 이번"
                        + " 버전에서 새로 연결된 개념 카드를 준다. 기준이 없으면 base는 null이고 목록은 비어 있다. base로 bases 중 다른"
                        + " 이전 분석을 고르면 그 분석과 파일 해시로 비교한다(설명 수는 0, WP-11 AC16).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "base가 고를 수 있는 이전 분석이 아님 (CHANGES_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석(공개·팀 공유 포함), 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 DONE이 아님 (CHANGES_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public AnalysisChangesResponse getChanges(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Parameter(description = "비교할 이전 분석 ID (bases 중 하나). 없으면 분석할 때 정한 기준", example = "31")
                    @RequestParam(required = false)
                    Long base) {
        return changesService.get(user.id(), id, base);
    }

    @Operation(
            summary = "바뀐 파일 줄 차이",
            description =
                    "이 분석과 기준(base 또는 분석할 때 정한 기준) 분석의 같은 경로 파일을 줄 단위로 비교한다. 앞뒤 3줄 문맥, 한쪽이 2,000줄을"
                            + " 넘으면 앞 2,000줄만 비교한다 (WP-11 AC17).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "기준이 없거나 고를 수 없는 base, path 없음 (CHANGES_400·COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·남의 분석·삭제된 분석, 어느 쪽에도 없는 경로 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 DONE이 아님 (CHANGES_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/diff")
    public FileDiffResponse getDiff(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Parameter(
                            description = "파일 경로",
                            example = "src/main/java/com/shop/order/OrderService.java")
                    @RequestParam
                    String path,
            @Parameter(description = "비교할 이전 분석 ID. 없으면 분석할 때 정한 기준", example = "31")
                    @RequestParam(required = false)
                    Long base) {
        return changesService.diff(user.id(), id, path, base);
    }
}
