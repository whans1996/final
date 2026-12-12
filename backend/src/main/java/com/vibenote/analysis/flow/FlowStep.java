package com.vibenote.analysis.flow;

import com.vibenote.analysis.EvidenceGrade;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 실행 흐름의 단계 하나 (F-07 AC4). {@code analysis_flows.steps} JSON 배열의 항목이자 응답의 {@code steps[]}다. 검증·정리를
 * 마친 값 객체라 응답에 그대로 쓴다.
 *
 * <p>{@code startLine}·{@code endLine}·{@code grade}(WP-5 AC1·AC2)는 조회 때 코드로 계산해 붙이는 값이라 저장할 때는 언제나
 * null이다.
 */
@Schema(description = "실행 흐름 단계")
public record FlowStep(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "단계 번호 (1부터)",
                        example = "1")
                Integer no,
        @Schema(
                        description = "파일 layer. 분석에 없는 경로면 null",
                        example = "controller",
                        nullable = true,
                        allowableValues = {
                            "controller",
                            "service",
                            "mapper",
                            "vue",
                            "js",
                            "config",
                            "domain",
                            "other"
                        })
                String layer,
        @Schema(
                        description =
                                "파일 ID. 분석에 없는 경로면 null. 조회 때 주인에게는 선별 밖 파일에도 붙고, 남에게는 선별 밖 파일이면"
                                        + " null (#468)",
                        example = "101",
                        nullable = true)
                Long fileId,
        @Schema(
                        nullable = true,
                        description =
                                "파일 경로. 저장된 값에는 늘 있고, 조회 때 남(주인이 아닌 사람·비회원)에게는 선별 밖 파일 단계면 null"
                                        + " (#468)",
                        example = "src/main/java/com/example/todo/TodoController.java")
                String path,
        @Schema(
                        description = "클래스.메서드 (100자 이내)",
                        example = "TodoController.create",
                        nullable = true)
                String symbol,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "단계 이름 (60자 이내)",
                        example = "요청 받기")
                String title,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "단계 설명 (600자 이내)",
                        example = "@PostMapping이 붙은 create 메서드가 JSON 본문을 @RequestBody로 받습니다.")
                String description,
        @Schema(
                        description =
                                "symbol 선언 블록의 첫 줄 (1부터). symbol·fileId가 없거나 코드에서 찾지 못하면 null"
                                        + " (WP-5)",
                        example = "40",
                        nullable = true)
                Integer startLine,
        @Schema(
                        description = "symbol 선언 블록의 끝 줄 (최대 80줄 범위). startLine이 null이면 null",
                        example = "52",
                        nullable = true)
                Integer endLine,
        @Schema(
                        description =
                                "근거 등급 (WP-5 AC2). 코드에서 symbol을 찾았고 1단계이거나 앞 단계 파일과 구조 간선으로 이어지면"
                                        + " CODE, 그 밖은 AI. 저장된 값에는 없고 조회 때 붙는다",
                        example = "CODE",
                        nullable = true)
                EvidenceGrade grade) {

    /** LLM 응답에서 만든 단계 (근거 필드 없음). */
    public FlowStep(
            Integer no,
            String layer,
            Long fileId,
            String path,
            String symbol,
            String title,
            String description) {
        this(no, layer, fileId, path, symbol, title, description, null, null, null);
    }

    /** 근거를 붙인 사본 (WP-5 AC1·AC2). */
    public FlowStep withEvidence(SymbolRange range, EvidenceGrade grade) {
        return new FlowStep(
                no,
                layer,
                fileId,
                path,
                symbol,
                title,
                description,
                range == null ? null : range.start(),
                range == null ? null : range.end(),
                grade);
    }
}
