package com.vibenote.concept.track;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.concept.ConceptApiDocs;
import com.vibenote.concept.track.dto.ConceptTrackDetailResponse;
import com.vibenote.concept.track.dto.ConceptTrackSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 개념 카드 트랙 목록·상세 (UX-7 AC74). 주제별로 쉬운 순서로 읽을 카드 묶음과 내 진행. */
@Tag(name = ConceptApiDocs.TAG, description = ConceptApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/concept-tracks")
public class ConceptTrackController {

    private final ConceptTrackService trackService;

    public ConceptTrackController(ConceptTrackService trackService) {
        this.trackService = trackService;
    }

    @Operation(
            summary = "개념 카드 트랙 목록",
            description =
                    "트랙(주제별 읽는 순서가 정해진 카드 묶음)을 정해진 순서로 조회한다. 항목마다 공개 카드 수가 있고, 로그인하면 그중"
                            + " 한 번이라도 읽은 카드 수(readCount)를 함께 받는다. 비로그인은 readCount가 0이다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @GetMapping
    public List<ConceptTrackSummaryResponse> listTracks(@AuthenticationPrincipal AuthUser user) {
        return trackService.list(user == null ? null : user.id());
    }

    @Operation(
            summary = "개념 카드 트랙 상세",
            description =
                    "트랙의 공개 카드를 읽는 순서대로 조회한다. 로그인하면 카드마다 읽음 여부와 아직 읽지 않은 첫 카드(nextConceptId)를"
                            + " 받는다. 비로그인은 모두 읽지 않음이고 nextConceptId는 첫 카드다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 트랙 key (CONCEPT_007)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{key}")
    public ConceptTrackDetailResponse trackDetail(
            @Parameter(description = "트랙 key", example = "web-basics") @PathVariable String key,
            @AuthenticationPrincipal AuthUser user) {
        return trackService.get(key, user == null ? null : user.id());
    }
}
