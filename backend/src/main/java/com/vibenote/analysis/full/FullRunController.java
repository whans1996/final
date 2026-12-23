package com.vibenote.analysis.full;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.full.dto.AnalysisMapResponse;
import com.vibenote.analysis.full.dto.FileDigestResponse;
import com.vibenote.analysis.full.dto.FullRunResponse;
import com.vibenote.analysis.full.dto.RoutesResponse;
import com.vibenote.analysis.share.ShareTokens;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 모든 파일 해설 진행·다시 채우기, 지도, 파일 간단 해설 (AX-1). 경로와 Tag는 AnalysisController와 같다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}")
public class FullRunController {

    private final FullRunService service;

    public FullRunController(FullRunService service) {
        this.service = service;
    }

    @Operation(
            summary = "모든 파일 해설 진행",
            description =
                    "분석이 끝난 뒤 뒤에서 모든 코드 파일을 요약하는 작업의 상태·단계별 진행을 준다 (AX-1 AC4). 끈 분석이면 status=OFF."
                            + " 쓴 토큰 수는 주인에게만 준다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/full-run")
    public FullRunResponse get(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return service.get(AnalysisViewer.of(user, shareToken), id);
    }

    @Operation(
            summary = "모든 파일 해설 켜기·빠진 것 다시 채우기",
            description =
                    "주인이 끈 분석을 켜거나 PARTIAL·FAILED로 끝난 해설에서 아직 요약이 없는 것만 다시 채운다 (AX-1 AC5). 202와"
                            + " PENDING 상태를 준다.")
    @ApiResponse(responseCode = "202", description = "접수됨")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석이거나 다른 회원의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "분석이 DONE이 아님 (ANALYSIS_033), 이미 진행 중 (ANALYSIS_034), 빠진 것 없이 끝남"
                            + " (ANALYSIS_039)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "분석 하나를 실행할 수 있는 횟수(10번)를 다 씀 (ANALYSIS_040)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·하루 토큰 예산 소진 (LLM_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/full-run")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public FullRunResponse restart(@AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return service.restart(user.id(), id);
    }

    @Operation(
            summary = "분석 지도 (층 → 모듈 → 파일)",
            description =
                    "파일을 층 묶음(화면·API 입구·서비스·데이터·설정·테스트·기타)과 폴더 모듈로 묶고 AI 한 줄 요약을 붙인다 (AX-1 AC18)."
                            + " 주인이 아니면 선별 파일과 그 파일이 속한 모듈·층만 준다 (AC21). 요약이 아직 없으면 null이다."
                            + " 주인이고 비교할 이전 분석이 있으면 파일·모듈 변화(change·changed)·기준(base)·지워진 파일을 붙이고,"
                            + " changed=true면 바뀐 파일과 그 모듈·층만 준다 (AC32·AC33).")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/map")
    public AnalysisMapResponse map(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @Parameter(description = "true면 기준 분석과 비교해 바뀐(추가·변경) 파일만")
                    @RequestParam(defaultValue = "false")
                    boolean changed,
            @Parameter(
                            description =
                                    "비교할 기준 분석 ID (예전 \"바뀐 부분\" 주소의 base, AC42). 주인만, 같은 프로젝트의 다른"
                                            + " DONE 분석이어야 하고 아니면 기본 기준을 쓴다")
                    @RequestParam(required = false)
                    Long base) {
        return service.map(AnalysisViewer.of(user, shareToken), id, changed, base);
    }

    @Operation(
            summary = "파일 간단 해설",
            description =
                    "AI가 모든 파일에 쓴 역할·요약·태그·근거 줄 (AX-1 AC8). 근거는 실존하는 것만 주고, grounded=false면 이름 일부를"
                            + " 코드에서 찾지 못한 \"추정\"이다. 주인이 아니면 선별 파일만 본다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "볼 수 없는 분석 (ANALYSIS_404), 파일 없음·아직 해설 없음 (ANALYSIS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/files/{fileId:\\d+}/digest")
    public FileDigestResponse digest(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @PathVariable long fileId) {
        return service.digest(AnalysisViewer.of(user, shareToken), id, fileId);
    }

    @Operation(
            summary = "모든 요청 경로",
            description =
                    "찾은 API마다 코드로 이은 단계(FE 호출 → 컨트롤러 → 서비스 → 매퍼 → XML)와 AI가 쓴 단계 문장·근거 줄 (AX-1"
                        + " AC24). 간선이 끊긴 곳에서 멈추고, grounded=false인 단계는 이름 일부를 코드에서 찾지 못한 \"추정\"이다."
                        + " 주인이 아니면 단계 파일이 모두 선별 파일인 경로만 준다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/routes")
    public RoutesResponse routes(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return service.routes(AnalysisViewer.of(user, shareToken), id);
    }
}
