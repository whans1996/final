package com.vibenote.analysis;

/**
 * 분석 주인이 파일을 분석에 넣거나 뺌 (WP-5 AC30·AC31). 커밋 뒤 구조 캐시와 흐름 근거 캐시가 그 분석을 비워 선별 파일이 바뀐 지도·간선을 다시 계산한다.
 */
public record AnalysisFileSelectionChangedEvent(long analysisId) {}
