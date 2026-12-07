package com.vibenote.team;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.team.TeamProjectUnderstandingCalculator.Member;
import com.vibenote.team.domain.MemberActivity;
import com.vibenote.team.domain.TeamMember;
import com.vibenote.team.domain.TeamProject;
import com.vibenote.team.dto.CorrectCountResponse;
import com.vibenote.team.dto.OwnershipMapResponse;
import com.vibenote.team.dto.TeamChallengeResponse;
import com.vibenote.team.dto.TeamMemberStatusResponse;
import com.vibenote.team.dto.TeamProjectMemberResponse;
import com.vibenote.team.dto.TeamProjectRefResponse;
import com.vibenote.team.dto.TeamStatusResponse;
import com.vibenote.team.dto.TeamStatusSummaryResponse;
import com.vibenote.user.UserService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 팀 현황 (WP-10). 순위표가 아니라 "팀이 이 코드를 얼마나 함께 이해하고 있나"를 보인다: 기간 요약, 멤버 행(팀장 → 가입 순), 고른 팀 프로젝트의 담당 지도.
 *
 * <p>공개 수준(WP-1 T1): 개인 값은 본인과 DETAIL만 주고, 팀 합계는 HIDDEN(본인 포함)만 뺀다. 판단 순서: 401 → 404 TEAM_404 → 400
 * 검증(days·projectId) → 404 TEAM_016.
 */
@Service
public class TeamStatusService {

    static final List<Integer> DAYS = List.of(7, 30);
    static final int DEFAULT_DAYS = 7;
    static final String DAYS_INVALID = "기간은 7일 또는 30일만 고를 수 있습니다.";
    static final String PROJECT_INVALID = "팀 프로젝트 ID는 1 이상의 숫자여야 합니다.";

    private final TeamMapper teamMapper;
    private final TeamProjectMapper teamProjectMapper;
    private final TeamStatusMapper teamStatusMapper;
    private final TeamChallengeService teamChallengeService;
    private final UserService userService;
    private final Clock clock;

    public TeamStatusService(
            TeamMapper teamMapper,
            TeamProjectMapper teamProjectMapper,
            TeamStatusMapper teamStatusMapper,
            TeamChallengeService teamChallengeService,
            UserService userService,
            Clock clock) {
        this.teamMapper = teamMapper;
        this.teamProjectMapper = teamProjectMapper;
        this.teamStatusMapper = teamStatusMapper;
        this.teamChallengeService = teamChallengeService;
        this.userService = userService;
        this.clock = clock;
    }

    /**
     * 팀 현황 (AC1~AC7). {@code days}·{@code projectId}는 문자열로 받아 멤버 확인 뒤에 검증한다 (형식이 틀려도 남의 팀이면 404가
     * 먼저다).
     */
    @Transactional(readOnly = true)
    public TeamStatusResponse status(long teamId, long userId, String days, String projectId) {
        userService.getActiveMember(userId);
        if (teamMapper.findById(teamId) == null || teamMapper.findRole(teamId, userId) == null) {
            throw new BusinessException(ErrorCode.TEAM_404);
        }
        int period = parseDays(days);
        Long teamProjectId = parseProjectId(projectId);
        TeamProject project = null;
        if (teamProjectId != null) {
            project = teamProjectMapper.findInTeam(teamId, teamProjectId);
            if (project == null) {
                throw new BusinessException(ErrorCode.TEAM_016);
            }
        }

        LocalDate to = LocalDate.now(clock);
        LocalDate from = to.minusDays(period - 1L);
        List<TeamMember> teamMembers = teamMapper.findMembers(teamId);
        Map<Long, MemberActivity> activityByUser = new HashMap<>();
        for (MemberActivity a : teamStatusMapper.findActivities(teamId, from, to)) {
            activityByUser.put(a.userId(), a);
        }

        TeamStatusSummaryResponse summary = summary(teamId, userId, teamMembers, activityByUser);
        List<TeamProjectRefResponse> projects =
                teamProjectMapper.findByTeam(teamId).stream()
                        .map(p -> new TeamProjectRefResponse(p.getId(), p.getName()))
                        .toList();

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
        Map<Long, TeamProjectMemberResponse> understandingByUser = new HashMap<>();
        Map<Long, List<String>> ownedByUser = Map.of();
        OwnershipMapResponse map = null;
        if (project != null) {
            TeamProjectSnapshot snapshot =
                    TeamProjectSnapshot.load(teamProjectMapper, teamId, project);
            ownedByUser = snapshot.ownedByUser();
            TeamProjectUnderstandingCalculator.calculate(
                            members,
                            snapshot.baseByUser(),
                            snapshot.questions(),
                            snapshot.answers(),
                            ownedByUser,
                            List.of(),
                            userId)
                    .members()
                    .forEach(row -> understandingByUser.put(row.userId(), row));
            map =
                    new OwnershipMapResponse(
                            TeamStatusCalculator.folders(
                                    members,
                                    userId,
                                    ownedByUser,
                                    snapshot.baseByUser(),
                                    snapshot.questions(),
                                    snapshot.answers(),
                                    snapshot.missingByUser()));
        }

        Map<Long, List<String>> owned = ownedByUser;
        List<TeamMemberStatusResponse> rows =
                teamMembers.stream()
                        .map(
                                m ->
                                        row(
                                                m,
                                                userId,
                                                activityByUser.get(m.getUserId()),
                                                owned.getOrDefault(m.getUserId(), List.of()),
                                                understandingByUser.get(m.getUserId())))
                        .toList();
        return new TeamStatusResponse(
                period, from, to, summary, projects, teamProjectId, rows, map);
    }

    private TeamStatusSummaryResponse summary(
            long teamId,
            long userId,
            List<TeamMember> teamMembers,
            Map<Long, MemberActivity> activityByUser) {
        int counted = 0, analyses = 0, quizzes = 0, reviews = 0, due = 0, done = 0;
        for (TeamMember m : teamMembers) {
            if (!m.getShareLevel().countsInTeam()) continue;
            counted++;
            MemberActivity a = activityByUser.get(m.getUserId());
            if (a == null) continue;
            analyses += a.analysisCount();
            quizzes += a.quizCount();
            reviews += a.reviewCount();
            due += a.reviewDue();
            done += a.reviewDone();
        }
        List<TeamChallengeResponse> ongoing =
                teamChallengeService.list(teamId, userId, null).stream()
                        .filter(c -> c.status() == TeamChallengeStatus.ONGOING)
                        .toList();
        return new TeamStatusSummaryResponse(
                teamMembers.size(),
                counted,
                analyses,
                quizzes,
                reviews,
                due,
                done,
                due == 0 ? null : (int) Math.round(done * 100.0 / due),
                ongoing.size(),
                (int) ongoing.stream().filter(TeamChallengeResponse::achieved).count());
    }

    private static TeamMemberStatusResponse row(
            TeamMember m,
            long viewerId,
            MemberActivity activity,
            List<String> ownedPaths,
            TeamProjectMemberResponse understanding) {
        boolean me = m.getUserId() == viewerId;
        boolean visible = me || m.getShareLevel() == ShareLevel.DETAIL;
        boolean show = visible && activity != null;
        CorrectCountResponse mine = visible && understanding != null ? understanding.mine() : null;
        CorrectCountResponse notMine =
                visible && understanding != null ? understanding.notMine() : null;
        return new TeamMemberStatusResponse(
                m.getUserId(),
                m.getNickname(),
                m.getRole(),
                m.getShareLevel(),
                me,
                ownedPaths,
                show ? activity.lastStudyDate() : null,
                show ? activity.quizCount() : null,
                show ? activity.reviewCount() : null,
                show ? activity.interviewAnswerCount() : null,
                mine,
                notMine);
    }

    private static int parseDays(String days) {
        if (days == null) return DEFAULT_DAYS;
        try {
            int value = Integer.parseInt(days.strip());
            if (DAYS.contains(value)) return value;
        } catch (NumberFormatException ignored) {
            // 아래에서 400
        }
        throw new BusinessException(ErrorCode.COMMON_400, Map.of("days", DAYS_INVALID));
    }

    private static Long parseProjectId(String projectId) {
        if (projectId == null || projectId.isBlank()) return null;
        try {
            long value = Long.parseLong(projectId.strip());
            if (value >= 1) return value;
        } catch (NumberFormatException ignored) {
            // 아래에서 400
        }
        throw new BusinessException(ErrorCode.COMMON_400, Map.of("projectId", PROJECT_INVALID));
    }
}
