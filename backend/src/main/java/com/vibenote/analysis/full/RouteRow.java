package com.vibenote.analysis.full;

/**
 * analysis_routes 행 (AX-1 AC22·AC23).
 *
 * @param steps {@link RouteStep} 목록 JSON
 * @param cacheKey 엔드포인트·단계 파일 (경로, 내용 해시, 메서드, 줄)·프롬프트 버전·모델의 해시. 문장을 쓰지 않은 경로는 null
 */
public record RouteRow(
        long id,
        long analysisId,
        String method,
        String path,
        String steps,
        boolean grounded,
        String cacheKey) {}
