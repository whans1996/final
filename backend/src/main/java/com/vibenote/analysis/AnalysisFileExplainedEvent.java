package com.vibenote.analysis;

/**
 * 분석의 파일 하나에 설명(역할·요약)이 저장됨 (F-28b 요청 시 설명). 커밋 뒤 구조 캐시가 그 분석을 비워 코드 지도 노드 역할·요약이 새 값을 쓴다 (WP-5
 * AC4, Codex #434).
 */
public record AnalysisFileExplainedEvent(long analysisId) {}
