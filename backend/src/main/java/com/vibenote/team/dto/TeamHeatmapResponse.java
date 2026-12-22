package com.vibenote.team.dto;

import com.vibenote.team.TeamArea;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 팀 프로젝트 모듈 × 영역 히트맵 (FR-1h AC88·AC89). 순위·이름 없이 칸 합계만 준다. */
@Schema(description = "팀 프로젝트 모듈 × 영역 히트맵")
public record TeamHeatmapResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "영역 순서 (열)")
                List<TeamArea> areas,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "칸 목록 (모듈 이름순 → 영역 순서). total이 0인 칸은 넣지 않는다")
                List<HeatmapCellResponse> cells,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "합계에 든 팀원 수 (공개 수준 HIDDEN 제외)",
                        example = "3")
                int contributorCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "합계로 합계만 공개한 팀원 한 명의 값을 알아낼 수 있어 칸을 비웠는지 (#454와 같은 규칙)",
                        example = "false")
                boolean hidden) {}
