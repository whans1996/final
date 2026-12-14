package com.vibenote.quiz.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 퀴즈 문항 신고 (UC-2 R1). */
@Schema(description = "퀴즈 문항 신고")
public record QuizReportRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "사유: 정답이 틀림 · 정답이 여럿 · 코드에 없는 내용 · 그 밖",
                        allowableValues = {"WRONG_ANSWER", "AMBIGUOUS", "NOT_IN_CODE", "OTHER"},
                        example = "WRONG_ANSWER")
                @NotNull(message = "reason은 필수입니다.")
                @Pattern(
                        regexp = "WRONG_ANSWER|AMBIGUOUS|NOT_IN_CODE|OTHER",
                        message = "reason은 WRONG_ANSWER·AMBIGUOUS·NOT_IN_CODE·OTHER 중 하나입니다.")
                String reason,
        @Schema(
                        nullable = true,
                        description = "설명 (300자 이내)",
                        example = "ArticlesApi.createArticle은 ResponseEntity.ok()를 반환합니다.")
                @Size(max = 300, message = "comment는 300자 이내여야 합니다.")
                String comment) {}
