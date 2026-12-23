package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.flow.unit.dto.FlowSelfExplanationAcceptedResponse;
import com.vibenote.analysis.flow.unit.dto.FlowSelfExplanationListResponse;
import com.vibenote.analysis.flow.unit.dto.FlowSelfExplanationRequest;
import com.vibenote.analysis.flow.unit.dto.FlowUnitCustomRequest;
import com.vibenote.analysis.flow.unit.dto.FlowUnitCustomResponse;
import com.vibenote.analysis.flow.unit.dto.FlowUnitDetailResponse;
import com.vibenote.analysis.flow.unit.dto.FlowUnitListResponse;
import com.vibenote.analysis.flow.unit.dto.FlowUnitReadRequest;
import com.vibenote.analysis.flow.unit.dto.FlowUnitReadResponse;
import com.vibenote.analysis.flow.unit.dto.FlowUnitStartResponse;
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
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 흐름 단원 (UX-8a 3절). 경로와 Tag는 AnalysisController와 같다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}/flow-units")
public class FlowUnitController {

    private final FlowUnitService service;
    private final FlowUnitCustomService customService;

    public FlowUnitController(FlowUnitService service, FlowUnitCustomService customService) {
        this.service = service;
        this.customService = customService;
    }

    @Operation(
            summary = "흐름 단원 목록",
            description =
                    "분석에서 코드가 고른 핵심 요청 흐름 3~5개와 내 진행 (UX-8a AC9·AC13). ui=CLASSIC이면 화면 스위치가 꺼진 것이다."
                        + " 전체 실행을 끈 분석은 status=OFF. 비주인은 단계 파일이 모두 선별 파일인 흐름만(공식 샘플의 대표 흐름은 모두),"
                        + " 비회원은 진행이 모두 false·0이다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public FlowUnitListResponse list(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return service.list(AnalysisViewer.of(user, shareToken), id);
    }

    @Operation(
            summary = "흐름 단원 만들기",
            description =
                    "요청 경로(ROUTE)가 끝났는데 흐름이 없거나 일부만 만든 분석에서 흐름 단원 단계만 다시 돌린다 (UX-8a AC10). 202와"
                            + " PENDING을 준다.")
    @ApiResponse(responseCode = "202", description = "접수됨")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석이거나 다른 회원의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "분석이 DONE이 아님 (ANALYSIS_033), 전체 실행이 진행 중 (ANALYSIS_034), 흐름이 이미 DONE"
                            + " (ANALYSIS_035), 요청 경로가 아직 없음 (ANALYSIS_036)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "분석 하나를 실행할 수 있는 횟수(10번)를 다 씀 (ANALYSIS_040)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·하루 토큰 예산 소진 (LLM_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public FlowUnitStartResponse start(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        service.start(user.id(), id);
        return new FlowUnitStartResponse("PENDING");
    }

    @Operation(
            summary = "선택 단원 만들기",
            description =
                    "지도에서 고른 파일 1~5개(fileIds) 또는 모듈 경로(modulePath, 그 아래 파일 최대 5개)로 \"내가 고른 코드\" 단원을"
                        + " 만든다 (FR-1d AC46). 202와 unitId·PENDING을 주고 뒤에서 만든다. 다 만들면 source=CUSTOM"
                        + " 단원이 흐름 단원 목록에 붙고 ROUTE 단원과 같은 4단계(읽기 → 확인 3문항 → 내 말로 → 면접 질문)를 쓴다. 화면은"
                        + " 상세 GET을 2초마다 불러 status가 DONE·FAILED가 될 때까지 기다린다. 하루 3개(KST, 실패 제외)까지다"
                        + " (AC47).")
    @ApiResponse(responseCode = "202", description = "접수됨")
    @ApiResponse(
            responseCode = "400",
            description =
                    "고른 파일이 0개·6개 이상, fileIds·modulePath 둘 다 없거나 둘 다 있음, 모듈 경로 아래 파일 없음"
                            + " (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석이거나 다른 회원의 분석 (ANALYSIS_404), 그 분석의 파일이 아님 (ANALYSIS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 DONE이 아니거나 전체 실행(모든 파일 해설)을 끈 분석 (ANALYSIS_033)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 선택 단원 3개를 모두 만듦 (ANALYSIS_038)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·하루 토큰 예산 소진 (LLM_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/custom")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public FlowUnitCustomResponse createCustom(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @RequestBody(required = false) FlowUnitCustomRequest request) {
        return customService.create(user.id(), id, request);
    }

    @Operation(
            summary = "흐름 단원 상세",
            description =
                    "단계(파일·줄·문장·왜), 확인 문항(정답 없이, 내 마지막 결과), 면접 질문(내 마지막 등급), 내 마지막 내 말로 설명과 진행"
                            + " (UX-8a AC11). 비주인은 문항·질문·설명이 available=false다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "볼 수 없는 분석 (ANALYSIS_404), 없는·볼 수 없는 흐름 (ANALYSIS_037)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{unitId:\\d+}")
    public FlowUnitDetailResponse detail(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @PathVariable long unitId) {
        return service.detail(AnalysisViewer.of(user, shareToken), id, unitId);
    }

    @Operation(
            summary = "흐름 따라 읽음 표시",
            description = "본인 기준 따라 읽음을 남기거나(true) 지운다(false) (UX-8a AC12). 멱등이다.")
    @ApiResponse(responseCode = "200", description = "표시함")
    @ApiResponse(
            responseCode = "400",
            description = "read 없음 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description =
                    "볼 수 없는 분석 (ANALYSIS_404), 없는·볼 수 없는 흐름·만드는 중이거나 실패한 선택 단원 (ANALYSIS_037)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/{unitId:\\d+}/read")
    public FlowUnitReadResponse read(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(in = ParameterIn.HEADER, description = "비밀 링크 토큰 (WP-1 P11)")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @PathVariable long unitId,
            @Valid @RequestBody FlowUnitReadRequest request) {
        return new FlowUnitReadResponse(
                service.markRead(AnalysisViewer.of(user, shareToken), id, unitId, request.read()));
    }

    @Operation(
            summary = "흐름 내 말로 설명 요청",
            description =
                    "흐름을 내 말로 쓴 글(30~1,000자)을 흐름 단계 코드로 첨삭한다 (UX-8a AC15). 202 PENDING을 주고 뒤에서"
                        + " 처리한다. 통과 = WRONG 0·MISSING 1 이하·CORRECT 2 이상. 하루 한도는 카드·파일 단위와 합산이다.")
    @ApiResponse(responseCode = "202", description = "접수됨")
    @ApiResponse(
            responseCode = "400",
            description = "글 길이 위반 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·다른 회원의 분석 (ANALYSIS_404), 없는 흐름 (ANALYSIS_037)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 DONE이 아니거나 전체 실행을 껐거나 확인 문항을 담을 퀴즈가 없음 (ANALYSIS_033)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "내 말로 설명 하루 한도 (CONCEPT_004, 카드·파일·흐름 합산)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·하루 토큰 예산 소진 (LLM_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{unitId:\\d+}/self-explanations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public FlowSelfExplanationAcceptedResponse explain(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long unitId,
            @RequestBody FlowSelfExplanationRequest request) {
        return service.requestExplanation(
                user.id(), id, unitId, request == null ? null : request.text());
    }

    @Operation(
            summary = "흐름 내 말로 설명 목록",
            description = "그 흐름의 내 설명, 지운 것 빼고 최근 순 5개 (UX-8a 3.7절). PENDING이면 화면이 2초마다 다시 부른다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·다른 회원의 분석 (ANALYSIS_404), 없는 흐름 (ANALYSIS_037)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{unitId:\\d+}/self-explanations")
    public FlowSelfExplanationListResponse explanations(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long unitId) {
        return service.explanations(user.id(), id, unitId);
    }
}
