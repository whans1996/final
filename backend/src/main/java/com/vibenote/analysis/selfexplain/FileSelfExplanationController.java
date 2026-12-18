package com.vibenote.analysis.selfexplain;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 파일 단위 내 말로 설명 (AX-1 AC35·AC37~AC39). 분석 주인만. 지우기는 카드 단위 {@code DELETE
 * /api/self-explanations/{id}}.
 */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
public class FileSelfExplanationController {

    private static final String PATH =
            "/api/analyses/{id:\\d+}/files/{fileId:\\d+}/self-explanations";

    private final FileSelfExplanationService service;

    public FileSelfExplanationController(FileSelfExplanationService service) {
        this.service = service;
    }

    @Operation(
            summary = "파일 단위 내 말로 설명 요청",
            description =
                    "파일이 하는 일을 내 말로 쓴 글(앞뒤 공백을 뺀 30~1000자)과 근거 줄(0~5개)을 받아 202로 접수하고, 실행기에서 LLM이"
                        + " 항목마다 판정(CORRECT·PARTIAL·MISSING·WRONG)·한 문장·근거 줄을 만든다. 근거 줄은 파일 안 범위만"
                        + " 남긴다. 하루 한도는 카드 단위와 합쳐 센다(FAILED 제외, 지운 것 포함).")
    @ApiResponse(responseCode = "202", description = "접수 (PENDING)")
    @ApiResponse(
            responseCode = "400",
            description = "글 길이·근거 줄 개수·범위 오류 (COMMON_400, details.text·details.citedLines)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없거나 남의 분석 (ANALYSIS_404), 분석에 없는 파일 (ANALYSIS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 DONE이 아님 (ANALYSIS_033)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 설명 피드백 한도 소진 (CONCEPT_004)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "AI 기능 일시 중지·서비스 하루 상한 (LLM_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping(PATH)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public FileSelfExplanationAcceptedResponse requestFileSelfExplanation(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long fileId,
            @RequestBody FileSelfExplanationRequest request) {
        return service.request(user.id(), id, fileId, request);
    }

    @Operation(
            summary = "파일 단위 내 설명 목록",
            description = "그 파일에 내가 쓴 설명을 지운 것 빼고 최근 순 5개. PENDING이면 화면이 2초마다 다시 부른다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없거나 남의 분석 (ANALYSIS_404), 분석에 없는 파일 (ANALYSIS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping(PATH)
    public FileSelfExplanationListResponse listFileSelfExplanations(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long fileId) {
        return service.list(user.id(), id, fileId);
    }
}
