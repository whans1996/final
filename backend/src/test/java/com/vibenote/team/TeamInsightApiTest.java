package com.vibenote.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/** FR-1h 팀 히트맵·개인 레이더·자세히 공유·작성 × 이해 (docs/specs/FR-1-flow-redesign.md 2.8절 AC88~AC96·AC98). */
class TeamInsightApiTest extends TeamInsightTestSupport {

    private static final String HEATMAP = "/api/teams/{id}/projects/{projectId}/heatmap";
    private static final String MY_RADAR = "/api/teams/{id}/projects/{projectId}/me/radar";
    private static final String MEMBER_RADAR =
            "/api/teams/{id}/projects/{projectId}/members/{userId}/radar";
    private static final String SHARE_DETAIL = "/api/teams/{id}/me/share-detail";
    private static final String GITHUB_LOGIN =
            "/api/teams/{id}/projects/{projectId}/me/github-login";
    private static final String AUTHORS = "/api/teams/{id}/projects/{projectId}/authors";
    private static final String URL_A = "https://github.com/demo/fr1h-a";

    // ── AC88·AC89 히트맵 ──

    @Test
    void AC88_AC89_히트맵은_모듈x영역_칸의_합계만_주고_이름과_아이디가_없다() throws Exception {
        Scenario s = scenario("hm", URL_A);
        solve(s.bx(), true, false); // X: BE 맞음, FE 틀림
        solve(s.bm(), true, true); // M: 둘 다 맞음
        solve(s.bn(), false, true); // N: BE 틀림, FE 맞음
        explain(s.bm(), true); // M: 흐름(컨트롤러→매퍼) 설명 통과 → auth BE +1, user DB +1

        String body =
                perform(get(HEATMAP, s.team(), s.project()), s.x())
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.areas", contains("FE", "BE", "NETWORK", "CS", "DB")))
                        .andExpect(jsonPath("$.contributorCount").value(3))
                        .andExpect(jsonPath("$.hidden").value(false))
                        .andExpect(jsonPath("$.cells", hasSize(3)))
                        // 모듈 이름순: backend/.../auth(BE) → backend/.../user(DB) →
                        // frontend/src/views(FE)
                        .andExpect(jsonPath("$.cells[0].module").value(AUTH_MODULE))
                        .andExpect(jsonPath("$.cells[0].area").value("BE"))
                        .andExpect(jsonPath("$.cells[0].understood").value(3))
                        .andExpect(jsonPath("$.cells[0].total").value(4))
                        .andExpect(jsonPath("$.cells[1].module").value(USER_MODULE))
                        .andExpect(jsonPath("$.cells[1].area").value("DB"))
                        .andExpect(jsonPath("$.cells[1].understood").value(1))
                        .andExpect(jsonPath("$.cells[1].total").value(1))
                        .andExpect(jsonPath("$.cells[2].module").value(VIEW_MODULE))
                        .andExpect(jsonPath("$.cells[2].area").value("FE"))
                        .andExpect(jsonPath("$.cells[2].understood").value(2))
                        .andExpect(jsonPath("$.cells[2].total").value(3))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        // 응답 검사: 사람 이름·아이디·순위가 없다
        assertThat(body)
                .doesNotContain("userId")
                .doesNotContain("nickname")
                .doesNotContain("fr1hhm")
                .doesNotContain("rank");
    }

    @Test
    void AC88_HIDDEN은_빠지고_합계로_한_명을_알아낼_수_있으면_칸을_비운다() throws Exception {
        Scenario s = scenario("hh", URL_A);
        solve(s.bx(), true, true);
        solve(s.bm(), false, false);
        solve(s.bn(), true, true);
        shareLevel(s.team(), s.n(), "HIDDEN");

        // 보는 사람 X를 빼면 SUMMARY는 M 하나 → 합계에서 M을 역산할 수 있다
        perform(get(HEATMAP, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contributorCount").value(2))
                .andExpect(jsonPath("$.hidden").value(true))
                .andExpect(jsonPath("$.cells", hasSize(0)));
    }

    @Test
    void AC89_멤버가_아니면_404_TEAM_404_다른_팀_프로젝트면_TEAM_016() throws Exception {
        Scenario s = scenario("hn", URL_A);
        long outsider = insertUser("fr1hhnout", "JUNIOR");
        perform(get(HEATMAP, s.team(), s.project()), outsider)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        perform(get(HEATMAP, s.team(), 999999L), s.x())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_016"));
        perform(get(HEATMAP, s.team(), s.project()), (Long) null)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void AC93_작성_지도도_멤버가_아니면_TEAM_404_다른_팀_프로젝트면_TEAM_016() throws Exception {
        Scenario s = scenario("an", URL_A);
        Scenario other = scenario("ao", "https://github.com/demo/fr1h-o");
        long outsider = insertUser("fr1hanout", "JUNIOR");
        String body = "{\"files\":[{\"path\":\"%s\",\"userIds\":[]}]}".formatted(AUTH_CONTROLLER);
        perform(get(AUTHORS, s.team(), s.project()), outsider)
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        perform(post(AUTHORS + "/sync", s.team(), s.project()), outsider)
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        perform(put(AUTHORS, s.team(), s.project()), outsider, body)
                .andExpect(jsonPath("$.code").value("TEAM_404"));
        // 내 팀 id에 다른 팀의 프로젝트 id를 붙이면 그 팀 프로젝트를 찾을 수 없다
        perform(get(AUTHORS, s.team(), other.project()), s.x())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_016"));
        perform(post(AUTHORS + "/sync", s.team(), other.project()), s.x())
                .andExpect(jsonPath("$.code").value("TEAM_016"));
        perform(put(AUTHORS, s.team(), other.project()), s.x(), body)
                .andExpect(jsonPath("$.code").value("TEAM_016"));
    }

    @Test
    void AC95_숨김_팀원은_설명할_수_있어도_설명할_수_있는_사람_수에_들지_않는다() throws Exception {
        Scenario s = scenario("ah", URL_A);
        shareLevel(s.team(), s.m(), "DETAIL");
        shareLevel(s.team(), s.n(), "HIDDEN");
        solve(s.bm(), true, true);
        solve(s.bn(), true, true); // N도 맞혔지만 숨김
        solve(s.bx(), false, true);
        author(s.project(), AUTH_CONTROLLER, s.m(), "m-dev", 4, true);

        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].module").value(AUTH_MODULE))
                .andExpect(jsonPath("$.modules[0].explainerCount").value(1))
                .andExpect(jsonPath("$.modules[0].busFactorOne").value(true));
    }

    @Test
    void AC92_핵심_파일은_요청_경로_단원만이고_선택_단원_파일은_넣지_않는다() throws Exception {
        Scenario s = scenario("ac", URL_A);
        long custom =
                flowUnit(
                        s.bx().analysisId(),
                        101,
                        "내가 고른 화면",
                        s.bx().viewFile(),
                        LOGIN_VIEW,
                        "vue",
                        s.bx().viewFile(),
                        LOGIN_VIEW,
                        "vue");
        jdbc.update("UPDATE analysis_flow_units SET source = 'CUSTOM' WHERE id = ?", custom);

        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files", hasSize(2)))
                .andExpect(jsonPath("$.files[0].path").value(AUTH_CONTROLLER))
                .andExpect(jsonPath("$.files[1].path").value(USER_MAPPER));
    }

    // ── AC90 레이더 ──

    @Test
    void AC90_내_레이더는_내_값과_목표_직무_요구선이고_남의_것은_403() throws Exception {
        Scenario s = scenario("rd", URL_A);
        careerGoal(s.x(), "BACKEND");
        solve(s.bx(), true, false);
        solve(s.bm(), true, true);
        shareLevel(s.team(), s.m(), "DETAIL"); // 자세히 공유여도 레이더는 본인만

        perform(get(MY_RADAR, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobRole").value("BACKEND"))
                .andExpect(jsonPath("$.jobRoleLabel").value("백엔드"))
                .andExpect(jsonPath("$.participating").value(true))
                .andExpect(jsonPath("$.axes", hasSize(5)))
                .andExpect(jsonPath("$.axes[0].area").value("FE"))
                .andExpect(jsonPath("$.axes[0].mine").value(0))
                .andExpect(jsonPath("$.axes[0].required").value(30))
                .andExpect(jsonPath("$.axes[1].area").value("BE"))
                .andExpect(jsonPath("$.axes[1].mine").value(100))
                .andExpect(jsonPath("$.axes[1].required").value(80))
                .andExpect(jsonPath("$.axes[2].mine", nullValue()));

        perform(get(MEMBER_RADAR, s.team(), s.project(), s.x()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.axes[1].mine").value(100));
        perform(get(MEMBER_RADAR, s.team(), s.project(), s.m()), s.x())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TEAM_024"));
    }

    @Test
    void AC90_목표_직무가_없으면_아직_모름_요구선() throws Exception {
        Scenario s = scenario("ru", URL_A);
        perform(get(MY_RADAR, s.team(), s.project()), s.n())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobRole").value("UNDECIDED"))
                .andExpect(jsonPath("$.axes[0].required").value(50))
                .andExpect(jsonPath("$.axes[0].mine", nullValue()));
    }

    // ── AC91 자세히 공유 ──

    @Test
    void AC91_자세히_공유를_켠_사람만_팀원별_값이_보이고_기본은_꺼짐() throws Exception {
        Scenario s = scenario("sd", URL_A);
        solve(s.bm(), true, true);

        // 기본(꺼짐): X는 M의 풀이를 보지 못한다
        perform(get(PROJECT, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[1].userId").value(s.m()))
                .andExpect(jsonPath("$.members[1].lastAttempt", nullValue()));

        perform(put(SHARE_DETAIL, s.team()), s.m(), "{\"enabled\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.shareLevel").value("DETAIL"));
        perform(get(PROJECT, s.team(), s.project()), s.x())
                .andExpect(jsonPath("$.members[1].lastAttempt.score").value(2));

        perform(put(SHARE_DETAIL, s.team()), s.m(), "{\"enabled\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.shareLevel").value("SUMMARY"));
        perform(get(PROJECT, s.team(), s.project()), s.x())
                .andExpect(jsonPath("$.members[1].lastAttempt", nullValue()));
    }

    @Test
    void AC91_숨김은_끄기로_합계에_다시_들어가지_않고_enabled가_없으면_400() throws Exception {
        Scenario s = scenario("sh", URL_A);
        shareLevel(s.team(), s.n(), "HIDDEN");
        perform(put(SHARE_DETAIL, s.team()), s.n(), "{\"enabled\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shareLevel").value("HIDDEN"));
        perform(put(SHARE_DETAIL, s.team()), s.n(), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        long outsider = insertUser("fr1hshout", "JUNIOR");
        perform(put(SHARE_DETAIL, s.team()), outsider, "{\"enabled\":true}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_404"));
    }

    // ── AC98 GitHub 아이디 ──

    @Test
    void AC98_참여자는_GitHub_아이디를_저장하고_참여하지_않으면_409() throws Exception {
        Scenario s = scenario("gl", URL_A);
        perform(put(GITHUB_LOGIN, s.team(), s.project()), s.m(), "{\"githubLogin\":\" m-dev \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.githubLogin").value("m-dev"));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT github_login FROM team_project_participants WHERE"
                                        + " team_project_id = ? AND user_id = ?",
                                String.class,
                                s.project(),
                                s.m()))
                .isEqualTo("m-dev");
        perform(get(AUTHORS, s.team(), s.project()), s.m())
                .andExpect(jsonPath("$.me.participating").value(true))
                .andExpect(jsonPath("$.me.githubLogin").value("m-dev"));

        // 같은 팀 프로젝트에서 다른 팀원이 쓰는 아이디는 대소문자가 달라도 받지 않는다 (남의 커밋과 짝지어지지 않게)
        perform(put(GITHUB_LOGIN, s.team(), s.project()), s.x(), "{\"githubLogin\":\"M-Dev\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.githubLogin").exists());

        perform(put(GITHUB_LOGIN, s.team(), s.project()), s.m(), "{\"githubLogin\":\"-bad\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.githubLogin").exists());
        perform(put(GITHUB_LOGIN, s.team(), s.project()), s.m(), "{\"githubLogin\":\"\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.githubLogin", nullValue()));

        jdbc.update(
                "DELETE FROM team_project_participants WHERE team_project_id = ? AND user_id = ?",
                s.project(),
                s.n());
        perform(put(GITHUB_LOGIN, s.team(), s.project()), s.n(), "{\"githubLogin\":\"n-dev\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEAM_025"));
    }

    // ── AC93 확인·수정 저장 ──

    @Test
    void AC93_팀이_만든_사람을_저장하면_확정되고_팀원이_아닌_ID는_400() throws Exception {
        Scenario s = scenario("sa", URL_A);
        author(s.project(), AUTH_CONTROLLER, null, "stranger", 5, false);
        author(s.project(), AUTH_CONTROLLER, s.m(), "m-dev", 3, false);

        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canSync").value(true))
                .andExpect(jsonPath("$.files[0].path").value(AUTH_CONTROLLER))
                .andExpect(jsonPath("$.files[0].module").value(AUTH_MODULE))
                .andExpect(jsonPath("$.files[0].confirmed").value(false))
                .andExpect(jsonPath("$.files[0].authors", hasSize(2)))
                .andExpect(jsonPath("$.files[0].authors[0].githubLogin").value("stranger"))
                .andExpect(jsonPath("$.files[0].authors[0].userId", nullValue()))
                .andExpect(jsonPath("$.files[0].authors[1].userId").value(s.m()));

        String json =
                "{\"files\":[{\"path\":\"%s\",\"userIds\":[%d,%d]}]}"
                        .formatted(AUTH_CONTROLLER, s.m(), s.n());
        perform(put(AUTHORS, s.team(), s.project()), s.n(), json)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files[0].confirmed").value(true))
                .andExpect(jsonPath("$.files[0].authors", hasSize(2)))
                .andExpect(jsonPath("$.files[0].authors[0].userId").value(s.m()))
                .andExpect(jsonPath("$.files[0].authors[0].commits").value(3))
                .andExpect(jsonPath("$.files[0].authors[1].userId").value(s.n()));

        long outsider = insertUser("fr1hsaout", "JUNIOR");
        perform(
                        put(AUTHORS, s.team(), s.project()),
                        s.n(),
                        "{\"files\":[{\"path\":\"%s\",\"userIds\":[%d]}]}"
                                .formatted(AUTH_CONTROLLER, outsider))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.files").exists());
        perform(put(AUTHORS, s.team(), s.project()), s.n(), "{\"files\":[]}")
                .andExpect(status().isBadRequest());
        // 흐름 단계 파일도, 이미 저장된 경로도 아니면 받지 않는다 (행이 끝없이 늘지 않게)
        perform(
                        put(AUTHORS, s.team(), s.project()),
                        s.n(),
                        "{\"files\":[{\"path\":\"anything/else.txt\",\"userIds\":[%d]}]}"
                                .formatted(s.m()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.files").exists());
    }

    // ── AC95·AC96 작성 × 이해 ──

    @Test
    void AC95_AC96_만든_사람만_아는_모듈과_버스_팩터_1을_표시하고_격차_카드를_준다() throws Exception {
        Scenario s = scenario("au", URL_A);
        solve(s.bx(), false, true); // X: auth 틀림
        solve(s.bm(), true, true); // M: auth 맞음 → 설명 가능
        solve(s.bn(), false, true); // N: auth 틀림
        author(s.project(), AUTH_CONTROLLER, s.m(), "m-dev", 4, true);
        // 자세히 공유한 팀원끼리면 "만든 사람만 안다"를 보인다 (SUMMARY가 한 명만 남으면 #454로 모두 숨겨진다)
        shareLevel(s.team(), s.m(), "DETAIL");
        shareLevel(s.team(), s.n(), "DETAIL");

        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].module").value(AUTH_MODULE))
                .andExpect(jsonPath("$.modules[0].authorCount").value(1))
                .andExpect(jsonPath("$.modules[0].explainerCount").value(1))
                .andExpect(jsonPath("$.modules[0].onlyAuthorsKnow").value(true))
                .andExpect(jsonPath("$.modules[0].busFactorOne").value(true))
                .andExpect(jsonPath("$.modules[0].gap").value(true))
                .andExpect(
                        jsonPath("$.modules[0].suggestedFlowUnit.analysisId")
                                .value(s.bx().analysisId()))
                .andExpect(
                        jsonPath("$.modules[0].suggestedFlowUnit.flowUnitId")
                                .value(s.bx().flowUnitId()))
                .andExpect(jsonPath("$.modules[0].suggestedFlowUnit.title").value("로그인"))
                .andExpect(jsonPath("$.modules[0].askUserIds", contains((int) s.m())));

        // 만든 사람 본인에게는 자기에게 질문하는 후보가 없다
        perform(get(AUTHORS, s.team(), s.project()), s.m())
                .andExpect(jsonPath("$.modules[0].askUserIds", hasSize(0)));
    }

    @Test
    void AC95_합계만_공개한_만든_사람_한_명이면_만든_사람만_아는지를_숨긴다() throws Exception {
        Scenario s = scenario("as", URL_A);
        solve(s.bx(), false, true);
        solve(s.bm(), true, true); // M(SUMMARY)만 auth를 맞힘
        solve(s.bn(), false, true);
        author(s.project(), AUTH_CONTROLLER, s.m(), "m-dev", 4, true);

        // 만든 사람 이름(M)과 "만든 사람만 안다"를 함께 보이면 M의 이해 여부가 드러난다 (#454)
        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].module").value(AUTH_MODULE))
                .andExpect(jsonPath("$.modules[0].onlyAuthorsKnow").value(nullValue()))
                .andExpect(jsonPath("$.modules[0].gap").value(true));
    }

    @Test
    void AC95_합계만_공개한_만든_사람_한_명이면_만든_사람이_못_맞혀도_숨긴다() throws Exception {
        Scenario s = scenario("at", URL_A);
        solve(s.bx(), false, true);
        solve(s.bm(), false, true); // 만든 사람 M은 auth를 틀림
        solve(s.bn(), true, true); // N만 맞힘
        author(s.project(), AUTH_CONTROLLER, s.m(), "m-dev", 4, true);

        // 맞혔을 때만 가리면 "가리지 않았다 = M은 설명 못 한다"가 드러난다. 값과 관계없이 가린다
        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].module").value(AUTH_MODULE))
                .andExpect(jsonPath("$.modules[0].explainerCount").value(1))
                .andExpect(jsonPath("$.modules[0].onlyAuthorsKnow").value(nullValue()))
                .andExpect(jsonPath("$.modules[0].busFactorOne").value(true))
                .andExpect(jsonPath("$.modules[0].gap").value(true));
    }

    @Test
    void AC95_만든_사람이_아닌_쪽의_합계만_공개_팀원이_한_명이어도_숨긴다() throws Exception {
        Scenario s = scenario("ao", URL_A);
        long p = insertUser("fr1haop", "JUNIOR");
        addMember(s.team(), p, BASE.plusMinutes(3));
        Base bp = base(p, URL_A, "ao4p");
        participate(s.project(), p);
        solve(s.bx(), false, true); // 보는 사람 X는 설명 못 함
        solve(s.bm(), false, true);
        solve(s.bn(), false, true);
        solve(bp, true, true); // 만든 사람이 아닌 P만 설명할 수 있다
        author(s.project(), AUTH_CONTROLLER, s.m(), "m-dev", 4, true);
        author(s.project(), AUTH_CONTROLLER, s.n(), "n-dev", 2, true);

        // 만든 사람 쪽 SUMMARY는 둘이지만, 아닌 쪽 SUMMARY는 P 하나라 "만든 사람만 아는 것은 아님"이면 P가 설명자로 드러난다 (PR #607
        // Codex)
        String auth = "$.modules[?(@.module=='%s')].".formatted(AUTH_MODULE);
        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath(auth + "authorCount").value(2))
                .andExpect(jsonPath(auth + "explainerCount").value(1))
                .andExpect(jsonPath(auth + "onlyAuthorsKnow").value(contains(nullValue())));
    }

    @Test
    void AC88_흐름_확인_문항도_그_단계_파일의_영역으로_센다() throws Exception {
        Scenario s = scenario("fq", URL_A);
        // 개념 없이 흐름 단원 2단계(사용자 매퍼, DB 층)에 붙은 흐름 확인 문항만 맞힌다 (PR #607 Codex)
        long q = flowQuestion(s.bx().quizId(), s.bx().flowUnitId(), 2);
        insertAttempt(s.bx().quizId(), s.x(), BASE.plusHours(2), answers(q, true));

        String db = "$.axes[?(@.area=='DB')].";
        perform(get(MY_RADAR, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath(db + "understood").value(1))
                .andExpect(jsonPath(db + "total").value(1))
                .andExpect(jsonPath(db + "mine").value(100));
    }

    @Test
    void AC95_가린_값이_격차_표시로_드러나지_않는다() throws Exception {
        Scenario s = scenario("av", URL_A);
        solve(s.bx(), true, true); // 보는 사람 X(만든 사람)도 맞힘
        solve(s.bm(), true, true); // 합계만 공개한 만든 사람 M도 맞힘 → 설명자는 모두 만든 사람
        solve(s.bn(), false, true);
        author(s.project(), AUTH_CONTROLLER, s.m(), "m-dev", 4, true);
        author(s.project(), AUTH_CONTROLLER, s.x(), "x-dev", 2, true);

        // 버스 팩터도 아니고 설명자도 있는데 격차라고 하면 "만든 사람만 안다 = M이 설명할 수 있다"가 드러난다
        // (매퍼 모듈은 설명자가 없어 격차라 먼저 온다 → 이름으로 고른다)
        String auth = "$.modules[?(@.module=='%s')].".formatted(AUTH_MODULE);
        perform(get(AUTHORS, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath(auth + "authorCount").value(2))
                .andExpect(jsonPath(auth + "explainerCount").value(2))
                .andExpect(jsonPath(auth + "onlyAuthorsKnow").value(contains(nullValue())))
                .andExpect(jsonPath(auth + "gap").value(false))
                .andExpect(jsonPath(auth + "suggestedFlowUnit").value(contains(nullValue())));
    }

    @Test
    void AC95_흐름_설명은_한_번_통과했으면_다시_내서_떨어져도_설명할_수_있는_사람이다() throws Exception {
        Scenario s = scenario("af", URL_A);
        solve(s.bm(), true, true);
        solve(s.bx(), false, true);
        explain(s.bn(), true);
        explainAt(s.bn(), false, BASE.plusHours(6)); // 나중에 다시 내서 떨어짐 (개인 화면은 통과 그대로)
        author(s.project(), AUTH_CONTROLLER, s.m(), "m-dev", 4, true);

        perform(get(AUTHORS, s.team(), s.project()), s.m())
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath(
                                        "$.modules[?(@.module=='%s')].explainerCount"
                                                .formatted(AUTH_MODULE))
                                .value(2));
    }

    @Test
    void AC88_일부_문항만_다시_풀어도_앞서_푼_문항은_집계에_남는다() throws Exception {
        Scenario s = scenario("pa", URL_A);
        solve(s.bx(), true, false);
        solve(s.bm(), true, true);
        solve(s.bn(), false, true);
        // M이 나중에 FE 문항 하나만 다시 풀어 틀렸다 (흐름 확인·오답 다시 풀기 같은 부분 풀이)
        insertAttempt(
                s.bm().quizId(), s.m(), BASE.plusHours(5), answers(s.bm().feQuestion(), false));

        perform(get(HEATMAP, s.team(), s.project()), s.x())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contributorCount").value(3))
                .andExpect(jsonPath("$.cells", hasSize(2)))
                // BE: M의 앞선 답(맞음)이 그대로 남는다
                .andExpect(jsonPath("$.cells[0].module").value(AUTH_MODULE))
                .andExpect(jsonPath("$.cells[0].understood").value(2))
                .andExpect(jsonPath("$.cells[0].total").value(3))
                // FE: M의 마지막 답(틀림)으로 바뀐다
                .andExpect(jsonPath("$.cells[1].module").value(VIEW_MODULE))
                .andExpect(jsonPath("$.cells[1].understood").value(1))
                .andExpect(jsonPath("$.cells[1].total").value(3));
    }

    @Test
    void AC91_숨김이던_사람이_켜면_자세히_공유가_되고_끄면_합계만이다() throws Exception {
        Scenario s = scenario("sh", URL_A);
        shareLevel(s.team(), s.m(), "HIDDEN");

        perform(put(SHARE_DETAIL, s.team()), s.m(), "{\"enabled\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.shareLevel").value("DETAIL"));
        perform(put(SHARE_DETAIL, s.team()), s.m(), "{\"enabled\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.shareLevel").value("SUMMARY"));
    }

    @Test
    void AC95_흐름_설명을_통과하면_만든_사람이_아니어도_설명할_수_있는_사람이다() throws Exception {
        Scenario s = scenario("ae", URL_A);
        solve(s.bm(), true, true);
        explain(s.bn(), true); // N은 퀴즈 없이 흐름 설명 통과
        explain(s.bx(), false);
        author(s.project(), AUTH_CONTROLLER, s.m(), "m-dev", 4, true);

        // 만든 사람 M 본인이 본다 (남이 보면 합계만 공개한 만든 사람 한 명이라 "만든 사람만 아는지"를 가린다)
        perform(get(AUTHORS, s.team(), s.project()), s.m())
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath(
                                        "$.modules[?(@.module=='%s')].explainerCount"
                                                .formatted(AUTH_MODULE))
                                .value(2))
                .andExpect(
                        jsonPath(
                                        "$.modules[?(@.module=='%s')].onlyAuthorsKnow"
                                                .formatted(AUTH_MODULE))
                                .value(false))
                .andExpect(
                        jsonPath("$.modules[?(@.module=='%s')].busFactorOne".formatted(AUTH_MODULE))
                                .value(false));
    }

    // ── #596 모듈 이름 통일 ──

    @Test
    void ISSUE596_팀원_분석마다_모듈_이름이_달라도_같은_파일은_한_모듈로_센다() throws Exception {
        Scenario s = scenario("mk", URL_A);
        // X의 분석만 전체 해설(AX-1)을 돌려 컨트롤러·매퍼가 합쳐진 모듈에 들었다. M·N의 분석에는 모듈이 없다
        String merged = "backend/src/main/java/com/demo";
        moduleKey(s.bx().controllerFile(), merged);
        moduleKey(s.bx().mapperFile(), merged);
        solve(s.bx(), true, false);
        solve(s.bm(), true, true);
        solve(s.bn(), false, true);
        author(s.project(), AUTH_CONTROLLER, s.m(), "m-dev", 4, true);

        // 히트맵: 세 사람의 BE 문항이 폴더 이름(.../auth) 행과 모듈 이름 행으로 갈리지 않고 한 행이다
        perform(get(HEATMAP, s.team(), s.project()), s.m())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cells", hasSize(2)))
                .andExpect(jsonPath("$.cells[0].module").value(merged))
                .andExpect(jsonPath("$.cells[0].area").value("BE"))
                .andExpect(jsonPath("$.cells[0].understood").value(2))
                .andExpect(jsonPath("$.cells[0].total").value(3))
                .andExpect(jsonPath("$.cells[1].module").value(VIEW_MODULE));
        // 작성 지도: 모듈이 없는 분석을 가진 N이 봐도 같은 이름이고 설명할 수 있는 사람이 한 묶음이다
        perform(get(AUTHORS, s.team(), s.project()), s.n())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files[0].path").value(AUTH_CONTROLLER))
                .andExpect(jsonPath("$.files[0].module").value(merged))
                .andExpect(jsonPath("$.files[1].module").value(merged))
                .andExpect(jsonPath("$.modules", hasSize(1)))
                .andExpect(jsonPath("$.modules[0].module").value(merged))
                .andExpect(jsonPath("$.modules[0].authorCount").value(1))
                .andExpect(jsonPath("$.modules[0].explainerCount").value(2));
    }
}
