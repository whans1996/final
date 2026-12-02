package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 팀 프로젝트 등록 요청 (T-1a AC1·AC2). 주소 검증은 팀장 확인 뒤 Service가 분석 요청과 같은 규칙으로 한다. */
@Schema(description = "팀 프로젝트 등록 요청")
public record CreateTeamProjectRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "공개 GitHub·GitLab(gitlab.com) 저장소 주소 (500자 이하, 브랜치·파일 경로 없이)",
                        example = "https://github.com/demo/study-mate")
                String sourceUrl) {}
