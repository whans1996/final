package com.vibenote.analysis.level;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.level.dto.ExplanationsResponse;
import com.vibenote.analysis.level.dto.LevelRequest;
import com.vibenote.analysis.level.dto.LevelRunResponse;
import com.vibenote.analysis.level.dto.LevelsResponse;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 수준 전환 (WP-6 F3): 다른 수준 설명 요청·취소, 수준 상태, 수준별 설명. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}")
public class AnalysisLevelController {

    private static final String SHARE_TOKEN_DOC =
            "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다";

    private final LevelRunService levelRunService;
    private final LevelExplanationService explanationService;

    AnalysisLevelController(
            LevelRunService levelRunService, LevelExplanationService explanationService) {
        this.levelRunService = levelRunService;
        this.explanationService = explanationService;
    }

    @Operation(
            summary = "다른 수준 설명 요청 (수준 전환)",
            description =
                    "내 DONE 분석의 개요·파일·흐름 설명을 다른 수준으로 백그라운드에서 만든다. 개요 → focusFileId 파일 → 나머지 파일 → 흐름"
                        + " 순으로 만들고 단위마다 바로 저장한다. 오늘 분석 한도를 1회 쓰고, 만든 단위가 0으로 끝나면(실패·취소) 한도에서 빠진다."
                        + " FAILED·CANCELED 수준이나 끝난 뒤 단위가 늘어 빠진 단위가 있는 DONE 수준을 다시 요청하면 빠진 단위만 만든다"
                        + " (#465).")
    @ApiResponse(responseCode = "202", description = "접수됨 (status PENDING)")
    @ApiResponse(
            responseCode = "400",
            description = "level 값이 틀림, focusFileId가 이 분석의 설명 있는 파일이 아님 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·삭제된 분석·남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "분석이 DONE이 아님 (ANALYSIS_014), 원래 수준이거나 만드는 중이거나 빠진 단위가 없는 DONE (ANALYSIS_015),"
                            + " 다른 수준이 진행 중 (ANALYSIS_016)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 분석 한도를 다 씀 (ANALYSIS_429)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/levels/{level}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public LevelRunResponse requestLevel(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Parameter(description = "만들 수준", example = "SENIOR")
                    @Schema(allowableValues = {"BEGINNER", "JUNIOR", "SENIOR"})
                    @PathVariable
                    String level,
            @RequestBody(required = false) LevelRequest request) {
        return levelRunService.request(
                user.id(), id, level, request == null ? null : request.focusFileId());
    }

    @Operation(
            summary = "수준 설명 작업 취소",
            description = "PENDING·RUNNING 작업을 CANCELED로 바꾼다. 이미 만든 단위는 남고, 만든 단위가 0이면 한도에서 빠진다.")
    @ApiResponse(responseCode = "204", description = "취소됨")
    @ApiResponse(
            responseCode = "400",
            description = "level 값이 틀림 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·삭제된 분석·남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "취소할 작업이 없음 (ANALYSIS_017)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/levels/{level}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelLevel(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Parameter(description = "취소할 수준", example = "SENIOR")
                    @Schema(allowableValues = {"BEGINNER", "JUNIOR", "SENIOR"})
                    @PathVariable
                    String level) {
        levelRunService.cancel(user.id(), id, level);
    }

    @Operation(
            summary = "분석의 수준별 설명 상태",
            description =
                    "수준 3개(BEGINNER → JUNIOR → SENIOR)의 상태. 원래 수준은 ORIGINAL, 작업이 없으면 NONE."
                            + " canRequest는 주인이고 분석이 DONE이며 오늘 분석 한도가 남았을 때만 true다. 분석 상세를 볼 수 있는"
                            + " 누구나(비회원·비밀 링크 포함) 본다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/levels")
    public LevelsResponse levels(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = SHARE_TOKEN_DOC)
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return levelRunService.levels(AnalysisViewer.of(user, shareToken), id);
    }

    @Operation(
            summary = "한 수준의 설명",
            description =
                    "그 수준에서 만든 개요·파일·흐름 설명만 준다. level을 빼거나 원래 수준이면 분석 때 만든 설명을 같은 모양으로 준다."
                            + " 작업이 없는 수준이면 status NONE과 빈 목록이다. 남·비회원·링크 열람자에게는 선별 파일만 준다."
                            + " 개요의 techStack·apis는 수준과 무관하므로 분석 상세 응답 값을 쓴다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "level 값이 틀림 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/explanations")
    public ExplanationsResponse explanations(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = SHARE_TOKEN_DOC)
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @Parameter(description = "수준. 빼면 원래 수준", example = "SENIOR")
                    @Schema(allowableValues = {"BEGINNER", "JUNIOR", "SENIOR"})
                    @RequestParam(required = false)
                    String level) {
        return explanationService.explanations(AnalysisViewer.of(user, shareToken), id, level);
    }
}
