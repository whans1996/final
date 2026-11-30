package com.vibenote.analysis.version;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 이번 버전에서 바뀐 부분 (P-1b). 경로가 분석 아래라 Tag는 AnalysisController와 같다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}/changes")
public class AnalysisChangesController {

    private final AnalysisChangesService changesService;

    public AnalysisChangesController(AnalysisChangesService changesService) {
        this.changesService = changesService;
    }

    @Operation(
            summary = "이번 버전에서 바뀐 부분",
            description =
                    "내 DONE 분석을 같은 프로젝트·같은 수준의 이전 분석(기준)과 비교한 결과. 새·바뀐 파일, 지워진 경로, 이어받은 설명 수,"
                            + " 이번 버전에서 새로 연결된 개념 카드를 준다. 기준이 없으면 base는 null이고 목록은 비어 있다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석(공개·팀 공유 포함), 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 DONE이 아님 (CHANGES_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public AnalysisChangesResponse getChanges(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return changesService.get(user.id(), id);
    }
}
