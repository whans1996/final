package com.vibenote.analysis.pipeline;

import java.util.List;

/**
 * 인덱스 상한(개수·합계·단일 파일 크기)으로 뺀 파일 (AU-1 AC16, {@code analyses.excluded_files}).
 *
 * @param total 뺀 파일 수 ({@code dropped_files}와 같다)
 * @param paths 뺀 파일 경로 앞 {@value #MAX_PATHS}개 (읽는 순서)
 */
public record ExcludedFiles(int total, List<String> paths) {

    public static final int MAX_PATHS = 200;

    public static final ExcludedFiles NONE = new ExcludedFiles(0, List.of());
}
