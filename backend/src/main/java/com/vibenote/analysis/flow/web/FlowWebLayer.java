package com.vibenote.analysis.flow.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * 실행 흐름의 웹 바깥 층 (W-1). 내 코드 단계 앞(브라우저 → HTTP 요청 → 필터 → DispatcherServlet)과 뒤(트랜잭션 커밋 → JSON 직렬화 →
 * HTTP 응답 → 화면 갱신)를 코드 근거가 있는 단계만 싣는다. LLM이 쓰지 않는다.
 */
@Schema(description = "실행 흐름의 웹 바깥 층 (고정 템플릿, 코드 근거가 있는 단계만)")
public record FlowWebLayer(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "내 코드 단계 앞 단계")
                List<WebStep> before,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "내 코드 단계 뒤 단계")
                List<WebStep> after) {

    public boolean isEmpty() {
        return before.isEmpty() && after.isEmpty();
    }
}
