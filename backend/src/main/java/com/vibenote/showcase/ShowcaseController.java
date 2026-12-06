package com.vibenote.showcase;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.showcase.dto.PublicAnalysisItemResponse;
import com.vibenote.showcase.dto.ShowcaseSearchRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 공개 분석 목록 (WP-13a U8·P14). 프로필 "공개 분석" 절과 쇼케이스 화면이 쓴다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
public class ShowcaseController {

    private final ShowcaseService showcaseService;

    public ShowcaseController(ShowcaseService showcaseService) {
        this.showcaseService = showcaseService;
    }

    @Operation(
            summary = "공개 분석 목록",
            description =
                    "공개로 바꾼 완료(DONE) 분석을 최신순으로 페이지 조회한다. 삭제한 분석과 탈퇴한 회원의 분석, 비밀 링크로만 볼 수 있는"
                            + " 비공개 분석은 나오지 않는다. 비로그인도 쓸 수 있다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "검색어 50자 초과, 페이지 값 오류 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/public-analyses")
    public PageResponse<PublicAnalysisItemResponse> list(
            @Valid @ParameterObject ShowcaseSearchRequest search,
            @Valid @ParameterObject PageQuery page) {
        return showcaseService.search(search, page);
    }
}
