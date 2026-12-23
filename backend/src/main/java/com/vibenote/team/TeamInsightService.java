package com.vibenote.team;

import com.vibenote.analysis.fetch.InvalidRepositoryUrlException;
import com.vibenote.analysis.fetch.RepositoryUrl;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.job.career.CareerGoalService;
import com.vibenote.team.TeamInsightCalculator.MemberState;
import com.vibenote.team.TeamInsightCalculator.Result;
import com.vibenote.team.TeamInsightCalculator.Tally;
import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.FileAuthorRow;
import com.vibenote.team.domain.InsightFlowExplanation;
import com.vibenote.team.domain.InsightFlowStep;
import com.vibenote.team.domain.InsightQuestion;
import com.vibenote.team.domain.NewFileAuthor;
import com.vibenote.team.domain.ParticipantLogin;
import com.vibenote.team.domain.Team;
import com.vibenote.team.domain.TeamMember;
import com.vibenote.team.domain.TeamProject;
import com.vibenote.team.dto.FileAuthorResponse;
import com.vibenote.team.dto.FileAuthorsResponse;
import com.vibenote.team.dto.GithubLoginResponse;
import com.vibenote.team.dto.HeatmapCellResponse;
import com.vibenote.team.dto.ModuleAuthorshipResponse;
import com.vibenote.team.dto.MyRadarResponse;
import com.vibenote.team.dto.RadarAxisResponse;
import com.vibenote.team.dto.SaveAuthorsRequest;
import com.vibenote.team.dto.SaveFileAuthorsRequest;
import com.vibenote.team.dto.ShareDetailResponse;
import com.vibenote.team.dto.SuggestedFlowUnitResponse;
import com.vibenote.team.dto.TeamAuthorsMeResponse;
import com.vibenote.team.dto.TeamAuthorsResponse;
import com.vibenote.team.dto.TeamHeatmapResponse;
import com.vibenote.user.UserService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 팀 프로젝트 히트맵·개인 레이더·자세히 공유·작성 × 이해 지도 (FR-1h, docs/specs/FR-1-flow-redesign.md 2.8절). 이해 재료는 T-1a와
 * 같은 기준 분석(참여를 켠 멤버)의 퀴즈 문항별 마지막 답과 흐름 단원 설명 통과 여부다.
 *
 * <p>판단 순서는 {@link TeamProjectService}와 같다: 401 → 404 TEAM_404 → 403 → 400 검증 → 404 TEAM_016 → 409.
 * GitHub 호출은 트랜잭션 밖에서 한다 (읽기 → 호출 → 쓰기).
 */
@Service
public class TeamInsightService {

    /** 작성자를 불러오는 핵심 파일 상한 (AC92, 토큰이 없을 때의 GitHub 한도 60회/시의 절반). */
    static final int MAX_CORE_FILES = 30;

    static final int MAX_AUTHORS_PER_FILE = 10;
    static final String FILES_FIELD = "files";
    static final String LOGIN_FIELD = "githubLogin";

    /** GitHub 아이디 규칙: 영문·숫자·하이픈, 하이픈으로 시작·끝나거나 연속하지 않음, 1~39자. */
    private static final Pattern GITHUB_LOGIN =
            Pattern.compile("^[A-Za-z0-9](?:[A-Za-z0-9]|-(?=[A-Za-z0-9])){0,38}$");

    private final TeamMapper teamMapper;
    private final TeamProjectMapper teamProjectMapper;
    private final TeamInsightMapper insightMapper;
    private final UserService userService;
    private final CareerGoalService careerGoalService;
    private final GitHubAuthorFetcher authorFetcher;
    private final TransactionTemplate readTx;
    private final TransactionTemplate writeTx;
    private final Clock clock;

    public TeamInsightService(
            TeamMapper teamMapper,
            TeamProjectMapper teamProjectMapper,
            TeamInsightMapper insightMapper,
            UserService userService,
            CareerGoalService careerGoalService,
            GitHubAuthorFetcher authorFetcher,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.teamMapper = teamMapper;
        this.teamProjectMapper = teamProjectMapper;
        this.insightMapper = insightMapper;
        this.userService = userService;
        this.careerGoalService = careerGoalService;
        this.authorFetcher = authorFetcher;
        this.readTx = new TransactionTemplate(transactionManager);
        this.readTx.setReadOnly(true);
        this.writeTx = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    // ── AC88·AC89 히트맵 ──

    /** 이름 없는 모듈 × 영역 칸. 순위·사람 정보 없이 합계만 준다. */
    public TeamHeatmapResponse heatmap(long teamId, long userId, long teamProjectId) {
        return readTx.execute(
                tx -> {
                    Context c = load(teamId, userId, teamProjectId, false);
                    List<HeatmapCellResponse> cells = new ArrayList<>();
                    c.result()
                            .teamCells()
                            .forEach(
                                    (cell, t) ->
                                            cells.add(
                                                    new HeatmapCellResponse(
                                                            cell.module(),
                                                            cell.area(),
                                                            t.understood,
                                                            t.total)));
                    return new TeamHeatmapResponse(
                            Arrays.asList(TeamArea.values()),
                            cells,
                            c.result().contributorCount(),
                            c.result().hidden());
                });
    }

    // ── AC90 개인 레이더 ──

    /** 나 vs 내 목표 직무 요구선. {@code targetUserId}가 내가 아니면 403 TEAM_024 (팀 멤버 확인 뒤). */
    public MyRadarResponse radar(long teamId, long userId, long teamProjectId, long targetUserId) {
        return readTx.execute(
                tx -> {
                    if (targetUserId != userId) {
                        // 판단 순서: 401 → 404 TEAM_404 → 403 (팀 프로젝트 확인보다 먼저)
                        userService.getActiveMember(userId);
                        requireRole(teamMapper.findById(teamId), teamId, userId);
                        throw new BusinessException(ErrorCode.TEAM_024);
                    }
                    Context c = load(teamId, userId, teamProjectId, false);
                    String role = TeamRadarRoles.normalize(careerGoalService.jobRoleOf(userId));
                    MemberState mine = c.result().byUser().get(userId);
                    Map<TeamArea, Tally> byArea = mine == null ? Map.of() : mine.byArea();
                    List<RadarAxisResponse> axes = new ArrayList<>();
                    for (TeamArea area : TeamArea.values()) {
                        Tally t = byArea.getOrDefault(area, new Tally());
                        axes.add(
                                new RadarAxisResponse(
                                        area,
                                        area.label(),
                                        t.percent(),
                                        TeamRadarRoles.required(role, area),
                                        t.understood,
                                        t.total));
                    }
                    return new MyRadarResponse(
                            role,
                            TeamRadarRoles.label(role),
                            teamProjectMapper.isParticipating(teamProjectId, userId),
                            axes);
                });
    }

    // ── AC91 자세히 공유 ──

    /** 켜면 DETAIL, 끄면 SUMMARY (이미 HIDDEN이면 그대로 둔다). 기존 팀원별 상태 화면이 이 공개 수준을 따른다. */
    public ShareDetailResponse updateShareDetail(long teamId, long userId, boolean enabled) {
        return writeTx.execute(
                tx -> {
                    userService.getActiveMember(userId);
                    Team team = teamMapper.findById(teamId);
                    if (team == null || teamMapper.findRole(teamId, userId) == null) {
                        throw new BusinessException(ErrorCode.TEAM_404);
                    }
                    ShareLevel current =
                            teamMapper.findMembers(teamId).stream()
                                    .filter(m -> m.getUserId() == userId)
                                    .map(TeamMember::getShareLevel)
                                    .findFirst()
                                    .orElse(ShareLevel.SUMMARY);
                    ShareLevel next =
                            enabled
                                    ? ShareLevel.DETAIL
                                    : current == ShareLevel.HIDDEN
                                            ? ShareLevel.HIDDEN
                                            : ShareLevel.SUMMARY;
                    teamMapper.updateShareLevel(teamId, userId, next);
                    return new ShareDetailResponse(next == ShareLevel.DETAIL, next);
                });
    }

    // ── AC98 GitHub 아이디 ──

    /** 이 팀 프로젝트에서 쓸 내 GitHub 아이디. 참여(내 분석 연결)를 켜지 않았으면 409 TEAM_025. 빈 값이면 지운다. */
    public GithubLoginResponse updateGithubLogin(
            long teamId, long userId, long teamProjectId, String githubLogin) {
        return writeTx.execute(
                tx -> {
                    userService.lockActiveMember(userId);
                    requireRole(teamMapper.findByIdForUpdate(teamId), teamId, userId);
                    String login = githubLogin == null ? null : githubLogin.strip();
                    if (login != null && login.isEmpty()) login = null;
                    if (login != null && !GITHUB_LOGIN.matcher(login).matches()) {
                        throw new BusinessException(
                                ErrorCode.COMMON_400,
                                Map.of(LOGIN_FIELD, "GitHub 아이디는 영문·숫자·하이픈 1~39자예요."));
                    }
                    requireProject(teamId, teamProjectId);
                    if (login != null) {
                        String lower = login.toLowerCase(Locale.ROOT);
                        for (ParticipantLogin p :
                                insightMapper.findParticipantLogins(teamProjectId)) {
                            if (!Objects.equals(p.getUserId(), userId)
                                    && p.getGithubLogin() != null
                                    && p.getGithubLogin().toLowerCase(Locale.ROOT).equals(lower)) {
                                // 남의 커밋 작성자로 짝지어지지 않게 (같은 팀 프로젝트 안에서 한 사람만)
                                throw new BusinessException(
                                        ErrorCode.COMMON_400,
                                        Map.of(
                                                LOGIN_FIELD,
                                                "이 팀 프로젝트에서 다른 팀원이 이미 쓰는 GitHub 아이디예요."));
                            }
                        }
                    }
                    if (insightMapper.updateGithubLogin(teamProjectId, userId, login) == 0) {
                        throw new BusinessException(ErrorCode.TEAM_025);
                    }
                    return new GithubLoginResponse(login);
                });
    }

    // ── AC92~AC96 작성 × 이해 ──

    public TeamAuthorsResponse authors(long teamId, long userId, long teamProjectId) {
        return readTx.execute(tx -> authorsOf(load(teamId, userId, teamProjectId, true)));
    }

    /**
     * 핵심 파일의 커밋 작성자를 GitHub에서 불러와 초안을 다시 채운다 (AC92). 팀이 확정한 파일은 건드리지 않는다. GitHub 저장소가 아니거나 핵심 파일이
     * 없으면 409 TEAM_026, 한도·호출 실패면 503 TEAM_027 (초안은 그대로).
     */
    public TeamAuthorsResponse syncAuthors(long teamId, long userId, long teamProjectId) {
        SyncPlan plan =
                readTx.execute(
                        tx -> {
                            Context c = load(teamId, userId, teamProjectId, true);
                            RepositoryUrl repo = githubRepository(c.project());
                            if (repo == null || c.corePaths().isEmpty()) {
                                throw new BusinessException(ErrorCode.TEAM_026);
                            }
                            // 팀이 확정한 파일과 지난 1시간 안에 받은 초안은 다시 부르지 않는다 (서버 전체 시간당 한도를 아낀다)
                            LocalDateTime fresh = now().minusHours(1);
                            Set<String> skip = new HashSet<>();
                            for (FileAuthorRow row : c.authorRows()) {
                                if (row.isConfirmed()
                                        || (row.getFetchedAt() != null
                                                && row.getFetchedAt().isAfter(fresh))) {
                                    skip.add(row.getPath());
                                }
                            }
                            List<String> paths =
                                    c.corePaths().keySet().stream()
                                            .filter(p -> !skip.contains(p))
                                            .toList();
                            return new SyncPlan(repo.path(), paths);
                        });
        Map<String, Map<String, Integer>> fetched;
        try {
            fetched =
                    plan.paths().isEmpty()
                            ? Map.of()
                            : authorFetcher.fetch(plan.repoPath(), plan.paths());
        } catch (GitHubAuthorFetcher.AuthorFetchException e) {
            throw new BusinessException(ErrorCode.TEAM_027);
        }
        if (plan.paths().isEmpty()) {
            return authors(teamId, userId, teamProjectId);
        }
        // 조회기가 돌려준 경로만 받은 것이다 (도중에 실패하면 받은 파일까지만 온다)
        List<String> fetchedPaths = plan.paths().stream().filter(fetched::containsKey).toList();
        if (!fetchedPaths.isEmpty()) {
            writeTx.executeWithoutResult(
                    tx -> {
                        userService.lockActiveMember(userId);
                        requireRole(teamMapper.findByIdForUpdate(teamId), teamId, userId);
                        requireProject(teamId, teamProjectId);
                        Set<String> confirmedNow = new HashSet<>();
                        for (FileAuthorRow row : insightMapper.findFileAuthors(teamProjectId)) {
                            if (row.isConfirmed()) confirmedNow.add(row.getPath());
                        }
                        insightMapper.deleteDraftAuthors(teamProjectId, fetchedPaths);
                        LocalDateTime now = now();
                        List<NewFileAuthor> rows = new ArrayList<>();
                        for (String path : fetchedPaths) {
                            if (confirmedNow.contains(path)) continue; // 기다리는 동안 팀이 확정했다
                            Map<String, Integer> counts = fetched.get(path);
                            if (counts == null || counts.isEmpty()) {
                                // 작성자를 못 찾은 파일도 받은 시각을 남겨 한 시간 안에 다시 부르지 않는다
                                rows.add(new NewFileAuthor(path, null, null, 0, now, false));
                                continue;
                            }
                            // 초안의 팀원 짝은 저장하지 않고 볼 때마다 지금 GitHub 아이디로 정한다 (pairedUserId)
                            counts.forEach(
                                    (login, commits) ->
                                            rows.add(
                                                    new NewFileAuthor(
                                                            path, login, null, commits, now,
                                                            false)));
                        }
                        if (!rows.isEmpty()) {
                            insightMapper.insertFileAuthors(teamProjectId, rows);
                        }
                    });
        }
        if (fetchedPaths.size() < plan.paths().size()) {
            // 받은 파일은 저장했다. 나머지는 다시 누르면 이어서 받는다
            throw new BusinessException(ErrorCode.TEAM_027);
        }
        return authors(teamId, userId, teamProjectId);
    }

    /**
     * 팀이 확인·수정한 만든 사람을 저장한다 (AC93). 보낸 파일만 통째로 바꾸고 확정으로 둔다. 빈 목록이면 그 파일 지정을 지운다(다음 불러오기 때 초안이 다시
     * 채워진다). GitHub 초안의 커밋 수는 같은 팀원이면 이어 쓴다.
     */
    public TeamAuthorsResponse saveAuthors(
            long teamId, long userId, long teamProjectId, SaveAuthorsRequest request) {
        writeTx.executeWithoutResult(
                tx -> {
                    lockUsers(userId, request);
                    requireRole(teamMapper.findByIdForUpdate(teamId), teamId, userId);
                    List<SaveFileAuthorsRequest> files = validate(request, memberIds(teamId));
                    TeamProject project = requireProject(teamId, teamProjectId);
                    requireKnownPaths(teamId, project, files);
                    List<ParticipantLogin> logins =
                            insightMapper.findParticipantLogins(teamProjectId);
                    Map<Long, String> loginByUser = new HashMap<>();
                    for (ParticipantLogin p : logins) {
                        if (p.getGithubLogin() != null) {
                            loginByUser.put(p.getUserId(), p.getGithubLogin());
                        }
                    }
                    Map<String, Long> userByLogin = userByLogin(logins, memberIds(teamId));
                    Map<String, Integer> commitsByPathUser = new HashMap<>();
                    for (FileAuthorRow row : insightMapper.findFileAuthors(teamProjectId)) {
                        Long uid = pairedUserId(row, userByLogin);
                        if (uid != null) {
                            commitsByPathUser.merge(
                                    row.getPath() + "\n" + uid, row.getCommits(), Math::max);
                        }
                    }
                    insightMapper.deleteAuthorsOfPaths(
                            teamProjectId,
                            files.stream().map(SaveFileAuthorsRequest::path).toList());
                    List<NewFileAuthor> rows = new ArrayList<>();
                    for (SaveFileAuthorsRequest f : files) {
                        for (Long uid : new LinkedHashSet<>(f.userIds())) {
                            rows.add(
                                    new NewFileAuthor(
                                            f.path(),
                                            loginByUser.get(uid),
                                            uid,
                                            commitsByPathUser.getOrDefault(
                                                    f.path() + "\n" + uid, 0),
                                            null,
                                            true));
                        }
                    }
                    if (!rows.isEmpty()) {
                        insightMapper.insertFileAuthors(teamProjectId, rows);
                    }
                });
        return authors(teamId, userId, teamProjectId);
    }

    /**
     * 작성자로 넣을 회원 행은 {@code fk_tfa_user} 검사가 공유 잠금을 건다. 팀 행보다 늦게 잡으면 그 회원이 자기 행 → 같은 팀 행 순으로 잠그는
     * 요청(다른 저장·탈퇴)과 서로 기다린다. 요청자와 참조할 회원을 모두 id 순으로 먼저 잠근 뒤 팀 행을 잠근다 ({@code
     * TeamPeerQuestionService.create}와 같은 순서, PR #607 Codex). 검증 전이라 이상한 값은 건너뛰고, 검증은 잠근 뒤 한다.
     */
    private void lockUsers(long userId, SaveAuthorsRequest request) {
        TreeSet<Long> ids = new TreeSet<>();
        ids.add(userId);
        if (request != null && request.files() != null) {
            for (SaveFileAuthorsRequest f : request.files()) {
                if (f == null || f.userIds() == null) continue;
                for (Long id : f.userIds()) {
                    if (id != null) ids.add(id);
                }
            }
        }
        for (long id : ids) {
            if (id == userId) userService.lockActiveMember(id);
            else userService.lockMember(id);
        }
    }

    private List<SaveFileAuthorsRequest> validate(SaveAuthorsRequest request, Set<Long> memberIds) {
        List<SaveFileAuthorsRequest> files = request == null ? null : request.files();
        if (files == null || files.isEmpty() || files.size() > MAX_CORE_FILES) {
            throw invalid("파일을 1~" + MAX_CORE_FILES + "개 보내 주세요.");
        }
        Set<String> seen = new HashSet<>();
        for (SaveFileAuthorsRequest f : files) {
            if (f == null || f.path() == null || f.path().isBlank() || f.path().length() > 500) {
                throw invalid("파일 경로가 비었거나 너무 길어요.");
            }
            if (!seen.add(f.path())) {
                throw invalid("같은 파일이 두 번 있어요: " + f.path());
            }
            if (f.userIds() == null || f.userIds().size() > MAX_AUTHORS_PER_FILE) {
                throw invalid("파일마다 만든 사람은 0~" + MAX_AUTHORS_PER_FILE + "명이에요.");
            }
            for (Long uid : f.userIds()) {
                if (uid == null || !memberIds.contains(uid)) {
                    throw invalid("팀원만 만든 사람으로 고를 수 있어요.");
                }
            }
        }
        return files;
    }

    /**
     * "만든 사람만 안다"는 만든 사람 이름과 함께 보이므로 설명자를 만든 사람 쪽과 아닌 쪽으로 나눠 알려 준다. 어느 한쪽에 값을 모르는 팀원(합계만 공개한
     * SUMMARY, 보는 사람 제외)이 꼭 한 명이면 그 값(참·거짓 모두)에서 그 사람이 이 모듈을 설명할 수 있는지가 드러난다 (#454 규칙을 모듈 단위로). 만든
     * 사람 A·B와 아닌 C가 있을 때 "설명자 1명·만든 사람만 아는 것은 아님"이면 C가 설명자라는 것이 드러나는 식이다 (PR #607 Codex). 본인·자세히
     * 공개(DETAIL)는 값이 보이고 숨김(HIDDEN)·집계에 들지 않은 팀원은 설명자가 아니라는 것이 알려져 있어 세지 않는다. 설명자가 누구인지에 따라 가리면
     * "가렸다"는 사실이 다시 값을 알려 주므로 값은 보지 않는다 (리뷰 12-22).
     */
    private static boolean revealsOneSummary(Context c, Set<Long> authorIds) {
        int unknownAuthors = 0;
        int unknownOthers = 0;
        for (TeamMember m : c.members()) {
            long id = m.getUserId();
            if (id == c.userId() || m.getShareLevel() != ShareLevel.SUMMARY) continue;
            MemberState state = c.result().byUser().get(id);
            if (state == null || state.isEmpty()) continue; // 집계에 들지 않았다 = 설명자가 아니다
            if (authorIds.contains(id)) unknownAuthors++;
            else unknownOthers++;
        }
        return unknownAuthors == 1 || unknownOthers == 1;
    }

    /** 참여자의 GitHub 아이디(소문자) → 팀원. 팀을 나간 사람의 아이디는 짝짓지 않는다. */
    private static Map<String, Long> userByLogin(
            List<ParticipantLogin> logins, Set<Long> memberIds) {
        Map<String, Long> map = new HashMap<>();
        for (ParticipantLogin p : logins) {
            if (p.getGithubLogin() != null && memberIds.contains(p.getUserId())) {
                map.put(p.getGithubLogin().toLowerCase(Locale.ROOT), p.getUserId());
            }
        }
        return map;
    }

    /**
     * 만든 사람 행의 팀원. 확정 행은 저장된 팀원이고, GitHub 초안 행은 지금 참여자들의 GitHub 아이디로 정한다: 초안을 받은 뒤에 아이디를 넣거나 고쳐도 다시
     * 불러오기를 기다리지 않고 바로 짝지어진다 (리뷰 12-22).
     */
    private static Long pairedUserId(FileAuthorRow row, Map<String, Long> userByLogin) {
        if (row.isConfirmed() || row.getGithubLogin() == null) return row.getUserId();
        Long paired = userByLogin.get(row.getGithubLogin().toLowerCase(Locale.ROOT));
        return paired != null ? paired : row.getUserId();
    }

    /** "받았지만 작성자 없음" 표시 행 (받은 시각만 쓴다). */
    private static boolean isFetchMarker(FileAuthorRow row) {
        return !row.isConfirmed() && row.getGithubLogin() == null && row.getUserId() == null;
    }

    /** 저장할 수 있는 경로는 기준 분석들의 흐름 단계 파일과 이미 저장된 경로뿐이다 (행이 끝없이 늘지 않게). */
    private void requireKnownPaths(
            long teamId, TeamProject project, List<SaveFileAuthorsRequest> files) {
        Set<String> allowed = new HashSet<>();
        for (FileAuthorRow row : insightMapper.findFileAuthors(project.getId())) {
            allowed.add(row.getPath());
        }
        Map<Long, BaseAnalysis> baseByUser = baseByUser(teamId, project);
        if (!baseByUser.isEmpty()) {
            for (InsightFlowStep step :
                    insightMapper.findFlowSteps(
                            baseByUser.values().stream()
                                    .map(BaseAnalysis::getAnalysisId)
                                    .toList())) {
                if (step.getPath() != null) allowed.add(step.getPath());
            }
        }
        for (SaveFileAuthorsRequest f : files) {
            if (!allowed.contains(f.path())) {
                throw invalid("흐름 단계 파일만 만든 사람을 지정할 수 있어요: " + f.path());
            }
        }
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.COMMON_400, Map.of(FILES_FIELD, message));
    }

    private TeamAuthorsResponse authorsOf(Context c) {
        Map<Long, String> nicknames = new HashMap<>();
        for (TeamMember m : c.members()) nicknames.put(m.getUserId(), m.getNickname());
        List<ParticipantLogin> logins = insightMapper.findParticipantLogins(c.project().getId());
        Map<String, Long> userByLogin = userByLogin(logins, nicknames.keySet());

        Map<String, List<FileAuthorRow>> rowsByPath = new LinkedHashMap<>();
        LocalDateTime syncedAt = null;
        for (FileAuthorRow row : c.authorRows()) {
            if (row.getFetchedAt() != null
                    && (syncedAt == null || row.getFetchedAt().isAfter(syncedAt))) {
                syncedAt = row.getFetchedAt();
            }
            if (isFetchMarker(row)) continue;
            rowsByPath.computeIfAbsent(row.getPath(), k -> new ArrayList<>()).add(row);
        }
        // 핵심 파일 먼저(흐름 순서), 그 밖에 팀이 저장해 둔 파일은 경로순
        Map<String, String> moduleByPath = new LinkedHashMap<>(c.corePaths());
        rowsByPath.keySet().stream()
                .filter(p -> !moduleByPath.containsKey(p))
                .sorted()
                .forEach(p -> moduleByPath.put(p, c.modules().moduleOf(p)));

        List<FileAuthorsResponse> files = new ArrayList<>();
        Map<String, Set<Long>> authorsByModule = new LinkedHashMap<>();
        moduleByPath.forEach(
                (path, module) -> {
                    List<FileAuthorRow> rows = rowsByPath.getOrDefault(path, List.of());
                    boolean confirmed = rows.stream().anyMatch(FileAuthorRow::isConfirmed);
                    List<FileAuthorResponse> authors = new ArrayList<>();
                    Set<Long> moduleAuthors =
                            authorsByModule.computeIfAbsent(module, k -> new LinkedHashSet<>());
                    for (FileAuthorRow r : rows) {
                        Long paired = pairedUserId(r, userByLogin);
                        Long uid = paired != null && nicknames.containsKey(paired) ? paired : null;
                        if (uid != null) moduleAuthors.add(uid);
                        authors.add(
                                new FileAuthorResponse(
                                        uid,
                                        uid == null ? null : nicknames.get(uid),
                                        r.getGithubLogin(),
                                        r.getCommits()));
                    }
                    files.add(new FileAuthorsResponse(path, module, confirmed, authors));
                });

        Result result = c.result();
        Map<String, SuggestedFlowUnitResponse> unitByModule = suggestions(c);
        List<ModuleAuthorshipResponse> modules = new ArrayList<>();
        authorsByModule.forEach(
                (module, authorIds) -> {
                    Integer explainerCount = null;
                    Boolean onlyAuthors = false;
                    boolean busFactorOne = false, gap = false;
                    if (!result.hidden()) {
                        Set<Long> explainers = result.explainers().getOrDefault(module, Set.of());
                        explainerCount = explainers.size();
                        boolean only =
                                !explainers.isEmpty()
                                        && !authorIds.isEmpty()
                                        && authorIds.containsAll(explainers);
                        busFactorOne = explainers.size() == 1;
                        // 가린 값이 격차 표시로 다시 드러나지 않게, 가릴 때는 격차도 그 값 없이 정한다
                        boolean masked = revealsOneSummary(c, authorIds);
                        gap = busFactorOne || explainers.isEmpty() || (only && !masked);
                        onlyAuthors = masked ? null : only;
                    }
                    List<Long> ask = authorIds.stream().filter(id -> id != c.userId()).toList();
                    modules.add(
                            new ModuleAuthorshipResponse(
                                    module,
                                    authorIds.size(),
                                    explainerCount,
                                    onlyAuthors,
                                    busFactorOne,
                                    gap,
                                    gap ? unitByModule.get(module) : null,
                                    ask));
                });
        modules.sort(
                Comparator.comparing((ModuleAuthorshipResponse m) -> !m.gap())
                        .thenComparing(ModuleAuthorshipResponse::module));

        String myLogin =
                logins.stream()
                        .filter(p -> Objects.equals(p.getUserId(), c.userId()))
                        .map(ParticipantLogin::getGithubLogin)
                        .filter(Objects::nonNull)
                        .findFirst()
                        .orElse(null);
        return new TeamAuthorsResponse(
                githubRepository(c.project()) != null,
                syncedAt == null ? null : syncedAt.atZone(ClockConfig.ZONE).toOffsetDateTime(),
                new TeamAuthorsMeResponse(
                        teamProjectMapper.isParticipating(c.project().getId(), c.userId()),
                        myLogin),
                files,
                modules);
    }

    /** 모듈마다 그 모듈을 지나는 내 기준 분석의 첫 흐름 단원 (AC96). 남의 분석 단원은 주지 않는다. */
    private static Map<String, SuggestedFlowUnitResponse> suggestions(Context c) {
        Map<String, SuggestedFlowUnitResponse> map = new HashMap<>();
        BaseAnalysis mine = c.baseByUser().get(c.userId());
        if (mine == null) return map;
        for (InsightFlowStep s : c.flowSteps()) {
            if (!Objects.equals(s.getAnalysisId(), mine.getAnalysisId())) continue;
            String module = c.modules().moduleOf(s.getPath());
            if (module == null) continue;
            map.putIfAbsent(
                    module,
                    new SuggestedFlowUnitResponse(
                            s.getAnalysisId(), s.getFlowUnitId(), s.getTitle()));
        }
        return map;
    }

    // ── 공통 ──

    private record Context(
            long userId,
            TeamProject project,
            List<TeamMember> members,
            Map<Long, BaseAnalysis> baseByUser,
            Result result,
            TeamModules modules,
            List<InsightFlowStep> flowSteps,
            Map<String, String> corePaths,
            List<FileAuthorRow> authorRows) {}

    private record SyncPlan(String repoPath, List<String> paths) {}

    private Context load(long teamId, long userId, long teamProjectId, boolean withAuthors) {
        userService.getActiveMember(userId);
        requireRole(teamMapper.findById(teamId), teamId, userId);
        TeamProject project = requireProject(teamId, teamProjectId);
        List<TeamMember> teamMembers = teamMapper.findMembers(teamId);
        Map<Long, BaseAnalysis> baseByUser = baseByUser(teamId, project);
        List<BaseAnalysis> withQuiz =
                baseByUser.values().stream().filter(b -> b.getQuizId() != null).toList();
        List<InsightQuestion> questions =
                withQuiz.isEmpty()
                        ? List.of()
                        : insightMapper.findQuestions(
                                withQuiz.stream().map(BaseAnalysis::getQuizId).toList());
        List<InsightFlowExplanation> flows =
                baseByUser.isEmpty()
                        ? List.of()
                        : insightMapper.findFlowExplanations(baseByUser.values());
        // 팀원 분석마다 모듈 이름이 달라도 같은 파일은 한 모듈로 센다 (#596)
        TeamModules modules =
                TeamModules.of(
                        baseByUser.isEmpty()
                                ? List.of()
                                : insightMapper.findFileModules(
                                        baseByUser.values().stream()
                                                .map(BaseAnalysis::getAnalysisId)
                                                .toList()));
        Result result =
                TeamInsightCalculator.calculate(
                        teamMembers.stream()
                                .map(
                                        m ->
                                                new TeamInsightCalculator.Member(
                                                        m.getUserId(), m.getShareLevel()))
                                .toList(),
                        baseByUser,
                        questions,
                        withQuiz.isEmpty() ? List.of() : insightMapper.findLastAnswers(withQuiz),
                        flows,
                        modules,
                        userId);
        List<InsightFlowStep> steps = List.of();
        Map<String, String> corePaths = Map.of();
        List<FileAuthorRow> authorRows = List.of();
        if (withAuthors) {
            steps =
                    baseByUser.isEmpty()
                            ? List.of()
                            : insightMapper.findFlowSteps(
                                    orderedAnalysisIds(baseByUser, teamMembers, userId));
            corePaths = corePaths(steps, baseByUser, teamMembers, userId, modules);
            authorRows = insightMapper.findFileAuthors(teamProjectId);
        }
        return new Context(
                userId,
                project,
                teamMembers,
                baseByUser,
                result,
                modules,
                steps,
                corePaths,
                authorRows);
    }

    /** 참여를 켠 멤버마다 기준 분석 (T-1a와 같은 규칙). */
    private Map<Long, BaseAnalysis> baseByUser(long teamId, TeamProject project) {
        Map<Long, BaseAnalysis> baseByUser = new HashMap<>();
        for (BaseAnalysis base :
                teamProjectMapper.findBaseAnalyses(
                        teamId, project.getId(), project.getSourceUrl())) {
            baseByUser.put(base.getUserId(), base);
        }
        return baseByUser;
    }

    /** 내 기준 분석 먼저, 나머지는 팀 멤버 순서. */
    private static List<Long> orderedAnalysisIds(
            Map<Long, BaseAnalysis> baseByUser, List<TeamMember> members, long userId) {
        List<Long> ids = new ArrayList<>();
        BaseAnalysis mine = baseByUser.get(userId);
        if (mine != null) ids.add(mine.getAnalysisId());
        for (TeamMember m : members) {
            BaseAnalysis b = baseByUser.get(m.getUserId());
            if (b != null && !ids.contains(b.getAnalysisId())) ids.add(b.getAnalysisId());
        }
        return ids;
    }

    /** 핵심 파일 경로 → 모듈 (AC92): 기준 분석들의 흐름 단계 파일, 내 분석 먼저·흐름 순서, 최대 {@value #MAX_CORE_FILES}개. */
    private static Map<String, String> corePaths(
            List<InsightFlowStep> steps,
            Map<Long, BaseAnalysis> baseByUser,
            List<TeamMember> members,
            long userId,
            TeamModules modules) {
        List<Long> order = orderedAnalysisIds(baseByUser, members, userId);
        List<InsightFlowStep> sorted = new ArrayList<>(steps);
        sorted.sort(
                Comparator.comparingInt((InsightFlowStep s) -> order.indexOf(s.getAnalysisId()))
                        .thenComparing(
                                InsightFlowStep::getUnitNo, Comparator.nullsLast(Integer::compare))
                        .thenComparing(
                                InsightFlowStep::getStepOrder,
                                Comparator.nullsLast(Integer::compare)));
        Map<String, String> paths = new LinkedHashMap<>();
        for (InsightFlowStep s : sorted) {
            if (s.getPath() == null || s.getPath().isBlank() || paths.containsKey(s.getPath())) {
                continue;
            }
            if (paths.size() >= MAX_CORE_FILES) break;
            paths.put(s.getPath(), modules.moduleOf(s.getPath()));
        }
        return paths;
    }

    /** GitHub 저장소면 그 주소, 아니면(GitLab 등) null. */
    private static RepositoryUrl githubRepository(TeamProject project) {
        try {
            RepositoryUrl url = RepositoryUrl.parse(project.getSourceUrl());
            return url.host() == RepositoryUrl.Host.GITHUB ? url : null;
        } catch (InvalidRepositoryUrlException e) {
            return null;
        }
    }

    private Set<Long> memberIds(long teamId) {
        Set<Long> ids = new HashSet<>();
        for (TeamMember m : teamMapper.findMembers(teamId)) ids.add(m.getUserId());
        return ids;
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

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
