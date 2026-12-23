package com.vibenote.analysis;

import java.util.List;

/** 분석이 삭제(soft delete)됨. 삭제 트랜잭션이 커밋된 뒤 분석 단위 캐시를 비우는 데 쓴다 (F-21a 5.3절 4). */
public record AnalysisDeletedEvent(long analysisId, List<String> contentHashes) {

    /**
     * @param contentHashes 지운 파일들의 내용 해시 (AX-1: 더 쓰는 파일이 없는 요약 캐시를 지우는 데 쓴다)
     */
    public AnalysisDeletedEvent {
        contentHashes = contentHashes == null ? List.of() : List.copyOf(contentHashes);
    }

    public AnalysisDeletedEvent(long analysisId) {
        this(analysisId, List.of());
    }
}
