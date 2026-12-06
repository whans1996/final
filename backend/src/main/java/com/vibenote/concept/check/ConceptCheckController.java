package com.vibenote.concept.check;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.concept.ConceptApiDocs;
import com.vibenote.concept.check.dto.ConceptCheckResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** 카드 확인 문항 (WP-13a G6). 비로그인도 쓸 수 있다. */
@Tag(name = ConceptApiDocs.TAG, description = ConceptApiDocs.TAG_DESCRIPTION)
@RestController
public class ConceptCheckController {

    private final ConceptCheckService checkService;

    public ConceptCheckController(ConceptCheckService checkService) {
        this.checkService = checkService;
    }

    @Operation(
            summary = "카드 확인 문항",
            description =
                    "카드 요약으로 만든 4지선다. 보기는 같은 분류 공개 카드 요약(모자라면 다른 분류)이고 각 보기 글의 카드 이름은 ○○로"
                            + " 가린다. 같은 날 같은 카드는 같은 문항이다. LLM을 부르지 않고 아무것도 저장하지 않는다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 카드이거나 공개되지 않은 카드 (CONCEPT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/concepts/{conceptId}/check")
    public ConceptCheckResponse get(
            @Parameter(description = "카드 ID", example = "57") @PathVariable long conceptId) {
        return checkService.get(conceptId);
    }
}
