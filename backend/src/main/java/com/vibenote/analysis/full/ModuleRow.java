package com.vibenote.analysis.full;

/**
 * analysis_modules 행 (AX-1 AC13). 층 묶음 요약은 {@code moduleKey = "#layer:<group>"} 행이다 ({@link
 * #layerKey}).
 *
 * @param cacheKey 하위 (path, content_hash) 정렬 해시 (AC15). 층 행은 모듈 캐시 키들의 해시
 */
public record ModuleRow(
        long analysisId,
        String moduleKey,
        String layerGroup,
        String name,
        String summary,
        int fileCount,
        boolean grounded,
        String cacheKey,
        String promptVersion,
        String model) {

    public static final String LAYER_PREFIX = "#layer:";

    public static String layerKey(LayerGroup group) {
        return LAYER_PREFIX + group.name();
    }

    public boolean isLayer() {
        return moduleKey.startsWith(LAYER_PREFIX);
    }
}
