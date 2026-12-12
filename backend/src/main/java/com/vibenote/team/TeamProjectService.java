package com.vibenote.team;

import com.vibenote.analysis.fetch.InvalidRepositoryUrlException;
import com.vibenote.analysis.fetch.RepositoryUrl;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.job.JobTeamService;
import com.vibenote.job.dto.TeamJobResponse;
import com.vibenote.team.TeamProjectUnderstandingCalculator.Member;
import com.vibenote.team.TeamProjectUnderstandingCalculator.Result;
import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.QuestionNcsUnit;
import com.vibenote.team.domain.Team;
import com.vibenote.team.domain.TeamMember;
import com.vibenote.team.domain.TeamProject;
import com.vibenote.team.dto.CreateTeamProjectRequest;
import com.vibenote.team.dto.OwnershipResponse;
import com.vibenote.team.dto.TeamProjectCreatedResponse;
import com.vibenote.team.dto.TeamProjectCreatorResponse;
import com.vibenote.team.dto.TeamProjectDetailResponse;
import com.vibenote.team.dto.TeamProjectMeResponse;
import com.vibenote.team.dto.TeamProjectMemberResponse;
import com.vibenote.team.dto.TeamProjectParticipationResponse;
import com.vibenote.team.dto.TeamProjectSummaryResponse;
import com.vibenote.team.dto.UpdateOwnershipRequest;
import com.vibenote.user.UserService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 팀 프로젝트·담당 폴더·레이어별 이해도 (T-1a). 팀장이 팀에 저장소를 등록하고(팀당 {@value #MAX_PROJECTS}개), 팀원은 각자 기존 분석 요청 API로
 * 자기 수준의 분석을 만든 뒤 담당 폴더를 고른다. 분석 권한 규칙은 바꾸지 않는다.
 *
 * <p>판단 순서: 401(탈퇴 회원) → 404 TEAM_404(없는 팀·멤버가 아닌 팀) → 403 TEAM_403(팀장 전용, 형식 검증보다 먼저) → 400 검증 →
 * 404 TEAM_016 → 409.
 */
@Service
public class TeamProjectService {

    static final int MAX_PROJECTS = 3;

    private final TeamMapper teamMapper;
    private final TeamProjectMapper teamProjectMapper;
    private final UserService userService;
    private final JobTeamService jobTeamService;
    private final Clock clock;

    public TeamProjectService(
            TeamMapper teamMapper,
            TeamProjectMapper teamProjectMapper,
            UserService userService,
            JobTeamService jobTeamService,
            Clock clock) {
        this.teamMapper = teamMapper;
        this.teamProjectMapper = teamProjectMapper;
        this.userService = userService;
        this.jobTeamService = jobTeamService;
        this.clock = clock;
    }

    /**
     * 저장소를 등록한다 (AC1·AC2). 잠금 순서는 {@link TeamService}와 같이 users → teams이고, 팀 행을 잠근 뒤 중복·상한을 본다. 같은
     * 주소가 동시에 들어오면 유니크 키가 막고 TEAM_014로 바꾼다.
     */
    @Transactional
    public TeamProjectCreatedResponse create(
            long teamId, long userId, CreateTeamProjectRequest request) {
        userService.lockActiveMember(userId);
        requireOwner(teamMapper.findByIdForUpdate(teamId), teamId, userId);
        RepositoryUrl repository = parse(request == null ? null : request.sourceUrl());
        String sourceUrl = repository.normalized();
        if (teamProjectMapper.existsByUrl(teamId, sourceUrl)) {
            throw new BusinessException(ErrorCode.TEAM_014);
        }
        if (teamProjectMapper.countByTeam(teamId) >= MAX_PROJECTS) {
            throw new BusinessException(ErrorCode.TEAM_015);
        }
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        try {
            teamProjectMapper.insert(teamId, sourceUrl, repository.name(), userId, now);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.TEAM_014);
        }
        TeamProject saved =
                teamProjectMapper.findInTeam(
                        teamId, teamProjectMapper.findIdByUrl(teamId, sourceUrl));
        return new TeamProjectCreatedResponse(
                saved.getId(), saved.getName(), saved.getSourceUrl(), offset(saved.getCreatedAt()));
    }

    /** 등록 최신순 목록 (AC3). */
    @Transactional(readOnly = true)
    public List<TeamProjectSummaryResponse> list(long teamId, long userId) {
        userService.getActiveMember(userId);
        requireRole(teamMapper.findById(teamId), teamId, userId);
        int memberCount = teamMapper.countMembers(teamId);
        return teamProjectMapper.findByTeam(teamId).stream()
                .map(
                        p ->
                                new TeamProjectSummaryResponse(
                                        p.getId(),
                                        p.getName(),
                                        p.getSourceUrl(),
                                        new TeamProjectCreatorResponse(
                                                p.getCreatedBy(), p.getCreatedByNickname()),
                                        offset(p.getCreatedAt()),
                                        memberCount,
                                        p.getAnalyzedMemberCount()))
                .toList();
    }

    /** 멤버마다 기준 분석과 자기 최근 풀이로 레이어별·내 담당별·능력단위별(K-2b) 이해도를 계산한다 (AC7·AC8). */
    @Transactional(readOnly = true)
    public TeamProjectDetailResponse detail(long teamId, long userId, long teamProjectId) {
        userService.getActiveMember(userId);
        requireRole(teamMapper.findById(teamId), teamId, userId);
        TeamProject project = requireProject(teamId, teamProjectId);

        List<TeamMember> teamMembers = teamMapper.findMembers(teamId);
        List<Member> members =
                teamMembers.stream()
                        .map(
                                m ->
                                        new Member(
                                                m.getUserId(),
                                                m.getNickname(),
                                                m.getRole(),
                                                m.getShareLevel()))
                        .toList();
        TeamProjectSnapshot snapshot = TeamProjectSnapshot.load(teamProjectMapper, teamId, project);
        Map<Long, BaseAnalysis> baseByUser = snapshot.baseByUser();
        List<BaseAnalysis> withQuiz = snapshot.withQuiz();
        List<QuestionNcsUnit> questionNcsUnits =
                withQuiz.isEmpty()
                        ? List.of()
                        : teamProjectMapper.findQuestionNcsUnits(
                                withQuiz.stream().map(BaseAnalysis::getQuizId).toList());

        Result result =
                TeamProjectUnderstandingCalculator.calculate(
                        members,
                        baseByUser,
                        snapshot.questions(),
                        snapshot.answers(),
                        snapshot.ownedByUser(),
                        questionNcsUnits,
                        userId);
        BaseAnalysis mine = baseByUser.get(userId);

        // WP-8 AC14·AC15: 직무 분포는 팀 합계와 같이 HIDDEN만 빼고, 멤버 행의 희망 직무는 본인·DETAIL만 보인다
        Map<Long, TeamMember> memberById = new HashMap<>();
        teamMembers.forEach(m -> memberById.put(m.getUserId(), m));
        List<TeamMember> counted =
                teamMembers.stream().filter(m -> m.getShareLevel().countsInTeam()).toList();
        List<TeamJobResponse> jobs =
                jobTeamService.distribution(
                        counted.stream().map(TeamMember::getDesiredJob).toList(),
                        counted.stream()
                                .map(m -> baseByUser.get(m.getUserId()))
                                .filter(java.util.Objects::nonNull)
                                .map(BaseAnalysis::getAnalysisId)
                                .toList());
        List<TeamProjectMemberResponse> memberRows =
                result.members().stream()
                        .map(
                                row -> {
                                    TeamMember m = memberById.get(row.userId());
                                    boolean visible =
                                            row.userId() == userId
                                                    || m.getShareLevel() == ShareLevel.DETAIL;
                                    return row.withDesiredJob(visible ? m.getDesiredJob() : null)
                                            .withMissingPaths(snapshot.missingPaths(row.userId()));
                                })
                        .toList();
        return new TeamProjectDetailResponse(
                project.getId(),
                project.getName(),
                project.getSourceUrl(),
                offset(project.getCreatedAt()),
                members.size(),
                result.analyzedMemberCount(),
                result.solvedMemberCount(),
                result.modules(),
                memberRows,
                new TeamProjectMeResponse(
                        userId,
                        mine == null ? null : mine.getAnalysisId(),
                        teamProjectMapper.isParticipating(teamProjectId, userId)),
                result.ncsUnits(),
                jobs,
                result.totalsHidden());
    }

    /**
     * 내 분석을 이 팀 프로젝트에 연결한다 (WP-1 V1 AC10). 그때부터 이 저장소의 내 최신 DONE 분석(공개 여부 무관)이 기준 분석이다. 멱등이고,
     * {@link #updateOwnership}처럼 users → teams 순서로 잠가 내보내기와 겹쳐 떠난 회원의 행이 남지 않게 한다.
     */
    @Transactional
    public TeamProjectParticipationResponse participate(
            long teamId, long userId, long teamProjectId) {
        userService.lockActiveMember(userId);
        requireRole(teamMapper.findByIdForUpdate(teamId), teamId, userId);
        requireProject(teamId, teamProjectId);
        teamProjectMapper.insertParticipation(
                teamProjectId, userId, LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        return new TeamProjectParticipationResponse(true);
    }

    /** 내 분석 연결을 끈다 (WP-1 AC10). 멱등이다. */
    @Transactional
    public void leaveProject(long teamId, long userId, long teamProjectId) {
        userService.lockActiveMember(userId);
        requireRole(teamMapper.findByIdForUpdate(teamId), teamId, userId);
        requireProject(teamId, teamProjectId);
        teamProjectMapper.deleteParticipation(teamProjectId, userId);
    }

    /** 팀 프로젝트와 담당 폴더(FK CASCADE)를 지운다. 팀원들의 분석·풀이는 그대로다 (AC4). */
    @Transactional
    public void delete(long teamId, long userId, long teamProjectId) {
        // 잠금 읽기로 시작해 스냅샷이 팀 잠금 뒤에 잡히게 한다 (기다리는 동안 넘겨진 팀장을 옛 팀장으로 보지 않게, WP-3 리뷰)
        userService.lockActiveMember(userId);
        requireOwner(teamMapper.findByIdForUpdate(teamId), teamId, userId);
        requireProject(teamId, teamProjectId);
        teamProjectMapper.delete(teamProjectId);
    }

    /**
     * 내 담당 폴더를 보낸 목록으로 통째로 바꾼다 (AC5·AC6). 회원 행과 팀 행을 users → teams 순서로 잠가 같은 회원의 동시 요청, 팀장의 내보내기·팀
     * 프로젝트 삭제와 순서대로 처리한다. 내 기준 분석이 있으면 각 폴더 아래 파일이 그 분석에 있어야 한다 (WP-10 T7 AC8, 없으면 형식만 본다).
     */
    @Transactional
    public OwnershipResponse updateOwnership(
            long teamId, long userId, long teamProjectId, UpdateOwnershipRequest request) {
        userService.lockActiveMember(userId);
        // 팀 행도 잠가 내보내기·팀 프로젝트 삭제와 겹치지 않게 한다 (떠난 회원의 행이 남거나 FK 위반 500이 나지 않게)
        requireRole(teamMapper.findByIdForUpdate(teamId), teamId, userId);
        List<String> paths = OwnershipPaths.normalize(request == null ? null : request.paths());
        TeamProject project = requireProject(teamId, teamProjectId);
        requireInBaseAnalysis(teamId, userId, project, paths);
        teamProjectMapper.deleteOwnershipsOf(teamProjectId, userId);
        if (!paths.isEmpty()) {
            teamProjectMapper.insertOwnerships(teamProjectId, userId, paths);
        }
        return new OwnershipResponse(paths);
    }

    private void requireInBaseAnalysis(
            long teamId, long userId, TeamProject project, List<String> paths) {
        if (paths.isEmpty()) return;
        BaseAnalysis mine =
                teamProjectMapper
                        .findBaseAnalyses(teamId, project.getId(), project.getSourceUrl())
                        .stream()
                        .filter(b -> b.getUserId() == userId)
                        .findFirst()
                        .orElse(null);
        if (mine == null) return;
        List<String> missing = teamProjectMapper.findPathsWithoutFiles(mine.getAnalysisId(), paths);
        if (!missing.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.COMMON_400,
                    Map.of(
                            OwnershipPaths.FIELD,
                            OwnershipPaths.NOT_IN_ANALYSIS + String.join(", ", missing)));
        }
    }

    private static RepositoryUrl parse(String sourceUrl) {
        try {
            return RepositoryUrl.parse(sourceUrl);
        } catch (InvalidRepositoryUrlException e) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("sourceUrl", e.getMessage()));
        }
    }

    private TeamProject requireProject(long teamId, long teamProjectId) {
        TeamProject project = teamProjectMapper.findInTeam(teamId, teamProjectId);
        if (project == null) {
            throw new BusinessException(ErrorCode.TEAM_016);
        }
        return project;
    }

    private TeamRole requireRole(Team team, long teamId, long userId) {
        TeamRole role = team == null ? null : teamMapper.findRole(teamId, userId);
        if (role == null) {
            throw new BusinessException(ErrorCode.TEAM_404);
        }
        return role;
    }

    private void requireOwner(Team team, long teamId, long userId) {
        if (requireRole(team, teamId, userId) != TeamRole.OWNER) {
            throw new BusinessException(ErrorCode.TEAM_403);
        }
    }

    private static OffsetDateTime offset(LocalDateTime at) {
        return at.atZone(ClockConfig.ZONE).toOffsetDateTime();
    }
}
