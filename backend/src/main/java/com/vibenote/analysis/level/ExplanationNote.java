package com.vibenote.analysis.level;

/** {@code explanation_notes} 행 하나 (WP-6 I3). {@code editedText}가 null이면 AI 원문을 그대로 보인다. */
public record ExplanationNote(
        ExplanationTarget targetType,
        long targetId,
        String field,
        String editedText,
        String memo) {}
