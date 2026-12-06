package com.vibenote.analysis.level;

/** {@code analysis_level_explanations} 행 하나 (WP-6 4절). */
public record LevelExplanation(ExplanationTarget targetType, long targetId, LevelContent content) {}
