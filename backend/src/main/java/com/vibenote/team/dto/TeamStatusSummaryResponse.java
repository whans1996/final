package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 팀 현황 요약 (WP-10 AC1). 공개 수준 HIDDEN 멤버(본인 포함)의 값은 합계에서 빠진다. 역산할 수 있으면 합계를 숨긴다 (#454). */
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
                        description =
                                "기간 안에 만든 삭제하지 않은 완료 분석 수. 합계로 SUMMARY 멤버 한 명의 값을 알 수 있으면(#454)"
                                        + " null",
                        example = "1",
                        nullable = true)
                Integer analysisCount,
        @Schema(
                        description =
                                "기간 안 퀴즈 풀이 수 (learning_days). 합계로 SUMMARY 멤버 한 명의 값을 알 수 있으면(#454)"
                                        + " null",
                        example = "9",
                        nullable = true)
                Integer quizCount,
        @Schema(
                        description =
                                "기간 안 복습 수 (learning_days). 합계로 SUMMARY 멤버 한 명의 값을 알 수 있으면(#454)"
                                        + " null",
                        example = "3",
                        nullable = true)
                Integer reviewCount,
        @Schema(
                        description =
                                "기간 안(오늘까지) 날짜의 복습 계획 수. 합계로 SUMMARY 멤버 한 명의 값을 알 수 있으면(#454) null",
                        example = "5",
                        nullable = true)
                Integer reviewDue,
        @Schema(
                        description = "그 가운데 완료한 수. 합계로 SUMMARY 멤버 한 명의 값을 알 수 있으면(#454) null",
                        example = "3",
                        nullable = true)
                Integer reviewDone,
        @Schema(
                        description = "복습 완료율 % (반올림). 복습 계획이 없거나 합계를 숨기면(#454) null",
                        example = "60",
                        nullable = true)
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
                int achievedChallengeCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "합계를 숨겼는지 (#454). 보는 사람과 DETAIL 멤버를 뺀 SUMMARY 멤버가 한 명이면 합계에서 그 멤버"
                                        + " 값을 역산할 수 있어 분석·퀴즈·복습 합계와 완료율을 null로 준다",
                        example = "false")
                boolean totalsHidden) {}
