package com.vibenote.analysis.journey;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.share.ShareTokens;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** UX-7 AC49~AC51 분석 학습 길(읽기·정리·풀기·말하기) 진행. 볼 수 있는 분석이면 누구나, 진행은 요청한 회원 기준이다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
public class JourneyController {

    private static final String PATH = "/api/analyses/{id:\\d+}/journey";

    private final JourneyService service;

    private static final String SHARE_TOKEN_DESC =
            "비밀 링크 토큰. 비밀 링크로 연 남의 비공개 분석이면 함께 보내 그 회원의 진행으로 보고 남긴다";

    public JourneyController(JourneyService service) {
        this.service = service;
    }

    @Operation(
            summary = "학습 길 진행",
            description =
                    "읽기(지도 투어·읽는 순서 파일), 정리(이 분석 개념 카드 읽기), 풀기(퀴즈), 말하기(면접 질문 답, 분석 주인만)의"
                            + " 진행과 다음 할 일 하나. 남의 공개·공유 분석은 요청한 회원의 진행이다.")
    @ApiResponse(responseCode = "200", description = "진행")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없거나 볼 수 없는 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping(PATH)
    public JourneyResponse getJourney(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = SHARE_TOKEN_DESC)
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return service.get(AnalysisViewer.of(user, shareToken), id);
    }

    @Operation(summary = "지도 투어 완료", description = "코드 지도 따라 읽기를 끝냈다고 남긴다. 여러 번 불러도 처음 시각을 둔다.")
    @ApiResponse(responseCode = "200", description = "바뀐 진행")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없거나 볼 수 없는 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping(PATH + "/tour")
    public JourneyResponse completeTour(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = SHARE_TOKEN_DESC)
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return service.markTour(AnalysisViewer.of(user, shareToken), id);
    }

    @Operation(summary = "파일 읽음 표시", description = "read=true면 읽음, false면 취소. 여러 번 불러도 결과가 같다.")
    @ApiResponse(responseCode = "200", description = "바뀐 진행")
    @ApiResponse(
            responseCode = "400",
            description = "read 없음 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없거나 볼 수 없는 분석 (ANALYSIS_404), 볼 수 없는 파일 (ANALYSIS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping(PATH + "/files/{fileId:\\d+}")
    public JourneyResponse markFileRead(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = SHARE_TOKEN_DESC)
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @PathVariable long fileId,
            @Valid @RequestBody JourneyFileRequest request) {
        return service.markFile(AnalysisViewer.of(user, shareToken), id, fileId, request.read());
    }
}
