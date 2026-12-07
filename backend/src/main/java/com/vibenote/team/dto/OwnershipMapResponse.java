package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 팀 프로젝트 담당 지도 (WP-10 AC4). */
@Schema(description = "담당 지도")
public record OwnershipMapResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "모든 멤버 담당 폴더의 합집합, 경로 순")
                List<OwnershipFolderResponse> folders) {}
