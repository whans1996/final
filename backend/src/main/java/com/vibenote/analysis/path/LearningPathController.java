package com.vibenote.analysis.path;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 분석별 학습 경로 (UC-8 L2). */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}")
public class LearningPathController {

    private final LearningPathService learningPathService;

    LearningPathController(LearningPathService learningPathService) {
        this.learningPathService = learningPathService;
    }

    @Operation(
            summary = "분석의 학습 경로",
            description =
                    "개념 탭에 보이는 공개 카드와 그 공개 선수 개념(깊이 3, 10장까지, 보는 회원이 학습함인 선수는 뺌)을 선수 관계로 정렬한"
                            + " 학습 순서. 같은 단계는 난이도 → 선수 개념 먼저 → 이름 순이다. 상태는 보는 회원 기준이고 비회원은 모두 TODO."
                            + " 개념 탭과 같은 범위로 볼 수 있다. LLM을 부르지 않는다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/learning-path")
    public LearningPathResponse getLearningPath(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return learningPathService.get(AnalysisViewer.of(user, shareToken), id);
    }
}
