package com.vibenote.concept.selfexplain;

import com.vibenote.reviewplan.ReviewGrade;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 설명 피드백 결과 ({@code self_explanations.result} JSON, spec 6절 스키마). 평가는 사람이 누르고 이 값은 제안이다. */
@Schema(description = "설명 피드백 결과")
public record SelfExplanationResult(
        @Schema(description = "내 글이 맞게 짚은 점 (0~5개)", example = "[\"서버가 상태를 저장하지 않는다\"]")
                List<String> covered,
        @Schema(description = "빠진 핵심 (0~5개)", example = "[\"서명 검증\"]") List<String> missing,
        @Schema(description = "틀린 설명 (0~5개)", example = "[]") List<String> incorrect,
        @Schema(description = "제안하는 복습 평가 (강조만 하고 누르지 않는다)", example = "HARD")
                ReviewGrade suggestedGrade,
        @Schema(description = "한두 문장 피드백 (200자 이하)", example = "서명을 어떻게 확인하는지도 써 보세요.")
                String feedback) {}
