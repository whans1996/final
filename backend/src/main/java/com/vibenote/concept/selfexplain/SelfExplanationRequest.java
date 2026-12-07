package com.vibenote.concept.selfexplain;

import io.swagger.v3.oas.annotations.media.Schema;

/** 내 말로 설명하기 요청. 길이(앞뒤 공백을 뺀 30~1000자)는 서비스가 본다 (AC33). */
@Schema(description = "내 말로 설명하기 요청")
public record SelfExplanationRequest(
        @Schema(
                        description = "카드 개념을 내 말로 쓴 설명 (앞뒤 공백을 뺀 30~1000자)",
                        example = "JWT는 서버가 세션을 저장하지 않고 토큰의 서명으로 요청한 사람을 확인하는 방식이다.")
                String text) {}
