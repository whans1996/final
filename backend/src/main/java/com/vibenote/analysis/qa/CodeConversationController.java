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
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 코드 질문 대화 목록·조회·삭제 (docs/specs/WP-15-spring-ai-chat.md AC13·AC14). 경로가 분석 아래라 Tag는 분석이다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}/conversations")
public class CodeConversationController {

    private final CodeQuestionService service;

    public CodeConversationController(CodeQuestionService service) {
        this.service = service;
    }

    @Operation(
            summary = "내 코드 질문 대화 목록",
            description =
                    "그 분석에서 내가 한 대화만 마지막 질문 최신순으로 준다. 제목은 첫 질문, turns는 답을 받은 턴 수. 답을 받은 턴이 없는 대화는"
                            + " 빠진다 (WP-15 AC13).")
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
    public PageResponse<CodeConversationSummary> list(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @Valid @ParameterObject PageQuery query) {
        return service.conversations(AnalysisViewer.of(user, shareToken), id, query);
    }

    @Operation(
            summary = "코드 질문 대화 하나",
            description = "내 대화의 답을 받은 턴을 오래된 순으로 준다 (최대 10개, WP-15 AC14).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "비회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "볼 수 없는 분석, 없는·남의 대화 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{conversationId:\\d+}")
    public List<CodeQuestionResponse> get(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @PathVariable long conversationId) {
        return service.conversation(AnalysisViewer.of(user, shareToken), id, conversationId);
    }

    @Operation(
            summary = "코드 질문 대화 삭제",
            description =
                    "내 대화의 질문을 모두 지운다 (답을 못 만든 턴 포함). 오늘 쓴 질문 횟수는 돌아오지 않는다. 답을 기다리는 질문이 있으면 409"
                            + " (WP-15 AC14).")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "삭제")
    @ApiResponse(
            responseCode = "409",
            description = "그 대화에 답을 기다리는 질문이 있음 (QA_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "비회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "볼 수 없는 분석, 없는·남의 대화 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/{conversationId:\\d+}")
    public void delete(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @PathVariable long conversationId) {
        service.deleteConversation(AnalysisViewer.of(user, shareToken), id, conversationId);
    }
}
