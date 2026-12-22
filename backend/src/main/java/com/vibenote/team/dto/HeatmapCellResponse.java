package com.vibenote.team.dto;

import com.vibenote.team.TeamArea;
import io.swagger.v3.oas.annotations.media.Schema;

/** 히트맵 칸 하나 (FR-1h AC88·AC89). 사람 이름·아이디는 담지 않는다. */
@Schema(description = "모듈 × 영역 히트맵 칸 (이름 없음)")
public record HeatmapCellResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "모듈 (분석이 정한 폴더 묶음, 없으면 파일의 상위 폴더)",
                        example = "backend/src/main/java/com/demo/auth")
                String module,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "영역 FE · BE · NETWORK(통신·네트워크) · CS · DB",
                        example = "BE")
                TeamArea area,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이해한 수 (맞힌 문항 + 통과한 흐름 설명)",
                        example = "3")
                int understood,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "전체 수 (푼 문항 + 끝난 흐름 설명)",
                        example = "5")
                int total) {}
