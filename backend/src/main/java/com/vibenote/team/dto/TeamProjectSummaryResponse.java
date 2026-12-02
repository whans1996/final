package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 팀 프로젝트 목록 항목 (T-1a AC3). */
@Schema(description = "팀 프로젝트 목록 항목")
public record TeamProjectSummaryResponse(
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
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "등록한 회원")
                TeamProjectCreatorResponse createdBy,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "등록 시각",
                        example = "2026-12-03T10:00:00+09:00")
                OffsetDateTime createdAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "지금 멤버 수", example = "4")
                int memberCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 저장소의 완료(DONE) 분석이 있는 지금 멤버 수",
                        example = "2")
                int analyzedMemberCount) {}
