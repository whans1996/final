package com.vibenote.analysis.selfexplain;

import io.swagger.v3.oas.annotations.media.Schema;

/** 코드 줄 범위 (1부터, 양 끝 포함). 근거 칩과 첨삭 근거 줄에 쓴다 (AX-1 AC35). */
@Schema(description = "코드 줄 범위 (1부터, 양 끝 포함)")
public record LineRange(
        @Schema(description = "시작 줄", example = "12") Integer startLine,
        @Schema(description = "끝 줄", example = "14") Integer endLine) {}
