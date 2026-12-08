package com.vibenote.analysis.structure;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.flow.FileSymbols;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** 코드 지도 메서드 단계의 파일 선언 목록 (WP-5 AC16). 경로와 Tag는 AnalysisController와 같다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
public class FileSymbolController {

    private final AnalysisService analysisService;

    public FileSymbolController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @Operation(
            summary = "파일 메서드 목록",
            description =
                    "파일의 함수·메서드 선언과 줄 범위 (코드 지도 메서드 단계). Java는 메서드·생성자, JS·TS·Vue <script>는 함수"
                        + " 선언·화살표 함수·클래스 메서드, 그 밖은 빈 배열. 줄 순서로 최대 200개. 권한은 파일 하나 조회와 같다 (선별 밖 파일은"
                        + " 주인만).")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description =
                    "없는 분석·삭제된 분석·볼 수 없는 남의 분석 (ANALYSIS_404), 그 분석의 파일이 아님·남에게 선별 밖 파일"
                            + " (ANALYSIS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/analyses/{id:\\d+}/files/{fileId:\\d+}/symbols")
    public FileSymbolsResponse symbols(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @PathVariable long fileId) {
        AnalysisFile file =
                analysisService.findViewableFile(AnalysisViewer.of(user, shareToken), id, fileId);
        return new FileSymbolsResponse(FileSymbols.list(file.getContent(), file.getPath()));
    }
}
