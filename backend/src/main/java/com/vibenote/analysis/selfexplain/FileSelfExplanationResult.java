package com.vibenote.analysis.selfexplain;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 파일 단위 첨삭 결과 ({@code self_explanations.result} JSON, AX-1 AC35). */
@Schema(description = "파일 단위 첨삭 결과")
public record FileSelfExplanationResult(
        @Schema(description = "첨삭 항목 (1~8개)") List<Item> items,
        @Schema(description = "다음에 보충할 점 (200자 이하)", example = "메서드가 무엇을 돌려주는지까지 써 보세요.")
                String feedback) {

    /** 판정 하나. */
    @Schema(name = "FileSelfExplanationItem", description = "첨삭 항목")
    public record Item(
            @Schema(
                            description = "CORRECT 맞음·PARTIAL 부분·MISSING 빠짐·WRONG 틀린 말",
                            allowableValues = {"CORRECT", "PARTIAL", "MISSING", "WRONG"})
                    String verdict,
            @Schema(nullable = true, description = "내 글에서 가리키는 구절 (내 글에 그대로 있을 때만, MISSING이면 null)")
                    String quote,
            @Schema(description = "판정 이유 한 문장") String comment,
            @Schema(nullable = true, description = "근거 시작 줄 (파일 안 범위일 때만)") Integer startLine,
            @Schema(nullable = true, description = "근거 끝 줄") Integer endLine) {}
}
