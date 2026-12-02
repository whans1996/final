package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestProjects;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** T-1b AC1 — 분석 주인의 담당 폴더 찾기 (docs/specs/T-1b-interview-not-mine.md). */
class TeamOwnershipReaderTest extends TeamTestSupport {

    private static final String URL = "https://github.com/demo/study-mate";

    @Autowired private TeamOwnershipReader reader;

    private long insertTeamProject(long teamId, long creatorId, String url) {
        jdbc.update(
                "INSERT INTO team_projects (team_id, source_url, name, created_by, created_at)"
                        + " VALUES (?, ?, 'study-mate', ?, ?)",
                teamId,
                url,
                creatorId,
                BASE);
        return lastId();
    }

    private void own(long teamProjectId, long userId, String... paths) {
        for (int i = 0; i < paths.length; i++) {
            jdbc.update(
                    "INSERT INTO team_project_ownerships (team_project_id, user_id, position, path)"
                            + " VALUES (?, ?, ?, ?)",
                    teamProjectId,
                    userId,
                    i,
                    paths[i]);
        }
    }

    private long analysis(long userId, Long projectId) {
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, source_url, project_name,"
                        + " title, level, status, progress, created_at) VALUES (?, ?, 'URL', ?,"
                        + " 'study-mate', 'study-mate', 'BEGINNER', 'DONE', 100, ?)",
                userId,
                projectId,
                URL,
                LocalDateTime.of(2026, 12, 2, 10, 0));
        return lastId();
    }

    @Test
    void AC1_같은_주소_두_팀의_내_담당_폴더를_팀_프로젝트_순서로_합치고_겹치는_경로는_하나만_남긴다() {
        long u = insertUser("t1bu");
        long x = insertUser("t1bx");
        long v = insertUser("t1bv");
        long w = insertUser("t1bw");
        long team = insertTeam(u, "팀", "TEAMB001", BASE);
        long team2 = insertTeam(x, "팀2", "TEAMB002", BASE);
        addMember(team, v, BASE);
        addMember(team2, v, BASE);
        addMember(team, w, BASE);
        long p = insertTeamProject(team, u, URL);
        long p2 = insertTeamProject(team2, x, URL);
        own(p, v, "frontend/src/views", "frontend/src/api");
        own(p2, v, "frontend/src/api", "backend/src/main/java/com/demo/auth");
        own(p, w, "backend/src/main/java/com/demo/article");
        long a = analysis(v, TestProjects.url(jdbc, v, URL));

        assertThat(reader.findOwnedPaths(a))
                .containsExactly(
                        "frontend/src/views",
                        "frontend/src/api",
                        "backend/src/main/java/com/demo/auth");
    }

    // MyBatis는 같은 트랜잭션에서 같은 조회를 캐시하고 JdbcTemplate 직접 삽입은 그 캐시를 비우지 않으므로, 확인마다 다른 분석을 쓴다
    @Test
    void AC1_ZIP_분석이거나_팀_프로젝트가_없거나_담당을_고르지_않았으면_빈_목록이다() {
        long u = insertUser("t1bu2");
        long v = insertUser("t1bv2");
        long team = insertTeam(u, "팀", "TEAMB003", BASE);
        addMember(team, v, BASE);
        long project = TestProjects.url(jdbc, v, URL);

        long zip = analysis(v, TestProjects.zip(jdbc, v));
        assertThat(reader.findOwnedPaths(zip)).isEmpty();

        long noTeamProject = analysis(v, project);
        assertThat(reader.findOwnedPaths(noTeamProject)).isEmpty();

        long p = insertTeamProject(team, u, URL);
        own(p, u, "backend");
        long notChosen = analysis(v, project);
        assertThat(reader.findOwnedPaths(notChosen)).isEmpty();

        own(p, v, "frontend");
        long other = analysis(v, TestProjects.url(jdbc, v, "https://github.com/demo/other"));
        assertThat(reader.findOwnedPaths(other)).isEmpty();
        long chosen = analysis(v, project);
        assertThat(reader.findOwnedPaths(chosen)).containsExactly("frontend");
    }

    @Test
    void AC1_팀을_탈퇴해_담당이_지워지면_빈_목록이다() throws Exception {
        long u = insertUser("t1bu3");
        long v = insertUser("t1bv3");
        long team = insertTeam(u, "팀", "TEAMB004", BASE);
        addMember(team, v, BASE);
        long p = insertTeamProject(team, u, URL);
        own(p, v, "frontend");
        long a = analysis(v, TestProjects.url(jdbc, v, URL));
        assertThat(reader.findOwnedPaths(a)).containsExactly("frontend");

        perform(delete("/api/teams/{id}/members/me", team), v).andExpect(status().isNoContent());

        long after = analysis(v, TestProjects.url(jdbc, v, URL));
        assertThat(reader.findOwnedPaths(after)).isEmpty();
    }
}
