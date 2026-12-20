package com.vibenote.concept.track.dto;

import com.vibenote.concept.track.ConceptTrackRow;
import io.swagger.v3.oas.annotations.media.Schema;

/** 트랙 목록 한 항목 (UX-7 AC74). */
@Schema(description = "개념 카드 트랙 요약")
public record ConceptTrackSummaryResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "트랙 key (URL에 쓴다)",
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
                long readCount) {

    public static ConceptTrackSummaryResponse from(ConceptTrackRow r) {
        return new ConceptTrackSummaryResponse(
                r.trackKey(), r.name(), r.description(), r.cardCount(), r.readCount());
    }
}
