package com.vibenote.concept.check.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 확인 문항 보기 하나 (WP-13a AC11·AC12). */
@Schema(description = "확인 문항 보기")
public record ConceptCheckChoiceResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 보기 카드 ID. 묻는 카드의 ID와 같으면 정답",
                        example = "12")
                long conceptId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 보기 카드 이름 (가리지 않음. 화면은 답하기 전에 숨긴다)",
                        example = "Base64 인코딩")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이 보기 카드의 요약. 이 카드와 묻는 카드의 이름을 ○○로 가린다",
                        example = "○○는 바이너리 데이터를 64개 문자로 바꾸는 방식이다.")
                String text) {}
