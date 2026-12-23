package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 저장한 내 담당 폴더 (정리한 결과, T-1a AC5). */
@Schema(description = "저장한 담당 폴더")
public record OwnershipResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "담당 폴더 (고른 순서)")
                List<String> paths) {}
