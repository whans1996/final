package com.vibenote.concept.track.dto;

import com.vibenote.concept.track.ConceptTrackCardRow;
import io.swagger.v3.oas.annotations.media.Schema;

/** 트랙 안 카드 한 장 (UX-7 AC74). */
@Schema(description = "트랙 카드")
public record ConceptTrackCardResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카드 ID", example = "57")
                long id,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "카드 이름",
                        example = "DNS 이름 해석")
                String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "카테고리", example = "cs")
                String category,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "난이도",
                        allowableValues = {"BEGINNER", "JUNIOR", "SENIOR"},
                        example = "BEGINNER")
                String difficulty,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "입문 수준 요약 (없으면 기본 요약)",
                        example = "도메인 이름을 IP 주소로 바꾸는 과정이에요.")
                String summaryBeginner,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내가 한 번이라도 읽었는가 (비로그인은 false)",
                        example = "false")
                boolean read) {

    public static ConceptTrackCardResponse from(ConceptTrackCardRow r) {
        return new ConceptTrackCardResponse(
                r.id(), r.name(), r.category(), r.difficulty(), r.summaryBeginner(), r.read());
    }
}
