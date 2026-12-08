package com.vibenote.analysis;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 설명 근거 등급 (WP-5 1.2절 결정 2). 코드로 기계 검증한 것은 {@link #CODE}("■ 코드로 확인"), 그렇지 못한 것은 {@link #AI}("□ AI
 * 해석")다. 흐름 단계·구조 간선·개념 등장 위치가 같은 값을 쓴다.
 */
@Schema(description = "근거 등급: CODE = 코드로 확인, AI = AI 해석")
public enum EvidenceGrade {
    CODE,
    AI
}
