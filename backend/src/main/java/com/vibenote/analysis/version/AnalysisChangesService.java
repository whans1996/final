package com.vibenote.analysis.version;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 이번 버전에서 바뀐 부분 조회 (docs/specs/P-1b-incremental-reanalysis.md AC8·AC9). 분석할 때 저장한 비교 결과만 읽는다. */
@Service
public class AnalysisChangesService {

    private final AnalysisService analysisService;
    private final VersionCompareMapper mapper;

    public AnalysisChangesService(AnalysisService analysisService, VersionCompareMapper mapper) {
        this.analysisService = analysisService;
        this.mapper = mapper;
    }

    /** 내 미삭제 분석만 (공개·팀 공유여도 남의 것은 404). DONE이 아니면 409. */
    @Transactional(readOnly = true)
    public AnalysisChangesResponse get(long userId, long analysisId) {
        Analysis analysis =
                analysisService
                        .findOwned(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.CHANGES_409);
        }
        ChangesHeader header = mapper.findChangesHeader(analysisId);
        if (header == null || header.baseVersionId() == null) {
            return AnalysisChangesResponse.empty();
        }
        ChangeCounts counts = mapper.countChanges(analysisId);
        List<String> removedPaths =
                header.removedPaths() == null ? List.of() : header.removedPaths();
        int removed = header.removedFiles() == null ? 0 : header.removedFiles();
        return new AnalysisChangesResponse(
                new AnalysisChangesResponse.Base(
                        header.baseAnalysisId(),
                        header.baseVersionId(),
                        header.versionNumber(),
                        header.commitSha(),
                        header.commitMessage(),
                        header.committedAt() == null
                                ? null
                                : header.committedAt().atZone(ClockConfig.ZONE).toOffsetDateTime()),
                new AnalysisChangesResponse.Summary(
                        counts.added(),
                        counts.modified(),
                        removed,
                        counts.unchanged(),
                        counts.reusedExplanations(),
                        counts.newExplanations()),
                mapper.findChangedFiles(analysisId),
                removedPaths,
                removed > removedPaths.size(),
                mapper.findNewConcepts(analysisId));
    }
}
