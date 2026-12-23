package com.vibenote.analysis.level.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** "틀렸어요" 신고 (WP-6 C5 AC18). 형식 검사는 볼 수 있는 분석인지 확인한 뒤 서비스가 한다 (AC19). */
@Schema(description = "설명 문단 신고")
public record ExplanationReportRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "수준",
                        example = "SENIOR",
                        allowableValues = {"BEGINNER", "JUNIOR", "SENIOR"})
                String level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "문단 단위 종류",
                        example = "FLOW",
                        allowableValues = {"OVERVIEW", "FILE", "FLOW"})
                String targetType,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "OVERVIEW면 분석 ID, FILE이면 파일 ID, FLOW면 흐름 ID",
                        example = "3")
                Long targetId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "문단 이름: summary, whyThisWay, commonMisconception(FILE),"
                                        + " steps.{i}(FLOW, 0부터)",
                        example = "steps.1")
                String field,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이유: 코드와 달라요 · 이해가 안 돼요 · 수준이 안 맞아요",
                        example = "LEVEL_MISMATCH",
                        allowableValues = {"CODE_MISMATCH", "HARD_TO_UNDERSTAND", "LEVEL_MISMATCH"})
                String reason) {}
