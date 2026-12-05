package com.vibenote.analysis.level.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 설명 문단 하나 (WP-6 1.3절). 고친 글(I3)과 내 신고(C5)를 함께 싣는다. */
@Schema(description = "설명 문단")
public record ExplanationParagraph(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "보여 줄 글. 주인이 고쳤으면 고친 글",
                        example = "읽기·쓰기 서비스를 나눠 조회를 화면에 맞췄습니다.")
                String text,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "주인이 고친 글이면 true (\"작성자 수정\", AC21)",
                        example = "false")
                boolean edited,
        @Schema(description = "고쳤을 때만 AI 원문 (\"원본 보기\"). 고치지 않았으면 null", nullable = true)
                String aiText,
        @Schema(description = "주인만 보는 메모. 주인이 아니거나 없으면 null (AC22)", nullable = true) String memo,
        @Schema(
                        description = "내가 이 문단에 남긴 신고 이유. 비회원이거나 신고하지 않았으면 null (AC18)",
                        nullable = true,
                        allowableValues = {"CODE_MISMATCH", "HARD_TO_UNDERSTAND", "LEVEL_MISMATCH"})
                String myReport) {

    /** 고치기·신고가 없는 문단. 글이 없으면(null·공백) null. */
    public static ExplanationParagraph of(String text) {
        return text == null || text.isBlank()
                ? null
                : new ExplanationParagraph(text, false, null, null, null);
    }
}
