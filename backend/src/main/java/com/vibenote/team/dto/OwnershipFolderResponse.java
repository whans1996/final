package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 담당 지도의 폴더 하나 (WP-10 AC4·AC9). */
@Schema(description = "담당 지도 폴더")
public record OwnershipFolderResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "폴더 경로",
                        example = "backend/team")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 폴더를 담당으로 고른 멤버 (팀장 → 가입 순)")
                List<TeamMemberRefResponse> owners,
        @Schema(
                        description =
                                "이 폴더를 이해한 멤버 수: 참여를 켠 멤버의 기준 분석 퀴즈 최근 풀이에서 이 폴더 아래 문항 정답률이 60% 이상"
                                    + " (공개 수준 HIDDEN 제외). 보는 사람과 DETAIL 멤버를 뺀 SUMMARY 멤버가 한 명이라 그"
                                    + " 멤버가 이해했는지 알 수 있으면 null (#454)",
                        example = "2",
                        nullable = true)
                Integer understoodCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이해한 멤버 가운데 이름이 보이는 멤버 (본인·DETAIL)")
                List<TeamMemberRefResponse> understoodBy,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "기준 분석이 있는 담당자 모두의 기준 분석에 이 폴더 아래 파일이 없음 (기준 분석이 있는 담당자가 없으면"
                                        + " false)",
                        example = "false")
                boolean missing) {}
