package com.vibenote.team.dto;

import com.vibenote.team.ShareLevel;
import io.swagger.v3.oas.annotations.media.Schema;

/** 바뀐 "자세히 공유" 설정 (FR-1h AC91). */
@Schema(description = "자세히 공유 설정 결과")
public record ShareDetailResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "true") boolean enabled,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "바뀐 팀 공개 수준 DETAIL · SUMMARY · HIDDEN",
                        example = "DETAIL")
                ShareLevel shareLevel) {}
