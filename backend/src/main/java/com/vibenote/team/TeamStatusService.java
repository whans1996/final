package com.vibenote.team;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.team.TeamProjectUnderstandingCalculator.Member;
import com.vibenote.team.domain.DayScore;
import com.vibenote.team.domain.MemberActivity;
import com.vibenote.team.domain.MemberDay;
import com.vibenote.team.domain.TeamMember;
import com.vibenote.team.domain.TeamProject;
import com.vibenote.team.dto.CorrectCountResponse;
import com.vibenote.team.dto.MemberStatusResponse;
import com.vibenote.team.dto.MemberWeekResponse;
import com.vibenote.team.dto.OwnershipMapResponse;
import com.vibenote.team.dto.TeamChallengeResponse;
import com.vibenote.team.dto.TeamMemberStatusResponse;
import com.vibenote.team.dto.TeamProjectMemberResponse;
import com.vibenote.team.dto.TeamProjectRefResponse;
import com.vibenote.team.dto.TeamStatusResponse;
import com.vibenote.team.dto.TeamStatusSummaryResponse;
import com.vibenote.team.dto.TeamWeekResponse;
import com.vibenote.user.UserService;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    static final int DRAWER_WEEKS = 4;

    /** 팀 현황 주간 추이 주 수 (AU-1 AC50) */
    static final int WEEKLY_WEEKS = 4;

    static final int WEAK_CONCEPTS = 3;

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
        List<TeamWeekResponse> weekly = summary.totalsHidden() ? null : weekly(teamId, teamMembers);
        return new TeamStatusResponse(
                period, from, to, summary, projects, teamProjectId, rows, map, weekly);
    }

    /**
     * 멤버 상세 서랍 (AC27): 이번 주를 포함한 최근 4주(KST 월요일 시작, 오래된 순) 주별 정답·문항 수와 그 기간 오답이 많은 개념 3개. 남의 것은 공개
     * 수준 DETAIL일 때만 (WP-1 T1과 같은 규칙). 판단 순서: TEAM_404 → TEAM_005 → TEAM_023.
     */
    @Transactional(readOnly = true)
    public MemberStatusResponse memberStatus(long teamId, long userId, long targetId) {
        userService.getActiveMember(userId);
        if (teamMapper.findById(teamId) == null || teamMapper.findRole(teamId, userId) == null) {
            throw new BusinessException(ErrorCode.TEAM_404);
        }
        TeamMember target =
                teamMapper.findMembers(teamId).stream()
                        .filter(m -> m.getUserId() == targetId)
                        .findFirst()
                        .orElseThrow(() -> new BusinessException(ErrorCode.TEAM_005));
        if (targetId != userId && target.getShareLevel() != ShareLevel.DETAIL) {
            throw new BusinessException(ErrorCode.TEAM_023);
        }
        LocalDate thisMonday =
                LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate from = thisMonday.minusWeeks(DRAWER_WEEKS - 1L);
        LocalDate to = thisMonday.plusDays(6);
        int[] correct = new int[DRAWER_WEEKS];
        int[] total = new int[DRAWER_WEEKS];
        for (DayScore day : teamStatusMapper.findDayScores(targetId, from, to)) {
            int week = (int) (ChronoUnit.DAYS.between(from, day.day()) / 7);
            correct[week] += day.correct();
            total[week] += day.total();
        }
        List<MemberWeekResponse> weeks = new ArrayList<>();
        for (int i = 0; i < DRAWER_WEEKS; i++) {
            LocalDate start = from.plusWeeks(i);
            weeks.add(new MemberWeekResponse(start, start.plusDays(6), correct[i], total[i]));
        }
        return new MemberStatusResponse(
                weeks, teamStatusMapper.findWeakConcepts(targetId, from, to, WEAK_CONCEPTS));
    }

    /** 이번 주를 포함한 최근 4주(KST 월요일 시작, 오래된 순) 팀 퀴즈·복습 수 (AU-1 AC50). 요약처럼 숨김 멤버는 세지 않는다. */
    private List<TeamWeekResponse> weekly(long teamId, List<TeamMember> teamMembers) {
        LocalDate thisMonday =
                LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate from = thisMonday.minusWeeks(WEEKLY_WEEKS - 1L);
        Set<Long> counted = new HashSet<>();
        for (TeamMember m : teamMembers) {
            if (m.getShareLevel().countsInTeam()) counted.add(m.getUserId());
        }
        int[] quiz = new int[WEEKLY_WEEKS];
        int[] review = new int[WEEKLY_WEEKS];
        for (MemberDay d : teamStatusMapper.findMemberDays(teamId, from, LocalDate.now(clock))) {
            if (!counted.contains(d.userId())) continue;
            int week = (int) (ChronoUnit.DAYS.between(from, d.day()) / 7);
            quiz[week] += d.quiz();
            review[week] += d.review();
        }
        List<TeamWeekResponse> weeks = new ArrayList<>();
        for (int i = 0; i < WEEKLY_WEEKS; i++) {
            weeks.add(new TeamWeekResponse(from.plusWeeks(i), quiz[i], review[i]));
        }
        return weeks;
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
        boolean hidden =
                TeamTotals.reversible(
                        teamMembers, userId, TeamMember::getUserId, TeamMember::getShareLevel);
        return new TeamStatusSummaryResponse(
                teamMembers.size(),
                counted,
                hidden ? null : analyses,
                hidden ? null : quizzes,
                hidden ? null : reviews,
                hidden ? null : due,
                hidden ? null : done,
                hidden || due == 0 ? null : (int) Math.round(done * 100.0 / due),
                ongoing.size(),
                (int) ongoing.stream().filter(TeamChallengeResponse::achieved).count(),
                hidden);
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
