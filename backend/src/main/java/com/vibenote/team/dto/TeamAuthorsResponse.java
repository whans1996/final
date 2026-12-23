package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** 팀 프로젝트 작성 × 이해 지도 (FR-1h AC92~AC96·AC98). */
@Schema(description = "작성 × 이해 지도")
public record TeamAuthorsResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "GitHub에서 만든 사람을 불러올 수 있는 저장소인지 (아니면 직접 지정만)",
                        example = "true")
                boolean canSync,
        @Schema(nullable = true, description = "마지막으로 GitHub에서 불러온 시각") OffsetDateTime syncedAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) TeamAuthorsMeResponse me,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "핵심 파일(팀원 기준 분석의 흐름 단계 파일, 최대 30개)과 만든 사람")
                List<FileAuthorsResponse> files,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "모듈별 작성 × 이해, 격차 먼저")
                List<ModuleAuthorshipResponse> modules) {}
