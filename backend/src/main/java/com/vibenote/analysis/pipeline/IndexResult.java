package com.vibenote.analysis.pipeline;

import java.util.List;

/**
 * ZIP에서 읽은 인덱스 (F-26a 5.2절).
 *
 * @param files 인덱스에 담은 파일. (묶음, 경로) 순서
 * @param dropped 필터는 통과했지만 상한(개수·합계·단일 파일 크기)으로 버린 파일 수
 * @param unsupported 필터에서 빠진 지원 밖 파일 (WP-4 AC19)
 * @param droppedPaths 버린 파일 경로 앞 {@value ExcludedFiles#MAX_PATHS}개 (AU-1 AC16)
 */
public record IndexResult(
        List<SourceFile> files,
        int dropped,
        UnsupportedFiles unsupported,
        List<String> droppedPaths) {

    public IndexResult(List<SourceFile> files, int dropped, UnsupportedFiles unsupported) {
        this(files, dropped, unsupported, List.of());
    }

    public IndexResult(List<SourceFile> files, int dropped) {
        this(files, dropped, UnsupportedFiles.NONE);
    }

    /** 저장할 제외 목록. */
    public ExcludedFiles excluded() {
        return dropped == 0 ? ExcludedFiles.NONE : new ExcludedFiles(dropped, droppedPaths);
    }
}
