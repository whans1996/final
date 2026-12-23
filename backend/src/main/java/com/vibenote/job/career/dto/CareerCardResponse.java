package com.vibenote.job.career.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 직무 트랙 카드 한 장과 내 상태 (UX-7 AC86). */
@Schema(description = "직무 트랙 카드")
public record CareerCardResponse(
        @Schema(description = "카드 id", example = "12") long conceptId,
        @Schema(description = "카드 이름", example = "의존성 주입 (DI)") String name,
        @Schema(description = "내 상태") CareerCardStatus status) {}
