package com.vibenote.quiz.report.dto;

import com.vibenote.quiz.report.QuizReport;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** 저장한 퀴즈 문항 신고 (UC-2 R1). */
@Schema(description = "퀴즈 문항 신고")
public record QuizReportResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "문항 ID", example = "412")
                long questionId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "사유",
                        allowableValues = {"WRONG_ANSWER", "AMBIGUOUS", "NOT_IN_CODE", "OTHER"},
                        example = "WRONG_ANSWER")
                String reason,
        @Schema(nullable = true, description = "설명", example = "ResponseEntity.ok()를 반환합니다.")
                String comment,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "상태 (OPEN = 처리 전)",
                        allowableValues = {"OPEN", "ACCEPTED", "REJECTED"},
                        example = "OPEN")
                String status,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "신고(마지막으로 고친) 시각",
                        example = "2026-12-15T10:21:00")
                LocalDateTime reportedAt) {

    public static QuizReportResponse from(QuizReport r) {
        return new QuizReportResponse(
                r.questionId(), r.reason().name(), r.comment(), r.status().name(), r.updatedAt());
    }
}
