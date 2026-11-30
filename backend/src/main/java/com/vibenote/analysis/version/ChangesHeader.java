package com.vibenote.analysis.version;

import java.time.LocalDateTime;
import java.util.List;

/**
 * "바뀐 부분" 응답의 머리 (P-1b AC8). 기준이 없으면 baseVersionId가 null이다.
 *
 * @param baseAnalysisId 기준 분석이 지금 삭제됐으면 null
 */
public record ChangesHeader(
        Long baseAnalysisId,
        Long baseVersionId,
        Integer versionNumber,
        String commitSha,
        String commitMessage,
        LocalDateTime committedAt,
        Integer removedFiles,
        List<String> removedPaths) {}
