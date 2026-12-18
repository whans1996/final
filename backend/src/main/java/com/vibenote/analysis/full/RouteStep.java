package com.vibenote.analysis.full;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 요청 경로 단계 하나 (AX-1 AC22·AC23). 파일·메서드·줄 범위는 코드가 정하고, 문장은 LLM이 쓴다 ({@code analysis_routes.steps}
 * JSON).
 *
 * @param symbol 단계 메서드 이름. FE 호출 위치를 감싸는 함수를 찾지 못했으면 null
 * @param startLine 메서드 줄 범위 시작 (1부터). 컨트롤러 메서드를 찾지 못했으면 null
 * @param sentence 단계 설명 문장. 단계가 1개뿐인 경로나 아직 못 쓴 경로는 null
 * @param grounded 문장 속 이름을 코드에서 모두 찾았는가 (AC23). 문장이 없으면 true
 */
@Schema(description = "요청 경로 단계")
public record RouteStep(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "순서 (1부터)",
                        example = "1")
                int order,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일 layer (vue·js·controller·service·mapper)",
                        example = "controller")
                String layer,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 ID", example = "101")
                long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일 경로",
                        example = "backend/src/main/java/com/example/todo/web/TodoController.java")
                String path,
        @Schema(nullable = true, description = "단계 메서드·함수 이름", example = "create") String symbol,
        @Schema(nullable = true, description = "근거 줄 시작 (1부터)", example = "30") Integer startLine,
        @Schema(nullable = true, description = "근거 줄 끝", example = "38") Integer endLine,
        @Schema(
                        nullable = true,
                        description = "AI가 쓴 단계 문장. 단계가 하나뿐이거나 아직 없으면 null",
                        example = "`TodoController.create()`가 본문을 검증하고 서비스로 넘깁니다.")
                String sentence,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "문장 속 이름을 코드에서 모두 찾았는가. false면 \"추정\"",
                        example = "true")
                boolean grounded) {

    RouteStep withOrder(int value) {
        return new RouteStep(
                value, layer, fileId, path, symbol, startLine, endLine, sentence, grounded);
    }

    RouteStep withSentence(String text, boolean ok) {
        return new RouteStep(order, layer, fileId, path, symbol, startLine, endLine, text, ok);
    }
}
