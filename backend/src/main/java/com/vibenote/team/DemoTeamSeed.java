package com.vibenote.team;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.team.dto.CreateTeamProjectRequest;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 시연 팀 "스터디메이트"를 비어 보이지 않게 채운다 (docs/specs/AU-1-deploy-audit-1218.md AC65). 12-18 배포 점검에서 팀 프로젝트
 * 0/3·목표 없음·공유 분석 0인데 팀 현황에는 이번 주 퀴즈·복습 수가 보여 서로 어긋났다.
 *
 * <p>공유 분석과 팀 목표는 끝난(DONE) 분석을 가리켜야 하므로 SQL 시드로 만들 수 없다. 그래서 기동할 때마다 다음을 한 번씩 확인한다. 모두 이미 있으면 아무것도
 * 하지 않는다(다시 띄워도 중복되지 않는다).
 *
 * <ol>
 *   <li>팀 프로젝트: {@code app.demo.team-repos}(쉼표로 저장소 주소, 최대 {@value
 *       TeamProjectService#MAX_PROJECTS}개)를 팀장 이름으로 등록한다. 주소 검사·정규화는 화면 등록과 같은 {@link
 *       TeamProjectService#create}를 쓰고, 이미 있거나 상한이면 건너뛴다.
 *   <li>공유 분석: 팀에 공유한 분석이 없으면 팀장·팀원({@link DemoRecentActivitySeed#MEMBERS}, 팀장 먼저)의 가장 최근 끝난 분석(화면
 *       공유처럼 퀴즈가 있는 것) 하나를 공유한다. 끝난 분석이 없으면 건너뛴다. 배포 뒤 사람이 O-1b에서 팀장 계정으로 사전 분석을 한 번 돌리고 서버를 다시 띄우면
 *       채워진다.
 *   <li>팀 목표: 오늘 진행 중인 팀 목표가 없으면 공유한 분석으로 오늘부터 2주, 목표 정답률 {@value #GOAL_RATE}%짜리를 만든다.
 * </ol>
 *
 * <p>공유·목표는 알림을 보내지 않으려고 서비스 대신 행을 직접 넣는다 (시연 주인공에게 기동마다 알림이 쌓이지 않게). 다른 도메인 표(analyses·users)를
 * JdbcTemplate로 직접 읽는 것도 demo 프로필 전용 시드라 둔 예외다 ({@link DemoRecentActivitySeed}와 같다). 실패하면 경고만 남기고
 * 기동을 이어 간다.
 */
@Component
@Profile("demo")
public class DemoTeamSeed implements SmartInitializingSingleton {

    static final String TEAM_NAME = "스터디메이트";
    static final String OWNER_EMAIL = "minjun@example.com";
    static final int GOAL_RATE = 80;
    public static final int GOAL_DAYS = 14;

    private static final Logger log = LoggerFactory.getLogger(DemoTeamSeed.class);

    private final JdbcTemplate jdbc;
    private final TeamProjectService teamProjectService;
    private final Clock clock;
    private final List<String> teamRepos;

    public DemoTeamSeed(
            JdbcTemplate jdbc,
            TeamProjectService teamProjectService,
            Clock clock,
            @Value("${app.demo.team-repos:}") List<String> teamRepos) {
        this.jdbc = jdbc;
        this.teamProjectService = teamProjectService;
        this.clock = clock;
        this.teamRepos = teamRepos == null ? List.of() : teamRepos;
    }

    @Override
    public void afterSingletonsInstantiated() {
        try {
            seed();
        } catch (DataAccessException e) {
            log.warn("시연 팀을 채우지 못했습니다: {}", e.getMessage());
        }
    }

    /** 팀 프로젝트·공유 분석·팀 목표를 없을 때만 채운다. */
    public void seed() {
        List<long[]> team =
                jdbc.query(
                        "SELECT t.id, t.owner_id FROM teams t JOIN users o ON o.id = t.owner_id"
                                + " WHERE t.name = ? AND o.email = ?",
                        (rs, i) -> new long[] {rs.getLong(1), rs.getLong(2)},
                        TEAM_NAME,
                        OWNER_EMAIL);
        if (team.isEmpty()) {
            return;
        }
        long teamId = team.get(0)[0];
        long ownerId = team.get(0)[1];
        registerProjects(teamId, ownerId);
        Long analysisId = sharedAnalysis(teamId);
        if (analysisId == null) {
            log.info("시연 팀에 공유할 끝난 분석이 없습니다. 팀장 계정으로 사전 분석을 한 번 돌린 뒤 다시 띄우세요.");
            return;
        }
        addGoal(teamId, ownerId, analysisId);
    }

    private void registerProjects(long teamId, long ownerId) {
        teamRepos.stream()
                .map(String::strip)
                .filter(url -> !url.isEmpty())
                .limit(TeamProjectService.MAX_PROJECTS)
                .forEach(
                        url -> {
                            try {
                                teamProjectService.create(
                                        teamId, ownerId, new CreateTeamProjectRequest(url));
                            } catch (BusinessException e) {
                                // 이미 등록함(TEAM_014)·상한(TEAM_015)·형식 오류는 건너뛴다
                                log.debug("시연 팀 프로젝트 {} 건너뜀: {}", url, e.getMessage());
                            }
                        });
    }

    /** 화면의 공유(TeamAnalysisService.share, TEAM_009)처럼 퀴즈가 있는 끝난 분석만 공유한다. 퀴즈가 없으면 목표가 영원히 0%다. */
    private static final String QUIZ_EXISTS =
            " AND EXISTS (SELECT 1 FROM quizzes z WHERE z.analysis_id = a.id)";

    /** 이미 공유한 분석이 있으면 그것을, 없으면 팀장·팀원의 가장 최근 끝난 분석(퀴즈 있음)을 공유하고 그 id를 돌려준다. */
    private Long sharedAnalysis(long teamId) {
        List<Long> shared =
                jdbc.queryForList(
                        "SELECT ta.analysis_id FROM team_analyses ta JOIN analyses a ON a.id ="
                            + " ta.analysis_id WHERE ta.team_id = ? AND a.deleted_at IS NULL AND"
                            + " a.status = 'DONE'"
                                + QUIZ_EXISTS
                                + " ORDER BY ta.shared_at DESC LIMIT 1",
                        Long.class,
                        teamId);
        if (!shared.isEmpty()) {
            return shared.get(0);
        }
        List<String> members = DemoRecentActivitySeed.MEMBERS;
        List<Long> latest =
                jdbc.queryForList(
                        "SELECT a.id FROM analyses a JOIN users u ON u.id = a.user_id JOIN"
                            + " team_members m ON m.user_id = u.id AND m.team_id = ? WHERE a.status"
                            + " = 'DONE' AND a.deleted_at IS NULL"
                                + QUIZ_EXISTS
                                + " AND u.email IN (?, ?, ?) ORDER BY (u.email = ?) DESC,"
                                + " a.created_at DESC, a.id DESC LIMIT 1",
                        Long.class,
                        teamId,
                        members.get(0),
                        members.get(1),
                        members.get(2),
                        OWNER_EMAIL);
        if (latest.isEmpty()) {
            return null;
        }
        jdbc.update(
                "INSERT IGNORE INTO team_analyses (team_id, analysis_id, shared_at) VALUES (?, ?,"
                        + " ?)",
                teamId,
                latest.get(0),
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        return latest.get(0);
    }

    private void addGoal(long teamId, long ownerId, long analysisId) {
        LocalDate today = LocalDate.now(clock);
        Integer open =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM team_challenges WHERE team_id = ? AND end_date >= ?",
                        Integer.class,
                        teamId,
                        today);
        if (open != null && open > 0) {
            return;
        }
        jdbc.update(
                "INSERT INTO team_challenges (team_id, analysis_id, start_date, end_date,"
                        + " target_rate, created_by, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                teamId,
                analysisId,
                today,
                today.plusDays(GOAL_DAYS - 1L),
                GOAL_RATE,
                ownerId,
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
    }
}
