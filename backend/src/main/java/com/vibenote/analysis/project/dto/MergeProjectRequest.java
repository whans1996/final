package com.vibenote.analysis.project.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 프로젝트 합치기 요청 (WP-11 U16 AC9). 이 프로젝트의 분석·버전이 대상으로 옮겨진다. */
@Schema(description = "프로젝트 합치기 요청")
public record MergeProjectRequest(
        @Schema(description = "합쳐 넣을 내 프로젝트 id", example = "12")
                @NotNull(message = "합칠 프로젝트를 고르세요.")
                Long targetProjectId) {}
