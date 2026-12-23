package com.vibenote.analysis.journey;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** UX-7 AC50 파일 읽음 표시. */
public record JourneyFileRequest(
        @NotNull @Schema(description = "true면 읽음, false면 읽음 취소", example = "true") Boolean read) {}
