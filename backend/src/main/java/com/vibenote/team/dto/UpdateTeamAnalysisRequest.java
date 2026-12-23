package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 팀 공유 분석의 내용 공개 켜기·끄기 (WP-10 AC18). 검증은 멤버 확인 뒤 Service가 한다. */
@Schema(description = "팀 공유 분석 내용 공개 변경 요청")
public record UpdateTeamAnalysisRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "설명·개념·선별 파일도 팀원이 읽게 하기",
                        example = "true")
                @NotNull(message = "내용 공개 여부를 골라 주세요.")
                Boolean openContent) {}
