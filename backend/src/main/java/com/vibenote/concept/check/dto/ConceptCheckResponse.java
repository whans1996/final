package com.vibenote.concept.check.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 카드 확인 문항 (WP-13a G6). 카드 요약으로 만든 4지선다이고 결과를 저장하지 않는다. */
@Schema(description = "카드 확인 문항")
public record ConceptCheckResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "묻는 카드 ID",
                        example = "12")
                long conceptId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "질문",
                        example = "다음 중 'Base64 인코딩'을 설명한 것은?")
                String question,
        @ArraySchema(
                        minItems = 1,
                        maxItems = 4,
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description =
                                                "보기 1~4개 (정답 1개 포함). 같은 분류 공개 카드에서 고르고 모자라면 다른 분류로"
                                                        + " 채운다. 고르기·순서는 (카드, 오늘 날짜 KST)마다 같다"))
                List<ConceptCheckChoiceResponse> choices) {}
