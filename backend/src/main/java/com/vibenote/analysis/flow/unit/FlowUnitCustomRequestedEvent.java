package com.vibenote.analysis.flow.unit;

import com.vibenote.common.Level;

/** 선택 단원 만들기 접수 (FR-1d AC46). 커밋 뒤 {@link FlowUnitCustomLauncher}가 실행기에 넘긴다. */
public record FlowUnitCustomRequestedEvent(long analysisId, long unitId, Level level) {}
