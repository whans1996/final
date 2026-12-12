package com.vibenote.analysis.flow;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.flow.web.FlowWebLayerService;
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
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 실행 흐름 요청·조회 (F-07). 경로와 Tag는 AnalysisController와 같다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}/flows")
public class FlowController {

    private final FlowService flowService;
    private final FlowWebLayerService webLayerService;

    public FlowController(FlowService flowService, FlowWebLayerService webLayerService) {
        this.flowService = flowService;
        this.webLayerService = webLayerService;
    }

    @Operation(
            summary = "실행 흐름 요청",
            description =
                    "개요 apis에서 고른 API(1~3개)의 실행 흐름 생성을 접수하고 바로 202와 이 분석의 흐름 전체를 준다. 생성은 백그라운드에서"
                        + " 진행되며 GET으로 확인한다. 흐름은 (API, 시나리오)마다 하나이고(WP-5 AC23, scenario 생략은"
                        + " NORMAL), 이미 PENDING·DONE이면 다시 만들지 않고 FAILED면 다시 만든다. 분석당 FAILED가 아닌 흐름은"
                        + " 6개까지.")
    @ApiResponse(responseCode = "202", description = "접수됨 (흐름 전체, 방금 요청한 것은 PENDING)")
    @ApiResponse(
            responseCode = "400",
            description =
                    "endpoints 0개·4개 이상·(API, 시나리오) 중복·빈 값 (COMMON_400), 개요에 없는 API"
                            + " (ANALYSIS_002), 6개 초과 (ANALYSIS_003)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 아직 DONE이 아님 (ANALYSIS_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description =
                    "FAILED 흐름의 다시 시도 3회를 모두 씀 (ANALYSIS_019, WP-2) / 오늘 실행 흐름 하루 한도(새 흐름 + 다시 시도)"
                            + " 소진 (ANALYSIS_032, #458). 요청 전체를 거절한다",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description =
                    "비상 스위치·서비스 전체 하루 상한이라 새 흐름·FAILED 흐름 다시 시도를 잠시 받지 않음 (LLM_001, WP-2b·#458). 요청"
                            + " 전체를 거절한다",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public List<FlowResponse> request(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Valid @RequestBody CreateFlowsRequest request) {
        // 웹 바깥 층(W-1)은 접수 트랜잭션이 끝난 뒤 붙인다 (CPU 계산 동안 DB 커넥션을 잡지 않게)
        return webLayerService.attach(
                id, user.id(), flowService.request(user.id(), id, request.endpoints()));
    }

    @Operation(
            summary = "실행 흐름 삭제",
            description =
                    "내 분석의 DONE·FAILED 흐름 하나와 그 흐름의 다른 수준 설명(WP-6)을 지운다 (WP-5 AC27). 지우면 분석당 흐름 상한"
                            + " 칸이 빈다. 만드는 중(PENDING)인 흐름은 지울 수 없다.")
    @ApiResponse(responseCode = "204", description = "삭제됨")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404), 그 분석의 흐름이 아님 (ANALYSIS_028)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "만드는 중(PENDING)인 흐름 (ANALYSIS_027)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/{flowId:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long flowId) {
        flowService.delete(user.id(), id, flowId);
    }

    @Operation(
            summary = "실행 흐름 목록",
            description =
                    "내 분석 또는 공개·완료된 남의 분석의 흐름 전체(id 오름차순). DONE이 아니면 summary·steps는 null. 화면은"
                            + " PENDING이 있으면 3초마다 다시 부른다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공 (흐름이 없으면 빈 배열)")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public List<FlowResponse> list(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return webLayerService.attach(
                id,
                user == null ? null : user.id(),
                flowService.list(AnalysisViewer.of(user, shareToken), id));
    }
}
