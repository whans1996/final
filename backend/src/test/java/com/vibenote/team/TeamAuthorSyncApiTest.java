package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.user.UserService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/** FR-1h AC92·AC94 GitHub 커밋 작성자로 초안 채우기 (실제 GitHub는 부르지 않는다, 조회기는 가짜). */
class TeamAuthorSyncApiTest extends TeamInsightTestSupport {

    private static final String SYNC = "/api/teams/{id}/projects/{projectId}/authors/sync";
    private static final String AUTHORS = "/api/teams/{id}/projects/{projectId}/authors";
    private static final String URL_B = "https://github.com/demo/fr1h-b";

    @MockitoBean GitHubAuthorFetcher fetcher;
    @MockitoSpyBean UserService userService;
    @MockitoSpyBean TeamMapper teamMapper;

    @Test
    void AC93_저장은_작성자로_넣을_회원_행을_id_순으로_팀_행보다_먼저_잠근다() throws Exception {
        Scenario s = scenario("lk", URL_B);
        String body =
                "{\"files\":[{\"path\":\"%s\",\"userIds\":[%d,%d]}]}"
                        .formatted(AUTH_CONTROLLER, s.n(), s.m());
        clearInvocations(userService, teamMapper);

        perform(put(AUTHORS, s.team(), s.project()), s.x(), body).andExpect(status().isOk());

        // 팀 행을 먼저 잡으면 자기 행 → 팀 행 순으로 잠그는 그 회원의 요청(저장·탈퇴)과 교착한다 (PR #607 Codex)
        long[] ids = java.util.stream.LongStream.of(s.x(), s.m(), s.n()).sorted().toArray();
        InOrder order = inOrder(userService, teamMapper);
        for (long id : ids) {
            if (id == s.x()) order.verify(userService).lockActiveMember(id);
            else order.verify(userService).lockMember(id);
        }
        order.verify(teamMapper).findByIdForUpdate(s.team());
    }

    @Test
    void AC92_흐름_단계_파일의_커밋_작성자를_팀원_GitHub_아이디와_짝지어_초안을_채운다() throws Exception {
        Scenario s = scenario("sy", URL_B);
        githubLogin(s.project(), s.m(), "M-Dev"); // 대소문자는 가리지 않는다
        Map<String, Map<String, Integer>> fetched = new LinkedHashMap<>();
        fetched.put(AUTH_CONTROLLER, Map.of("m-dev", 3, "stranger", 1));
        fetched.put(USER_MAPPER, Map.of("stranger", 2));
        when(fetcher.fetch(eq("demo/fr1h-b"), anyList())).thenReturn(fetched);

        perform(post(SYNC, s.team(), s.project()), s.n())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncedAt").exists())
                .andExpect(jsonPath("$.files", hasSize(2)))
                .andExpect(jsonPath("$.files[0].path").value(AUTH_CONTROLLER))
                .andExpect(jsonPath("$.files[0].confirmed").value(false))
                .andExpect(jsonPath("$.files[0].authors[0].userId").value(s.m()))
                .andExpect(jsonPath("$.files[0].authors[0].githubLogin").value("m-dev"))
                .andExpect(jsonPath("$.files[0].authors[0].commits").value(3))
                .andExpect(jsonPath("$.files[0].authors[1].userId", nullValue()))
                .andExpect(jsonPath("$.files[1].path").value(USER_MAPPER))
                .andExpect(
                        jsonPath("$.modules[?(@.module=='%s')].authorCount".formatted(AUTH_MODULE))
                                .value(1));
        verify(fetcher).fetch("demo/fr1h-b", List.of(AUTH_CONTROLLER, USER_MAPPER));
    }

    @Test
    void AC92_초안을_받은_뒤에_넣거나_고친_GitHub_아이디도_바로_짝지어진다() throws Exception {
        Scenario s = scenario("sp", URL_B);
        when(fetcher.fetch(eq("demo/fr1h-b"), anyList()))
                .thenReturn(Map.of(AUTH_CONTROLLER, Map.of("m-dev", 3), USER_MAPPER, Map.of()));
        // 아직 아무도 아이디를 넣지 않았다 → 짝 없음
        perform(post(SYNC, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files[0].authors[0].githubLogin").value("m-dev"))
                .andExpect(jsonPath("$.files[0].authors[0].userId", nullValue()));

        // N이 잘못 넣었다가 M이 넣는다. 다시 불러오지 않아도(1시간 안 초안은 건너뛴다) 짝이 바뀐다
        String login = "/api/teams/{id}/projects/{projectId}/me/github-login";
        perform(put(login, s.team(), s.project()), s.n(), "{\"githubLogin\":\"M-Dev\"}")
                .andExpect(status().isOk());
        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(jsonPath("$.files[0].authors[0].userId").value(s.n()));
        perform(put(login, s.team(), s.project()), s.n(), "{\"githubLogin\":\"\"}")
                .andExpect(status().isOk());
        perform(put(login, s.team(), s.project()), s.m(), "{\"githubLogin\":\"m-dev\"}")
                .andExpect(status().isOk());
        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(jsonPath("$.files[0].authors[0].userId").value(s.m()))
                .andExpect(
                        jsonPath("$.modules[?(@.module=='%s')].authorCount".formatted(AUTH_MODULE))
                                .value(1));
        verify(fetcher, times(1)).fetch(eq("demo/fr1h-b"), anyList());
    }

    @Test
    void AC94_작성자를_못_찾은_파일도_받은_시각을_남겨_다시_부르지_않는다() throws Exception {
        Scenario s = scenario("sz", URL_B);
        Map<String, Map<String, Integer>> fetched = new LinkedHashMap<>();
        fetched.put(AUTH_CONTROLLER, Map.of("m-dev", 3));
        fetched.put(USER_MAPPER, Map.of()); // 계정과 이어지지 않은 커밋뿐
        when(fetcher.fetch(eq("demo/fr1h-b"), anyList())).thenReturn(fetched);

        perform(post(SYNC, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncedAt").exists())
                .andExpect(jsonPath("$.files[1].path").value(USER_MAPPER))
                .andExpect(jsonPath("$.files[1].confirmed").value(false))
                .andExpect(jsonPath("$.files[1].authors", hasSize(0)));
        // 두 번째 누름: 두 파일 모두 방금 받았으므로 GitHub을 부르지 않는다
        perform(post(SYNC, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files[1].authors", hasSize(0)));
        verify(fetcher, times(1)).fetch(eq("demo/fr1h-b"), anyList());
    }

    @Test
    void AC94_도중에_실패하면_받은_파일은_저장하고_503_TEAM_027이다() throws Exception {
        Scenario s = scenario("sq", URL_B);
        author(s.project(), AUTH_CONTROLLER, null, "old-a", 1, false);
        author(s.project(), USER_MAPPER, null, "old-b", 2, false);
        jdbc.update(
                "UPDATE team_file_authors SET fetched_at = ? WHERE team_project_id = ?",
                BASE.minusDays(1),
                s.project());
        // 조회기가 첫 파일만 받고 멈췄다
        when(fetcher.fetch(eq("demo/fr1h-b"), anyList()))
                .thenReturn(Map.of(AUTH_CONTROLLER, Map.of("new-a", 5)));

        perform(post(SYNC, s.team(), s.project()), s.x())
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("TEAM_027"));
        // 받은 파일은 새 초안으로, 못 받은 파일은 예전 초안 그대로
        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(jsonPath("$.files[0].authors", hasSize(1)))
                .andExpect(jsonPath("$.files[0].authors[0].githubLogin").value("new-a"))
                .andExpect(jsonPath("$.files[1].authors[0].githubLogin").value("old-b"));
    }

    @Test
    void AC93_팀이_확정한_파일은_다시_불러와도_그대로다() throws Exception {
        Scenario s = scenario("sk", URL_B);
        author(s.project(), AUTH_CONTROLLER, s.n(), null, 0, true);
        author(s.project(), USER_MAPPER, null, "old-draft", 9, false);
        when(fetcher.fetch(eq("demo/fr1h-b"), anyList()))
                .thenReturn(Map.of(USER_MAPPER, Map.of("new-draft", 1)));

        perform(post(SYNC, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files[0].confirmed").value(true))
                .andExpect(jsonPath("$.files[0].authors[0].userId").value(s.n()))
                .andExpect(jsonPath("$.files[1].authors", hasSize(1)))
                .andExpect(jsonPath("$.files[1].authors[0].githubLogin").value("new-draft"));
        verify(fetcher).fetch("demo/fr1h-b", List.of(USER_MAPPER));
    }

    @Test
    void AC94_지난_1시간_안에_받은_초안은_다시_부르지_않아_서버_한도를_아낀다() throws Exception {
        Scenario s = scenario("sr", URL_B);
        jdbc.update(
                "INSERT INTO team_file_authors (team_project_id, path, github_login, user_id,"
                    + " commits, fetched_at, confirmed) VALUES (?, ?, 'fresh', NULL, 1, NOW(), 0)",
                s.project(),
                AUTH_CONTROLLER);
        when(fetcher.fetch(eq("demo/fr1h-b"), anyList()))
                .thenReturn(Map.of(USER_MAPPER, Map.of("new-draft", 1)));

        perform(post(SYNC, s.team(), s.project()), s.x()).andExpect(status().isOk());
        verify(fetcher).fetch("demo/fr1h-b", List.of(USER_MAPPER)); // 방금 받은 AUTH_CONTROLLER는 빼고

        // 두 번째 누름: 모든 핵심 파일이 방금 받은 초안이라 GitHub을 부르지 않고 초안을 그대로 둔다
        perform(post(SYNC, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files[0].authors[0].githubLogin").value("fresh"));
        verify(fetcher, times(1)).fetch(eq("demo/fr1h-b"), anyList());
    }

    @Test
    void AC94_GitHub_호출이_실패하면_503_TEAM_027이고_초안은_그대로다() throws Exception {
        Scenario s = scenario("sf", URL_B);
        author(s.project(), USER_MAPPER, null, "kept", 2, false);
        when(fetcher.fetch(eq("demo/fr1h-b"), anyList()))
                .thenThrow(new GitHubAuthorFetcher.AuthorFetchException("시간당 호출 한도"));

        perform(post(SYNC, s.team(), s.project()), s.x())
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("TEAM_027"));
        assertThat(
                        count(
                                "SELECT COUNT(*) FROM team_file_authors WHERE team_project_id = ?"
                                        + " AND github_login = 'kept'",
                                s.project()))
                .isEqualTo(1);
    }

    @Test
    void AC93_AC94_GitHub가_아니거나_흐름_파일이_없으면_409_TEAM_026_직접_지정() throws Exception {
        Scenario gitlab = scenario("gx", "https://gitlab.com/demo/fr1h-c");
        perform(get(AUTHORS, gitlab.team(), gitlab.project()), gitlab.x())
                .andExpect(jsonPath("$.canSync").value(false));
        perform(post(SYNC, gitlab.team(), gitlab.project()), gitlab.x())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEAM_026"));

        Scenario empty = scenario("ge", URL_B);
        jdbc.update(
                "DELETE FROM team_project_participants WHERE team_project_id = ?", empty.project());
        perform(post(SYNC, empty.team(), empty.project()), empty.x())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEAM_026"));
        verify(fetcher, never()).fetch(eq("demo/fr1h-c"), anyList());
    }
}
