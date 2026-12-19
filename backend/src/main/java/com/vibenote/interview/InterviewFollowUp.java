package com.vibenote.interview;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * 대표 질문의 꼬리 질문 하나 (AU-1 AC41). 대표 질문 답을 한 단계씩 더 파고드는 순서(왜 → 대안 → 검증 → 한계·원리)로 저장한다.
 *
 * @param keyPoints 1~3개
 */
@Schema(name = "InterviewFollowUp", description = "꼬리 질문")
public record InterviewFollowUp(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "꼬리 질문 (200자 이내)",
                        example = "동기로 처리했다면 어떤 문제가 생기나요?")
                String question,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파고드는 방향: 왜·대안·검증·한계·원리",
                        example = "ALTERNATIVE")
                Intent intent,
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "잘 답하려면 짚어야 할 포인트 (1~3개)"),
                        schema = @Schema(example = "요청 스레드가 LLM 호출을 기다리지 않게"))
                List<String> keyPoints) {

    /** 저장·출제 순서도 이 순서다. */
    public enum Intent {
        WHY,
        ALTERNATIVE,
        VERIFY,
        LIMIT,
        PRINCIPLE
    }
}
