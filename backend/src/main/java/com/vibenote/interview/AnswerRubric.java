package com.vibenote.interview;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 답변 항목 점수 (FR-1e AC56, {@code interview_answers.rubric}). 항목은 0~5, 합계는 들어간 항목만 100점으로 환산한다. 근거 일치는
 * 코드가 계산하고(SUPPORTED 1·NOT_FOUND 0.5·CONTRADICTED 0 평균 × 5), 왜·트레이드오프는 LLM, 전달력은 음성 답만 브라우저 측정값으로
 * 코드가 매긴다.
 */
@Schema(name = "InterviewAnswerRubric", description = "답변 항목 점수 (0~5)와 100점 환산 합계")
public record AnswerRubric(
        @Schema(
                        description = "근거 일치 0~5 (소수 첫째 자리). 뽑은 주장이 없으면 null",
                        example = "3.8",
                        nullable = true)
                Double evidence,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "왜 그렇게 했는지 0~5",
                        example = "3")
                int why,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "트레이드오프 0~5",
                        example = "2")
                int tradeoff,
        @Schema(description = "전달력 0~5. 글 답이면 null", example = "4", nullable = true)
                Integer delivery,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "들어간 항목 합계를 100점으로 환산 (반올림). 40 미만이면 막힌 답 (AC64)",
                        example = "60")
                int total,
        @Schema(
                        description = "왜 보탤 점 (200자 이내)",
                        example = "왜 서비스에서 검사했는지 한 문장 보태 보세요.",
                        nullable = true)
                String whyTip,
        @Schema(
                        description = "트레이드오프 보탤 점 (200자 이내)",
                        example = "컨트롤러에서 검사할 때와 비교해 보세요.",
                        nullable = true)
                String tradeoffTip,
        @Schema(
                        description =
                                "자소서 문장과 답이 같은 이야기인지 (FR-1f AC68): SAME 같은 이야기·PARTIAL 일부·DIFFERENT"
                                        + " 다름. 자소서 질문의 답이 아니거나 판단하지 못했으면 null",
                        example = "PARTIAL",
                        nullable = true)
                CoverLetterConsistency consistency) {

    /** 합계가 이 값보다 작으면 막힌 답 (AC64). */
    public static final int STUCK_BELOW = 40;
}
