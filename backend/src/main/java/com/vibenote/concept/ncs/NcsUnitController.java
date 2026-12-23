package com.vibenote.concept.ncs;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.concept.ConceptApiDocs;
import com.vibenote.concept.ncs.dto.NcsUnitResponse;
import com.vibenote.concept.ncs.dto.NcsUnitSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** NCS 능력단위 목록·상세 (K-2a AC5·AC6). 개념 카드는 능력단위에 연결된 파생 학습 콘텐츠다. */
@Tag(name = ConceptApiDocs.TAG, description = ConceptApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/ncs-units")
public class NcsUnitController {

    private final NcsUnitService ncsUnitService;

    public NcsUnitController(NcsUnitService ncsUnitService) {
        this.ncsUnitService = ncsUnitService;
    }

    @Operation(
            summary = "NCS 능력단위 목록",
            description =
                    "공공데이터포털 NCS(한국산업인력공단)의 개발 6종 세분류 능력단위를 코드 순(세분류별로 모임)으로 조회한다. 항목마다"
                            + " 연결된 공개 카드 수가 있다. 비로그인도 쓸 수 있다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @GetMapping
    public List<NcsUnitSummaryResponse> list(
            @Parameter(description = "세분류로 거르기 (없으면 전체)", example = "응용SW엔지니어링")
                    @RequestParam(required = false)
                    String subClass) {
        return ncsUnitService.list(subClass);
    }

    @Operation(
            summary = "NCS 능력단위 상세",
            description = "능력단위의 정의·수준·분류 4단계·출처와 연결된 공개 카드 수를 조회한다. 비로그인도 쓸 수 있다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 능력단위 코드 (NCS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{code}")
    public NcsUnitResponse detail(
            @Parameter(description = "NCS 능력단위 코드", example = "2001020211_23v6") @PathVariable
                    String code) {
        return ncsUnitService.get(code);
    }
}
