package com.vibenote.concept.selfexplain;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 내 말로 설명하기 (WP-7 AC32·AC33, G10). 본인만 보고 지운다. */
@Tag(name = "개념 카드")
@RestController
public class SelfExplanationController {

    private final SelfExplanationService service;

    public SelfExplanationController(SelfExplanationService service) {
        this.service = service;
    }

    @Operation(
            summary = "내 말로 설명하기 요청",
            description =
                    "카드 개념을 내 말로 쓴 글(앞뒤 공백을 뺀 30~1000자)을 받아 202로 접수하고, 실행기에서 LLM이 맞게 짚은 점·빠진 점·틀린"
                            + " 점과 복습 평가 제안을 만든다. 하루 20회(FAILED 제외, 지운 것 포함).")
    @ApiResponse(responseCode = "202", description = "접수 (PENDING)")
    @ApiResponse(
            responseCode = "400",
            description = "글이 30자 미만·1000자 초과 (COMMON_400, details.text)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없거나 공개되지 않은 카드 (CONCEPT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 설명 피드백 한도 소진 (CONCEPT_004)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "AI 기능 일시 중지·서비스 하루 상한 (LLM_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/concepts/{id:\\d+}/self-explanations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SelfExplanationAcceptedResponse requestSelfExplanation(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @RequestBody SelfExplanationRequest request) {
        return service.request(user.id(), id, request);
    }

    @Operation(summary = "그 카드의 내 설명 목록", description = "지운 것 빼고 최근 요청 순 5개.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없거나 공개되지 않은 카드 (CONCEPT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/concepts/{id:\\d+}/self-explanations")
    public SelfExplanationListResponse listSelfExplanations(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return service.list(user.id(), id);
    }

    @Operation(summary = "내 설명 보기", description = "본인 것만. 처리 중(PENDING)이면 화면이 2초마다 다시 부른다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없음·남의 것·지운 것 (CONCEPT_006)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/self-explanations/{id:\\d+}")
    public SelfExplanationResponse getSelfExplanation(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return service.get(user.id(), id);
    }

    @Operation(summary = "내 설명 지우기", description = "글과 결과를 지운다. 오늘 하루 한도에는 그대로 센다.")
    @ApiResponse(responseCode = "204", description = "지움")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없음·남의 것·이미 지움 (CONCEPT_006)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/api/self-explanations/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSelfExplanation(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        service.delete(user.id(), id);
    }
}
