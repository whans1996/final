package com.vibenote.analysis.flow.unit;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 흐름 단위 첨삭 결과 ({@code self_explanations.result} JSON, UX-8a AC15). */
@Schema(description = "흐름 단위 첨삭 결과")
public record FlowSelfExplanationResult(
        @Schema(description = "첨삭 항목 (1~8개)") List<Item> items,
        @Schema(description = "다음에 보충할 점 (200자 이하)", example = "응답으로 무엇을 돌려주는지까지 말해 보세요.")
                String feedback) {

    /** 판정 하나. */
    @Schema(name = "FlowSelfExplanationItem", description = "흐름 첨삭 항목")
    public record Item(
            @Schema(
                            description = "CORRECT 맞음·PARTIAL 부분·MISSING 빠짐·WRONG 틀린 말",
                            allowableValues = {"CORRECT", "PARTIAL", "MISSING", "WRONG"})
                    String verdict,
            @Schema(nullable = true, description = "내 글에서 가리키는 구절 (내 글에 그대로 있을 때만, MISSING이면 null)")
                    String quote,
            @Schema(description = "판정 이유 한 문장") String comment,
            @Schema(nullable = true, description = "가리키는 단계 순서 (흐름에 있는 단계만)", example = "2")
                    Integer stepOrder,
            @Schema(nullable = true, description = "근거 시작 줄 (그 단계 코드 범위 안일 때만)") Integer startLine,
            @Schema(nullable = true, description = "근거 끝 줄") Integer endLine) {}

    /** 통과 = WRONG 0개 · MISSING 1개 이하 · CORRECT 2개 이상 (AC15, 코드로 계산). */
    public boolean passed() {
        long wrong = count("WRONG");
        long missing = count("MISSING");
        long correct = count("CORRECT");
        return wrong == 0 && missing <= 1 && correct >= 2;
    }

    private long count(String verdict) {
        return items == null ? 0 : items.stream().filter(i -> verdict.equals(i.verdict())).count();
    }
}
