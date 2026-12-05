package com.vibenote.analysis.level.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 설명 문단 고치기·메모 (WP-6 I3 AC21~AC23). 형식 검사는 주인 확인 뒤에 서비스가 한다 (404가 400보다 먼저, AC23). */
@Schema(description = "설명 문단 고치기·메모. text·memo가 null이면 그것을 지우고 둘 다 null이면 행을 지운다")
public record ExplanationNoteRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "수준",
                        example = "SENIOR",
                        allowableValues = {"BEGINNER", "JUNIOR", "SENIOR"})
                String level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "문단 단위 종류",
                        example = "FILE",
                        allowableValues = {"OVERVIEW", "FILE", "FLOW"})
                String targetType,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "OVERVIEW면 분석 ID, FILE이면 파일 ID, FLOW면 흐름 ID",
                        example = "12")
                Long targetId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "문단 이름: summary, whyThisWay, commonMisconception(FILE),"
                                        + " steps.{i}(FLOW, 0부터)",
                        example = "summary")
                String field,
        @Schema(
                        description = "고친 글 (1~2,000자). null이면 고친 글을 지운다",
                        nullable = true,
                        example = "고친 글")
                String text,
        @Schema(description = "주인만 보는 메모 (1~500자). null이면 메모를 지운다", nullable = true) String memo) {}
