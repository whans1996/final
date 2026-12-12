package com.vibenote.analysis.level;

import com.vibenote.common.Level;

/** 만든 수준 설명 하나의 자리 (단위 수 세기용, #465). */
public record ExplanationKey(Level level, ExplanationTarget targetType, long targetId) {}
