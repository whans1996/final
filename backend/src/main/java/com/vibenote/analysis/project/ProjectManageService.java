package com.vibenote.analysis.project;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.project.dto.ProjectDetailResponse;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 프로젝트 삭제·합치기 (docs/specs/WP-11-qa-search.md U16 AC6~AC10). 분석 삭제는 F-19와 같은 {@link
 * AnalysisService#delete}를 쓰므로 AnalysisService가 기대는 {@link ProjectService}와 나눠 둔다 (순환 의존 방지). 분석
 * 요청과 같이 회원 행을 먼저 잠가 그 사이에 새 분석이 붙지 않게 한다.
 */
@Service
public class ProjectManageService {

    /** 번호를 다시 매기기 전에 기존 번호를 비켜 둘 값. 유니크 키 (project_id, number)가 중간에 겹치지 않게 한다. */
    static final int RENUMBER_OFFSET = 1_000_000;

    private final ProjectMapper projectMapper;
    private final ProjectService projectService;
    private final AnalysisService analysisService;
    private final UserService userService;
    private final Clock clock;

    public ProjectManageService(
            ProjectMapper projectMapper,
            ProjectService projectService,
            AnalysisService analysisService,
            UserService userService,
            Clock clock) {
        this.projectMapper = projectMapper;
        this.projectService = projectService;
        this.analysisService = analysisService;
        this.userService = userService;
        this.clock = clock;
    }

    /** 프로젝트 안 분석을 모두 F-19처럼 지운다 (AC6). 하나라도 진행 중이면 아무것도 지우지 않고 409 (AC7). */
    @Transactional
    public void delete(long userId, long projectId) {
        userService.lockActiveMember(userId);
        requireVisible(projectId, userId);
        requireNotRunning(projectId);
        for (long analysisId : projectMapper.findLiveAnalysisIds(projectId)) {
            analysisService.delete(userId, analysisId);
        }
    }

    /**
     * source의 분석·버전을 target으로 옮긴다 (AC9). 같은 커밋 버전이 target에 있으면 그 버전으로 분석을 옮기고 source 버전은 지운다.
     * target의 버전 번호는 만든 시각 순으로 1부터 다시 매기고, 비게 된 source 프로젝트 행은 지운다.
     */
    @Transactional
    public ProjectDetailResponse merge(long userId, long sourceId, long targetId) {
        if (sourceId == targetId) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("targetProjectId", "같은 프로젝트와는 합칠 수 없습니다."));
        }
        userService.lockActiveMember(userId);
        requireVisible(sourceId, userId);
        requireVisible(targetId, userId);
        requireNotRunning(sourceId);
        requireNotRunning(targetId);
        projectMapper.lockOwned(Math.min(sourceId, targetId), userId);
        projectMapper.lockOwned(Math.max(sourceId, targetId), userId);

        for (ProjectVersion version : projectMapper.findAllVersions(sourceId)) {
            Long same =
                    version.getCommitSha() == null
                            ? null
                            : projectMapper
                                    .findVersionIdByCommit(targetId, version.getCommitSha())
                                    .orElse(null);
            if (same == null) {
                projectMapper.moveVersion(version.getId(), targetId, RENUMBER_OFFSET);
            } else {
                projectMapper.repointVersion(version.getId(), same);
                projectMapper.deleteVersion(version.getId());
            }
        }
        projectMapper.moveAnalyses(sourceId, targetId);
        projectMapper.offsetVersionNumbers(targetId, RENUMBER_OFFSET * 2);
        projectMapper.renumberVersions(targetId);
        projectMapper.deleteProject(sourceId);
        projectMapper.touch(targetId, LocalDateTime.now(clock));
        return projectService.getDetail(userId, targetId);
    }

    private void requireVisible(long projectId, long userId) {
        if (projectMapper.findVisible(projectId, userId).isEmpty()) {
            throw new BusinessException(ErrorCode.PROJECT_404);
        }
    }

    private void requireNotRunning(long projectId) {
        if (projectMapper.countRunningAnalyses(projectId) > 0) {
            throw new BusinessException(ErrorCode.PROJECT_409);
        }
    }
}
