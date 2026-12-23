package com.vibenote.analysis.sample;

import com.vibenote.analysis.sample.dto.SampleQuizResponse;
import com.vibenote.analysis.sample.dto.SampleResponse;
import com.vibenote.common.exception.ErrorResponse;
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

@Tag(name = "샘플 체험", description = "비회원이 가입 전에 미리 만든 분석으로 설명 → 개념 카드 → 퀴즈를 체험한다 (WP-4 B3·P1)")
@RestController
@RequestMapping("/api/samples")
public class SampleController {

    private final SampleService sampleService;

    public SampleController(SampleService sampleService) {
        this.sampleService = sampleService;
    }

    @Operation(
            summary = "샘플 목록",
            description =
                    "설정 app.samples.analysis-ids(SAMPLE_ANALYSIS_IDS)의 분석 중 공개·완료·미삭제·주인 활동 중인 것을"
                            + " 설정 순서로 준다. 설정이 비었으면 빈 배열. 비회원·회원 모두 같다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @GetMapping
    public List<SampleResponse> list() {
        return sampleService.list();
    }

    @Operation(
            summary = "샘플 퀴즈",
            description =
                    "샘플 분석의 퀴즈를 정답·해설과 함께 준다 (화면에서 채점, 서버에 아무것도 저장하지 않음). 일반 공개 분석의 퀴즈는 이 API로 받을 수"
                            + " 없다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "샘플 목록에 없음, 비공개·미완료·삭제·주인 탈퇴, 퀴즈 READY 아님 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{analysisId:\\d+}/quiz")
    public SampleQuizResponse quiz(
            @PathVariable long analysisId,
            @Parameter(
                            description = "흐름 단원 ID. 주면 그 흐름의 확인 문항을 주고, 보여 줄 것이 없으면 분석 전체 문항을 준다",
                            example = "1")
                    @RequestParam(required = false)
                    Long unitId) {
        return sampleService.quiz(analysisId, unitId);
    }
}
