package com.vibenote.interview;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 답변의 기술 주장 하나와 코드 대조 결과 (FR-1e AC53~AC55, {@code interview_answers.claims} 항목). 근거 위치는 {@code
 * SUPPORTED}이고 줄 범위가 찾은 조각 안일 때만 있다 (AC55, 코드가 판정).
 */
@Schema(name = "InterviewAnswerClaim", description = "답변 주장과 코드 대조 판정")
public record AnswerClaim(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "답변에서 뽑은 주장",
                        example = "TodoService가 저장 전에 제목을 검사합니다.")
                String text,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "SUPPORTED 근거 있음 · NOT_FOUND 코드에서 못 찾음 · CONTRADICTED 코드와 다를 수 있음",
                        example = "SUPPORTED")
                ClaimVerdict verdict,
        @Schema(description = "근거 코드 위치. SUPPORTED가 아니면 null", nullable = true)
                InterviewEvidence evidence,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "판정 이유 (300자 이내)",
                        example = "create()가 제목이 비면 예외를 던져요.")
                String reason) {}
