package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * WP-4 AC23 팀 프로젝트 연결은 기본 브랜치·전체 조합의 분석만 대상이다 (docs/specs/WP-4-analysis-request.md). 같은 주소라도
 * 브랜치·폴더를 고른 프로젝트의 분석은 팀 기준 분석이 되지 않는다.
 */
class TeamProjectScopeTest extends TeamProjectTestSupport {

    @Autowired TeamProjectMapper teamProjectMapper;

    /** 같은 주소의 브랜치 프로젝트에 DONE 분석을 하나 넣는다. */
    private long scopedAnalysis(long userId, String ref, String subdir) {
        jdbc.update(
                "INSERT INTO projects (user_id, source_type, source_url, source_ref, source_subdir,"
                        + " name) VALUES (?, 'URL', ?, ?, ?, 'study-mate (dev)')",
                userId,
                URL,
                ref,
                subdir);
        long projectId = lastId();
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, source_url, source_ref,"
                    + " source_subdir, project_name, title, level, status, progress, created_at)"
                    + " VALUES (?, ?, 'URL', ?, ?, ?, 'study-mate (dev)', 'study-mate (dev)',"
                    + " 'JUNIOR', 'DONE', 100, ?)",
                userId,
                projectId,
                URL,
                ref,
                subdir,
                BASE.plusHours(2));
        return lastId();
    }

    /** [team, teamProject, member]. 멤버는 연결을 켰고 같은 주소의 브랜치·폴더 프로젝트에 DONE 분석이 있다. */
    private long[] setup(String suffix) {
        long x = insertUser("wp4sx" + suffix, "JUNIOR");
        long m = insertUser("wp4sm" + suffix, "JUNIOR");
        long team = insertTeam(x, "팀", "TEAM0S2" + suffix, BASE);
        addMember(team, m, BASE.plusMinutes(1));
        long p = insertTeamProject(team, x, URL, BASE);
        participate(p, m);
        scopedAnalysis(m, "dev", "");
        scopedAnalysis(m, "", "backend");
        return new long[] {team, p, m};
    }

    @Test
    void AC23_브랜치나_폴더를_고른_분석은_팀_기준_분석이_되지_않는다() throws Exception {
        long[] s = setup("1");
        long team = s[0], p = s[1], m = s[2];

        perform(get(PROJECT, team, p), m)
                .andExpect(jsonPath("$.me.analysisId", nullValue()))
                .andExpect(jsonPath("$.analyzedMemberCount").value(0));
        perform(get(PROJECTS, team), m).andExpect(jsonPath("$[0].analyzedMemberCount").value(0));
    }

    // 클래스가 @Transactional이라 같은 요청을 두 번 하면 MyBatis 세션 캐시가 앞 결과를 돌려준다: 시나리오를 둘로 나눈다
    @Test
    void AC23_기본_브랜치_전체_분석은_더_이른_시각이어도_기준이_된다() throws Exception {
        long[] s = setup("2");
        long team = s[0], p = s[1], m = s[2];
        long base = urlAnalysis(m, URL, "JUNIOR", "DONE", BASE.plusHours(1));

        perform(get(PROJECT, team, p), m)
                .andExpect(jsonPath("$.me.analysisId").value(base))
                .andExpect(jsonPath("$.analyzedMemberCount").value(1));
    }

    @Test
    void AC23_담당_폴더도_기본_브랜치_전체_분석에만_잇는다() {
        long[] s = setup("3");
        long p = s[1], m = s[2];
        jdbc.update(
                "INSERT INTO team_project_ownerships (team_project_id, user_id, position, path)"
                        + " VALUES (?, ?, 0, 'src/auth')",
                p,
                m);
        long scoped = scopedAnalysis(m, "release", "");
        long base = urlAnalysis(m, URL, "JUNIOR", "DONE", BASE.plusHours(1));

        assertThat(teamProjectMapper.findOwnedPathsForAnalysis(scoped)).isEmpty();
        assertThat(teamProjectMapper.findOwnedPathsForAnalysis(base)).containsExactly("src/auth");
    }
}
