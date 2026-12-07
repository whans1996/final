package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 팀 현황 요약 (WP-10 AC1). 공개 수준 HIDDEN 멤버(본인 포함)의 값은 합계에서 빠진다. */
@Schema(description = "팀 현황 요약 (기간 안 합계, 숨김 멤버 제외)")
public record TeamStatusSummaryResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "지금 멤버 수", example = "4")
                int memberCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "합계에 들어간 멤버 수 (공개 수준 HIDDEN 제외)",
                        example = "3")
                int countedMemberCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기간 안에 만든 삭제하지 않은 완료 분석 수",
                        example = "1")
                int analysisCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기간 안 퀴즈 풀이 수 (learning_days)",
                        example = "9")
                int quizCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기간 안 복습 수 (learning_days)",
                        example = "3")
                int reviewCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기간 안(오늘까지) 날짜의 복습 계획 수",
                        example = "5")
                int reviewDue,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그 가운데 완료한 수",
                        example = "3")
                int reviewDone,
        @Schema(description = "복습 완료율 % (반올림). 복습 계획이 없으면 null", example = "60", nullable = true)
                Integer reviewDoneRate,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "진행 중 팀 목표 수",
                        example = "2")
                int ongoingChallengeCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "진행 중 팀 목표 가운데 지금 달성한 수",
                        example = "1")
                int achievedChallengeCount) {}
