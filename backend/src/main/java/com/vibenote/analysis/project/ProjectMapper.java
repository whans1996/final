package com.vibenote.analysis.project;

import com.vibenote.analysis.domain.Analysis;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** projects·project_versions (P-1a). SQL은 mapper/analysis/ProjectMapper.xml. */
@Mapper
public interface ProjectMapper {

    void insert(Project project);

    /** 내 프로젝트를 잠근다. 같은 프로젝트의 버전 번호를 차례로 정하려는 것이다. */
    Optional<Project> lockOwned(@Param("id") long id, @Param("userId") long userId);

    /** 프로젝트를 잠근다 (FETCHING 버전 정하기, 회원 확인 없음). */
    Optional<Long> lock(@Param("id") long id);

    /** 주소·브랜치·폴더 조합이 같은 내 프로젝트 (WP-4 AC23). */
    Optional<Project> findByUrl(
            @Param("userId") long userId,
            @Param("sourceUrl") String sourceUrl,
            @Param("sourceRef") String sourceRef,
            @Param("sourceSubdir") String sourceSubdir);

    /** 그 프로젝트의 다음 버전 번호 (최대 + 1, 처음이면 1). 호출자가 프로젝트 행을 잠근 뒤 부른다. */
    int nextVersionNumber(@Param("projectId") long projectId);

    void insertVersion(ProjectVersion version);

    Optional<Long> findVersionIdByCommit(
            @Param("projectId") long projectId, @Param("commitSha") String commitSha);

    // ── 프로젝트 API (AC6~AC10). "보이는 프로젝트" = 내 프로젝트이고 삭제하지 않은 분석이 하나 이상 있음 ──

    Optional<Project> findVisible(@Param("id") long id, @Param("userId") long userId);

    /** 보이는 내 프로젝트를 마지막 분석 요청 최신순으로 (AC6). */
    List<ProjectListRow> findVisibleByUser(
            @Param("userId") long userId, @Param("size") int size, @Param("offset") long offset);

    long countVisibleByUser(@Param("userId") long userId);

    /** 삭제하지 않은 분석이 붙은 버전만, 프로젝트별 번호 내림차순. */
    List<ProjectVersion> findLiveVersions(@Param("projectIds") List<Long> projectIds);

    /** 삭제하지 않은 분석의 (projectId, level) 중복 없이. */
    List<Analysis> findLiveLevels(@Param("projectIds") List<Long> projectIds);

    /** 삭제하지 않은 분석 (요청 최신순). id·버전·수준·상태·퀴즈 상태·제목·요청 시각만 채운다. */
    List<Analysis> findLiveAnalyses(@Param("projectId") long projectId);

    /** 분석한 최신 커밋: 커밋 정보가 있고 삭제하지 않은 분석이 붙은 버전 중 번호가 가장 큰 것 (AC9). */
    Optional<String> findAnalyzedSha(@Param("projectId") long projectId);

    void updateName(
            @Param("id") long id,
            @Param("name") String name,
            @Param("updatedAt") LocalDateTime updatedAt);

    /** 배지 조회 결과 저장 (AC10). 실패면 커밋 필드가 모두 null이고 {@code checkedAt}만 채운다. */
    void updateLatestCommit(
            @Param("id") long id,
            @Param("sha") String sha,
            @Param("message") String message,
            @Param("committedAt") LocalDateTime committedAt,
            @Param("checkedAt") LocalDateTime checkedAt);

    // ── WP-11 U16 삭제·합치기 (AC6~AC10) ──

    /** 지우지 않은 분석 id. */
    List<Long> findLiveAnalysisIds(@Param("projectId") long projectId);

    /** 지우지 않았고 진행 중(QUEUED~QUIZ)인 분석 수. */
    long countRunningAnalyses(@Param("projectId") long projectId);

    /** 분석이 지워졌어도 남은 버전 전부, 번호 오름차순. */
    List<ProjectVersion> findAllVersions(@Param("projectId") long projectId);

    /** 버전을 다른 프로젝트로 옮긴다. 번호는 offset을 더해 대상 번호와 겹치지 않게 둔다. */
    void moveVersion(
            @Param("versionId") long versionId,
            @Param("projectId") long projectId,
            @Param("offset") int offset);

    /** 이 버전을 쓰는 분석의 버전·비교 기준을 다른 버전으로 바꾼다. */
    void repointVersion(@Param("fromId") long fromId, @Param("toId") long toId);

    void deleteVersion(@Param("versionId") long versionId);

    /** 지운 것을 포함해 분석 전부를 다른 프로젝트로 옮긴다. */
    void moveAnalyses(@Param("fromId") long fromId, @Param("toId") long toId);

    void offsetVersionNumbers(@Param("projectId") long projectId, @Param("offset") int offset);

    /** 버전 번호를 만든 시각(같으면 id) 순으로 1부터 다시 매긴다. */
    void renumberVersions(@Param("projectId") long projectId);

    void deleteProject(@Param("id") long id);

    void touch(@Param("id") long id, @Param("updatedAt") java.time.LocalDateTime updatedAt);
}
