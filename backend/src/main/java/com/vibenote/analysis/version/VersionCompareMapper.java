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

    // ── WP-11 K3 고른 기준과 비교 (AC16·AC17) ──

    /** 같은 프로젝트에서 이 분석보다 먼저 요청한 같은 회원의 DONE·미삭제 분석, 최신순. */
    List<BaseCandidate> findBaseCandidates(@Param("analysisId") long analysisId);

    /** 고른 기준 분석의 버전 정보 (removed 값은 null). */
    ChangesHeader findVersionHeaderOf(@Param("baseAnalysisId") long baseAnalysisId);

    /** 인덱스 전체 파일의 경로·해시·선별·역할. */
    List<CompareFile> findCompareFiles(@Param("analysisId") long analysisId);

    /** 이 분석에 연결된 개념 중 기준 분석에 없는 것 (숨긴 카드 제외). */
    List<AnalysisChangesResponse.NewConcept> findNewConceptsAgainst(
            @Param("analysisId") long analysisId, @Param("baseAnalysisId") long baseAnalysisId);

    /** 경로(대소문자 구분)가 같은 파일의 원문. 없으면 null. */
    String findContentByPath(@Param("analysisId") long analysisId, @Param("path") String path);
}
