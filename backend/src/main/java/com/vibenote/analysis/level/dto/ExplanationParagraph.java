package com.vibenote.analysis.level.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 설명 문단 하나 (WP-6 1.3절). PR②에서 고치기·신고 필드가 더해진다. */
@Schema(description = "설명 문단")
public record ExplanationParagraph(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "글",
                        example = "읽기·쓰기 서비스를 나눠 조회를 화면에 맞췄습니다.")
                String text) {

    /** 글이 없으면(null·공백) null. */
    public static ExplanationParagraph of(String text) {
        return text == null || text.isBlank() ? null : new ExplanationParagraph(text);
    }
}
