package com.vibenote.analysis.qa;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.share.ShareTokens;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 분석에 묻는 코드 Q&A (docs/specs/WP-11-qa-search.md K2 AC18~AC29). 경로가 분석 아래라 Tag는 분석이다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}/questions")
public class CodeQuestionController {

    private final CodeQuestionService service;

    public CodeQuestionController(CodeQuestionService service) {
        this.service = service;
    }

    @Operation(
            summary = "코드 질문하기",
            description =
                    "DONE 분석의 코드에 대해 묻고 파일:줄 출처가 붙은 답을 받는다. 주인은 인덱스 전체(선정 밖 포함), 주인이 아닌 회원(공개 분석·비밀"
                        + " 링크)은 선정 파일만 근거로 쓴다. 근거가 없으면 found=false와 안내 문구. 하루 20회(LLM 실패 제외, WP-11"
                        + " K2). conversationId를 주면 그 대화의 다음 턴으로 이어 묻고 직전 3턴을 기억한다 (WP-15, Spring"
                        + " AI ChatClient·RAG).")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiResponse(responseCode = "201", description = "답 저장")
    @ApiResponse(
            responseCode = "400",
            description =
                    "질문 빈 값·500자 초과, 줄 범위 잘못, presetKey가 entry·storage·errors 밖, 대화에 답을 받은 턴이 10개"
                            + " (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "비회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description =
                    "없는 분석·지운 분석·볼 수 없는 분석, 볼 수 없는 fileId, 없는·남의·다른 분석의 대화나 답을 받은 턴이 없는 대화"
                            + " (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 끝나지 않음 (ANALYSIS_031), 같은 대화에 답을 기다리는 질문 (QA_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 코드 질문 한도 소진 (QA_429)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "502",
            description = "LLM 실패. 질문은 FAILED로 남고 한도에 세지 않는다 (QA_502)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "AI 기능 비상 정지·서비스 하루 상한 (LLM_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    public CodeQuestionResponse ask(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 선정 파일 안에서 묻는다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @RequestBody AskQuestionRequest request) {
        return service.ask(AnalysisViewer.of(user, shareToken), id, request);
    }

    @Operation(
            summary = "내 코드 질문 목록",
            description = "그 분석에 내가 한 질문만 최신순으로 준다 (답을 만든 것만, WP-11 AC29).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "비회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·지운 분석·볼 수 없는 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public PageResponse<CodeQuestionResponse> list(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @Valid @ParameterObject PageQuery query) {
        return service.list(AnalysisViewer.of(user, shareToken), id, query);
    }
}
