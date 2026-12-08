package com.vibenote.analysis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** 분석 파일 넣기·빼기 (WP-5 AC30·AC31). */
@Schema(description = "분석 파일 넣기·빼기")
public record UpdateFileSelectionRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "true면 분석에 넣고(설명이 없으면 설명을 요청), false면 분석에서 뺀다",
                        example = "true")
                @NotNull(message = "selected를 입력하세요.")
                Boolean selected) {}
