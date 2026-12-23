package com.vibenote.team.dto;

import com.vibenote.job.dto.TeamJobResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 팀 프로젝트 상세와 레이어별·멤버별·능력단위별 이해도 (T-1a AC7·AC8, K-2b AC3). */
@Schema(description = "팀 프로젝트 상세·이해도")
public record TeamProjectDetailResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "팀 프로젝트 ID",
                        example = "7")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이름",
                        example = "study-mate")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "정규화한 저장소 주소",
                        example = "https://github.com/demo/study-mate")
                String sourceUrl,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "등록 시각",
                        example = "2026-12-03T10:00:00+09:00")
                OffsetDateTime createdAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "지금 멤버 수", example = "3")
                int memberCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기준 분석이 있는 멤버 수",
                        example = "2")
                int analyzedMemberCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "기준 분석 퀴즈를 푼 멤버 수",
                        example = "2")
                int solvedMemberCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "레이어별 이해도 (레이어 순서, 푼 문항이 있는 것만)")
                List<TeamProjectModuleResponse> modules,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "멤버별 (팀장 먼저, 가입 순)")
                List<TeamProjectMemberResponse> members,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "요청한 멤버")
                TeamProjectMeResponse me,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "NCS 능력단위별 이해도 (문항 → 개념 → 연결 능력단위, 정답률 낮은 순, 같으면 문항 많은 순·코드 순,"
                                        + " K-2b)")
                List<TeamProjectNcsUnitResponse> ncsUnits,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "직무별 희망 멤버 수·코드 개념 수 (6개, 코드 개념 많은 순, 같으면 고정 순서. 숨김 멤버 제외, WP-8)")
                List<TeamJobResponse> jobs,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "팀 합계를 숨겼는지 (#454). 보는 사람과 DETAIL 멤버를 뺀 SUMMARY 멤버가 한 명이면 합계로 그 멤버"
                                        + " 값을 역산할 수 있어 레이어(modules)·능력단위(ncsUnits) 합계를 빈 배열로 준다",
                        example = "false")
                boolean totalsHidden) {}
