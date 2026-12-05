package com.vibenote.analysis.level.dto;

import com.vibenote.common.Level;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 분석의 수준 3개 상태 (WP-6 AC5). */
@Schema(description = "분석의 수준별 설명 상태")
public record LevelsResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "분석을 요청할 때 고른 수준",
                        example = "JUNIOR")
                Level originalLevel,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "다른 수준을 요청할 수 있는지: 주인이고 분석이 DONE이며 오늘 분석 한도가 남았을 때만 true")
                boolean canRequest,
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "BEGINNER → JUNIOR → SENIOR 순 3개"))
                List<LevelRunResponse> levels) {}
