package com.vibenote.follow;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** WP-13b J4 회원 검색·추천 (docs/specs/WP-13b-social-settings.md AC17·AC18). */
@Transactional
class PeopleApiTest extends IntegrationTestBase {

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;

    private static final String SEARCH = "/api/users/search";
    private static final String RECOMMENDATIONS = "/api/users/recommendations";

    private long insertUser(String nickname) {
        jdbc.update(
                "INSERT INTO users (email, password_hash, nickname, level, bio) VALUES (?, 'hash',"
                        + " ?, 'JUNIOR', ?)",
                nickname + "@j4.test",
                nickname,
                nickname + " 소개");
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void follow(long follower, long following) {
        jdbc.update(
                "INSERT INTO follows (follower_id, following_id) VALUES (?, ?)",
                follower,
                following);
    }

    private void withdraw(long userId) {
        jdbc.update(
                "UPDATE users SET status = 'WITHDRAWN', withdrawn_at = NOW() WHERE id = ?", userId);
    }

    /** 추천 채우기(POPULAR)가 다른 데이터(시드 계정 등)와 섞이지 않게 이 테스트 밖 회원을 탈퇴로 둔다 (롤백된다). */
    private void onlyThese(List<Long> ids) {
        String in = String.join(",", ids.stream().map(String::valueOf).toList());
        jdbc.update(
                "UPDATE users SET status = 'WITHDRAWN', withdrawn_at = NOW() WHERE id NOT IN ("
                        + in
                        + ")");
    }

    private ResultActions perform(String url, long userId, String... params) throws Exception {
        var request = get(url).header(HttpHeaders.AUTHORIZATION, bearer(userId));
        for (int i = 0; i + 1 < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        return mockMvc.perform(request);
    }

    private String bearer(long userId) {
        return "Bearer " + tokenProvider.createAccessToken(userId, "USER");
    }

    // ── AC17 ──

    @Test
    void AC17_닉네임_같음_앞_일치_포함_순이고_나_탈퇴는_빠지며_following_followerCount가_있다() throws Exception {
        long me = insertUser("j4스프링me");
        long contains = insertUser("새j4스프링");
        long prefix = insertUser("j4스프링러버");
        long exact = insertUser("J4스프링");
        long gone = insertUser("j4스프링탈퇴");
        long fan = insertUser("j4팬");
        withdraw(gone);
        follow(me, prefix);
        follow(fan, prefix);

        perform(SEARCH, me, "q", "  j4스프링 ", "page", "1", "size", "20")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(
                        jsonPath("$.items[*].id")
                                .value(contains((int) exact, (int) prefix, (int) contains)))
                .andExpect(jsonPath("$.items[1].nickname").value("j4스프링러버"))
                .andExpect(jsonPath("$.items[1].level").value("JUNIOR"))
                .andExpect(jsonPath("$.items[1].bio").value("j4스프링러버 소개"))
                .andExpect(jsonPath("$.items[1].followerCount").value(2))
                .andExpect(jsonPath("$.items[1].following").value(true))
                .andExpect(jsonPath("$.items[0].following").value(false))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void AC17_퍼센트와_밑줄은_글자_그대로_찾는다() throws Exception {
        long me = insertUser("j4me2");
        long underscore = insertUser("j4_bar");
        insertUser("j4xbar");

        perform(SEARCH, me, "q", "j4_")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains((int) underscore)));
    }

    @Test
    void AC17_q가_비었거나_30자를_넘으면_400_비로그인은_401() throws Exception {
        long me = insertUser("j4me3");

        perform(SEARCH, me, "q", "   ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.q").exists());
        perform(SEARCH, me)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.q").exists());
        perform(SEARCH, me, "q", "가".repeat(31))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.q").exists());
        mockMvc.perform(get(SEARCH).param("q", "j4"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    // ── AC18 ──

    @Test
    void AC18_팔로잉이_팔로우한_사람을_겹치는_수_순으로_주고_모자라면_팔로워_많은_순으로_채운다() throws Exception {
        long u = insertUser("j4유");
        long a = insertUser("j4가나");
        long b = insertUser("j4다라");
        long x = insertUser("j4엑스");
        long y = insertUser("j4와이");
        long popular = insertUser("j4인기");
        long quiet = insertUser("j4조용");
        long followed = insertUser("j4이미");
        onlyThese(List.of(u, a, b, x, y, popular, quiet, followed));
        follow(u, a);
        follow(u, b);
        follow(u, followed);
        follow(a, x);
        follow(b, x);
        follow(a, y);
        follow(a, u); // 나 자신은 추천에 없다
        follow(b, followed); // 이미 팔로우한 사람도 없다
        follow(x, popular);
        follow(y, popular);
        follow(a, quiet);
        follow(b, quiet);
        follow(x, quiet);
        // quiet: 팔로워 3(a·b·x) 이지만 a·b가 팔로우하므로 mutual 2로 앞쪽에 온다

        perform(RECOMMENDATIONS, u)
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.items[*].id")
                                .value(contains((int) x, (int) quiet, (int) y, (int) popular)))
                .andExpect(jsonPath("$.items[0].reason").value("FOLLOWED_BY_FOLLOWING"))
                .andExpect(jsonPath("$.items[0].mutualCount").value(2))
                .andExpect(jsonPath("$.items[0].via.id").value(a))
                .andExpect(jsonPath("$.items[0].via.nickname").value("j4가나"))
                .andExpect(jsonPath("$.items[0].following").value(false))
                .andExpect(jsonPath("$.items[0].followerCount").value(2))
                .andExpect(jsonPath("$.items[2].mutualCount").value(1))
                .andExpect(jsonPath("$.items[3].reason").value("POPULAR"))
                .andExpect(jsonPath("$.items[3].mutualCount").value(0))
                .andExpect(jsonPath("$.items[3].via").value(nullValue()))
                .andExpect(jsonPath("$.items[3].followerCount").value(2));
    }

    @Test
    void AC18_팔로잉이_없으면_팔로워_많은_순_같으면_id_순이고_탈퇴_회원은_없다() throws Exception {
        long u = insertUser("j4혼자");
        long p1 = insertUser("j4하나");
        long p2 = insertUser("j4둘");
        long p3 = insertUser("j4셋");
        long gone = insertUser("j4탈퇴");
        onlyThese(List.of(u, p1, p2, p3, gone));
        follow(p1, p3);
        follow(p2, p3);
        follow(p3, p2);
        follow(p1, gone);
        follow(p2, gone);
        follow(p3, gone);
        withdraw(gone);
        // p1은 팔로워가 없어 활동 기록이 있어야 인기 채우기 후보가 된다 (#530)
        jdbc.update("INSERT INTO activities (user_id, type, target_id) VALUES (?, 'POST', 1)", p1);

        perform(RECOMMENDATIONS, u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains((int) p3, (int) p2, (int) p1)))
                .andExpect(jsonPath("$.items[0].reason").value("POPULAR"));
    }

    @Test
    void AC18_인기_채우기는_팔로워도_활동도_없는_빈_계정을_빼고_있는_만큼만_준다() throws Exception {
        long u = insertUser("j4나");
        long followedOnly = insertUser("j4팔로워만");
        long activeOnly = insertUser("j4활동만");
        long empty = insertUser("j4빈계정");
        long followsOnly = insertUser("j4팔로우만");
        long goneFan = insertUser("j4탈퇴팬");
        long fanOfGone = insertUser("j4탈퇴팬대상");
        onlyThese(List.of(u, followedOnly, activeOnly, empty, followsOnly, goneFan, fanOfGone));
        follow(followsOnly, followedOnly); // followsOnly는 남을 팔로우만 하고 팔로워·활동이 없다
        follow(goneFan, fanOfGone); // 탈퇴한 회원의 팔로우는 팔로워로 세지 않는다
        withdraw(goneFan);
        jdbc.update(
                "INSERT INTO activities (user_id, type, target_id) VALUES (?, 'POST', 1)",
                activeOnly);

        perform(RECOMMENDATIONS, u)
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.items[*].id")
                                .value(contains((int) followedOnly, (int) activeOnly)))
                .andExpect(jsonPath("$.items[1].reason").value("POPULAR"))
                .andExpect(jsonPath("$.items[1].followerCount").value(0));
    }

    @Test
    void AC18_비로그인은_401() throws Exception {
        mockMvc.perform(get(RECOMMENDATIONS))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }
}
