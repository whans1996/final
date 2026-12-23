package com.vibenote.analysis.selfexplain;

/** 커밋 뒤 첨삭을 시작하라는 신호 (AX-1 AC35). */
record FileSelfExplanationRequestedEvent(long explanationId) {}
