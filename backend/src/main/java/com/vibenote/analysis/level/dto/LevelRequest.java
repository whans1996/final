package com.vibenote.analysis.level.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 수준 전환 요청 본문 (WP-6 AC2). 본문 없이 보내도 된다. */
@Schema(description = "수준 전환 요청")
public record LevelRequest(
        @Schema(
                        description = "먼저 만들 파일 ID (지금 보는 파일). 이 분석에서 원래 수준 설명이 있는 파일이어야 한다",
                        example = "12",
                        nullable = true)
                Long focusFileId) {}
