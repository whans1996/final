package com.vibenote.analysis.qa;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 답의 출처 한 곳 (WP-11 AC18·AC21, 종류는 FR-1c AC29·AC30). 코드 출처({@code CODE})는 프롬프트에 넣은 조각 안의 줄 범위만 남는다.
 * 개념 카드({@code CARD})·NCS 능력단위({@code NCS})·내 학습 기록({@code RECORD})은 LLM이 아니라 코드가 검색 결과로 붙인다. 예전
 * 질문의 출처 JSON에는 {@code kind}가 없어 {@code CODE}로 읽는다.
 */
@Schema(description = "답의 출처 (코드는 파일:줄 범위, 그 밖은 카드·NCS·내 기록)")
public record Citation(
        @Schema(description = "파일 ID (CODE만)", example = "4120", nullable = true) Long fileId,
        @Schema(
                        description = "경로 (CODE만. 파일을 넣고 빼도 남는 정본)",
                        example = "src/main/java/com/shop/order/OrderService.java",
                        nullable = true)
                String path,
        @Schema(description = "시작 줄 (CODE만, 1부터)", example = "41", nullable = true)
                Integer startLine,
        @Schema(description = "끝 줄 (CODE만, 포함)", example = "55", nullable = true) Integer endLine,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "출처 종류 (FR-1c)")
                Kind kind,
        @Schema(description = "개념 카드 ID (CARD만)", example = "15", nullable = true) Long conceptId,
        @Schema(
                        description = "보여 줄 이름 (CARD 카드 이름·NCS 능력단위 이름·RECORD 기록 요약. CODE는 null)",
                        example = "트랜잭션",
                        nullable = true)
                String ref) {

    /** 출처 종류 (FR-1 0.3절 {@code qa_coach} 스키마와 같다). */
    public enum Kind {
        CODE,
        CARD,
        NCS,
        RECORD
    }

    public Citation {
        if (kind == null) kind = Kind.CODE;
    }

    static Citation code(long fileId, String path, int startLine, int endLine) {
        return new Citation(fileId, path, startLine, endLine, Kind.CODE, null, null);
    }

    static Citation card(long conceptId, String name) {
        return new Citation(null, null, null, null, Kind.CARD, conceptId, name);
    }

    static Citation ncs(String unitName) {
        return new Citation(null, null, null, null, Kind.NCS, null, unitName);
    }

    static Citation record(String summary) {
        return new Citation(null, null, null, null, Kind.RECORD, null, summary);
    }
}
