package com.vibenote.analysis.version;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 증분 재분석의 기준 분석·파일 비교 (P-1b). SQL은 {@code mapper/analysis/VersionCompareMapper.xml}. */
@Mapper
public interface VersionCompareMapper {

    Optional<BaseRef> findBase(@Param("analysisId") long analysisId);

    List<FileHash> findFileHashes(@Param("analysisId") long analysisId);

    void updateChangeType(
            @Param("analysisId") long analysisId,
            @Param("ids") List<Long> ids,
            @Param("changeType") ChangeType changeType);

    void updateBase(
            @Param("id") long id,
            @Param("baseAnalysisId") long baseAnalysisId,
            @Param("baseVersionId") long baseVersionId,
            @Param("removedFiles") int removedFiles,
            @Param("removedPaths") List<String> removedPaths);

    int copyExplanations(@Param("analysisId") long analysisId);

    List<BaseLinks.CopiedLink> findReusableLinks(@Param("analysisId") long analysisId);

    List<Long> findBaseConceptIds(@Param("analysisId") long analysisId);

    int insertCopiedLinks(
            @Param("analysisId") long analysisId,
            @Param("links") List<BaseLinks.CopiedLink> links,
            @Param("limit") int limit);

    int markNewInVersion(
            @Param("analysisId") long analysisId,
            @Param("baseConceptIds") Set<Long> baseConceptIds);

    ChangesHeader findChangesHeader(@Param("analysisId") long analysisId);

    ChangeCounts countChanges(@Param("analysisId") long analysisId);

    List<AnalysisChangesResponse.ChangedFile> findChangedFiles(
            @Param("analysisId") long analysisId);

    List<AnalysisChangesResponse.NewConcept> findNewConcepts(@Param("analysisId") long analysisId);

    boolean baseAvailable(@Param("analysisId") long analysisId);

    List<ChangedPath> findChangedSelectedFiles(
            @Param("analysisId") long analysisId, @Param("limit") int limit);
}
