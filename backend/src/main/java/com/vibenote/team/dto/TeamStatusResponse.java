package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** 팀 현황 (WP-10 AC1~AC7). 순위표가 아니라 팀이 코드를 얼마나 함께 이해하는지를 보인다. */
@Schema(description = "팀 현황")
public record TeamStatusResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기간 일수 (7·30)",
                        example = "7")
                int days,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기간 시작일 (KST)",
                        example = "2026-12-02")
                LocalDate from,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기간 끝일 = 오늘 (KST)",
                        example = "2026-12-08")
                LocalDate to,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) TeamStatusSummaryResponse summary,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "팀 프로젝트 목록 (등록 최신순)")
                List<TeamProjectRefResponse> projects,
        @Schema(description = "고른 팀 프로젝트 ID. 고르지 않았으면 null", example = "12", nullable = true)
                Long projectId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "멤버 행 (팀장 → 가입 순, 점수 순 정렬 없음)")
                List<TeamMemberStatusResponse> members,
        @Schema(description = "담당 지도. 프로젝트를 고르지 않았으면 null", nullable = true)
                OwnershipMapResponse map,
        @Schema(
                        description =
                                "이번 주를 포함한 최근 4주(KST 월요일 시작, 오래된 순) 팀 퀴즈·복습 수. 숨김 멤버는 빼고, 요약 합계를"
                                        + " 가리는 팀(summary.totalsHidden)이면 null (AU-1 AC50)",
                        nullable = true)
                List<TeamWeekResponse> weekly) {}
