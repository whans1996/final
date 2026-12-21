package com.vibenote.analysis.flow.unit.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 흐름 내 말로 설명 요청 (UX-8a 3.6절). 길이는 서비스가 코드 포인트로 센다 (30~1,000자). */
@Schema(description = "흐름 내 말로 설명 요청")
public record FlowSelfExplanationRequest(
        @Schema(
                        description = "내 설명 (30~1,000자)",
                        example = "할 일 추가 요청은 화면의 addTodo가 보내고, 컨트롤러가 @Valid로 검사한 다음 서비스가 저장을 맡겨요.",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                String text) {}
