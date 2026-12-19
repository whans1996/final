package com.vibenote.analysis.domain;

/**
 * 진행 화면의 단계 표시용 개수 (F-28a AC7, #113). 개수 정의는 상세의 {@code fileCount}·{@code explainedFileCount}와 같다.
 *
 * @param overviewReady 개요가 저장되었는지
 * @param selectedFileCount 선별 파일 수
 * @param explainedFileCount 설명(summary)이 저장된 선별 파일 수
 */
public record AnalysisStatusCounts(
        boolean overviewReady,
        int selectedFileCount,
        int explainedFileCount,
        Integer indexedFileCount) {

    /** 인덱스 수 없이 (AU-1 전 형식). */
    public AnalysisStatusCounts(
            boolean overviewReady, int selectedFileCount, int explainedFileCount) {
        this(overviewReady, selectedFileCount, explainedFileCount, null);
    }
}
