package com.vibenote.job.career.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 직무 트랙 하나의 준비도 (UX-7 AC86). */
@Schema(description = "직무 트랙 준비도")
public record CareerTrackResponse(
        @Schema(description = "트랙 키", example = "spring-backend") String key,
        @Schema(description = "트랙 이름", example = "Spring 백엔드 입문") String name,
        @Schema(description = "공개 카드 수", example = "14") int total,
        @Schema(description = "코드로 증명된 카드 수", example = "3") int proven,
        @Schema(description = "공부한 카드 수 (증명됨 제외)", example = "5") int studied,
        @Schema(description = "트랙 순서대로 카드") List<CareerCardResponse> cards) {}
