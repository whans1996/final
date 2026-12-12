package com.vibenote.analysis.structure;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.share.ShareTokens;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 분석 구조 그래프 (F-21a). 경로와 Tag는 AnalysisController와 같다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}/structure")
public class StructureController {

    private final StructureService structureService;

    public StructureController(StructureService structureService) {
        this.structureService = structureService;
    }

    @Operation(
            summary = "구조 그래프",
            description =
                    "선별 파일 사이의 의존 관계(Java 타입 참조·MyBatis XML·JS import·FE→API 호출)를 코드에서 확정한 것만 간선으로"
                        + " 준다. 확정하지 못한 연결은 사유와 함께 unresolved에 담는다. 요청 때 계산하며 DB에 저장하지 않는다(DONE 분석은"
                        + " 서버 메모리에 캐시). 파일이 없으면 세 배열이 비고, 개요가 없으면 FE→API 판정을 건너뛴다. scope=all이면"
                        + " 주인에게 인덱스 파일 전체(선별 밖은 selected=false)를 주고 노드·간선 상한을 넘으면 자른다 (WP-5"
                        + " AC15).")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "scope가 selected·all이 아님 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "동시 계산 상한이 차서 기다려도 자리가 나지 않음 (ANALYSIS_007)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public AnalysisStructureResponse getStructure(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @Parameter(
                            description =
                                    "범위 (WP-5 AC15). selected(기본)는 선별 파일만, all은 인덱스 파일 전체(주인만. 남의"
                                            + " 분석은 선별 파일만)",
                            schema =
                                    @Schema(
                                            allowableValues = {"selected", "all"},
                                            defaultValue = "selected"))
                    @RequestParam(required = false)
                    String scope) {
        StructureScope parsed = StructureScope.parse(scope);
        if (parsed == null) {
            throw new BusinessException(ErrorCode.COMMON_400);
        }
        return structureService.get(AnalysisViewer.of(user, shareToken), id, parsed);
    }
}
