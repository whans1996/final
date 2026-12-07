package com.vibenote.coverletter;

import io.swagger.v3.oas.annotations.media.Schema;

/** 자소서 검증 접수 (202). */
@Schema(description = "자소서 검증 접수")
public record CoverLetterAcceptedResponse(
        @Schema(description = "검증 ID", example = "31") long id,
        @Schema(description = "처리 상태 (접수 직후 PENDING)", example = "PENDING")
                CoverLetterStatus status) {}
