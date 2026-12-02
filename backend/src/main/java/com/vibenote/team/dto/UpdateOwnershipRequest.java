package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 내 담당 폴더 바꾸기 (T-1a AC5·AC6). 정리·검증은 Service({@code OwnershipPaths})가 한다. */
@Schema(description = "내 담당 폴더")
public record UpdateOwnershipRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "폴더 경로 0~10개 (저장소 루트 기준, 앞에 / 없이). 빈 배열이면 모두 지운다",
                        example = "[\"frontend/src/views\"]")
                List<String> paths) {}
