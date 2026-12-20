package com.vibenote.concept.track.dto;

import com.vibenote.concept.track.ConceptTrackRow;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 트랙 상세 (UX-7 AC74). */
@Schema(description = "개념 카드 트랙 상세")
public record ConceptTrackDetailResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "트랙 key",
                        example = "web-basics")
                String key,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "트랙 이름",
                        example = "웹 기본 (처음 시작)")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "트랙 설명",
                        example = "주소창에 주소를 넣으면 무슨 일이 일어나는지부터 차근차근 읽어요.")
                String description,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "트랙의 공개 카드 수",
                        example = "10")
                long cardCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그중 내가 한 번이라도 읽은 카드 수 (비로그인은 0)",
                        example = "3")
                long readCount,
        @Schema(
                        nullable = true,
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "아직 읽지 않은 첫 카드 ID. 모두 읽었거나 카드가 없으면 null",
                        example = "58")
                Long nextConceptId,
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "공개 카드 (읽는 순서)"))
                List<ConceptTrackCardResponse> cards) {

    public static ConceptTrackDetailResponse of(
            ConceptTrackRow r, List<ConceptTrackCardResponse> cards, Long nextConceptId) {
        return new ConceptTrackDetailResponse(
                r.trackKey(),
                r.name(),
                r.description(),
                r.cardCount(),
                r.readCount(),
                nextConceptId,
                cards);
    }
}
