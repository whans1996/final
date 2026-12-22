package com.vibenote.user;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** FR-1b AC19·AC21~AC23·AC26 {@code GET·PUT /api/users/me/onboarding}. */
class OnboardingControllerTest extends UserTestSupport {

    private ResultActions getOnboarding(long userId) throws Exception {
        return mockMvc.perform(
                get("/api/users/me/onboarding").header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private ResultActions putOnboarding(long userId, Map<String, Object> body) throws Exception {
        return mockMvc.perform(
                put("/api/users/me/onboarding")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)));
    }

    private static Map<String, Object> body(Object... kv) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) map.put((String) kv[i], kv[i + 1]);
        return map;
    }

    @Test
    void FR1b_AC26_새_회원은_아무것도_안_한_상태다() throws Exception {
        long u = createUser("onb-new@vibenote.dev", "onbnew");
        getOnboarding(u)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.welcomeDoneAt").value(nullValue()))
                .andExpect(jsonPath("$.hasProject").value(nullValue()))
                .andExpect(jsonPath("$.coachSeen", empty()));
    }

    @Test
    void FR1b_AC19_AC26_3질문을_마치면_시각과_프로젝트_여부가_남고_다시_보내도_처음_시각이_그대로다() throws Exception {
        long u = createUser("onb-done@vibenote.dev", "onbdone");
        putOnboarding(u, body("welcomeDone", true, "hasProject", true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.welcomeDoneAt").value(notNullValue()))
                .andExpect(jsonPath("$.hasProject").value(true));
        String first =
                jdbc.queryForObject(
                        "SELECT welcome_done_at FROM user_onboarding WHERE user_id = ?",
                        String.class,
                        u);
        jdbc.update(
                "UPDATE user_onboarding SET welcome_done_at = '2026-12-01 09:00:00' WHERE user_id ="
                        + " ?",
                u);
        // 말풍선만 보낸 PUT은 3질문 기록을 건드리지 않는다
        putOnboarding(u, body("coachSeen", List.of("analyze-start")))
                .andExpect(jsonPath("$.welcomeDoneAt").value("2026-12-01T09:00:00"))
                .andExpect(jsonPath("$.hasProject").value(true))
                .andExpect(jsonPath("$.coachSeen", contains("analyze-start")));
        putOnboarding(u, body("welcomeDone", true))
                .andExpect(jsonPath("$.welcomeDoneAt").value("2026-12-01T09:00:00"));
        // false는 마친 기록을 지우지 않는다 (다시 묻지 않는다)
        putOnboarding(u, body("welcomeDone", false))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.welcomeDoneAt").value("2026-12-01T09:00:00"));
        org.assertj.core.api.Assertions.assertThat(first).isNotNull();
    }

    @Test
    void FR1b_AC22_AC23_본_말풍선은_겹치지_않게_더해지고_빈_배열로_지운다() throws Exception {
        long u = createUser("onb-coach@vibenote.dev", "onbcoach");
        putOnboarding(u, body("coachSeen", List.of("analyze-start", "map", "analyze-start")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coachSeen", contains("analyze-start", "map")));
        getOnboarding(u).andExpect(jsonPath("$.coachSeen", contains("analyze-start", "map")));
        // 다른 탭이 "그만 보기"(off)를 남긴 뒤, 그것을 모르는 탭이 방금 본 key만 보내도 off가 남는다 (reviewer)
        putOnboarding(u, body("coachSeen", List.of("off")));
        putOnboarding(u, body("coachSeen", List.of("map", "concept-cards")))
                .andExpect(
                        jsonPath(
                                "$.coachSeen",
                                contains("analyze-start", "map", "off", "concept-cards")));
        putOnboarding(u, body("coachSeen", List.of())).andExpect(jsonPath("$.coachSeen", empty()));
        putOnboarding(u, body("coachSeen", List.of("map")))
                .andExpect(jsonPath("$.coachSeen", contains("map")));
    }

    @Test
    void FR1b_AC26_말풍선_key_형식이_틀리거나_너무_많으면_400이다() throws Exception {
        long u = createUser("onb-bad@vibenote.dev", "onbbad");
        putOnboarding(u, body("coachSeen", List.of("<script>")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        List<String> many = new java.util.ArrayList<>();
        for (int i = 0; i < 101; i++) many.add("k" + i);
        putOnboarding(u, body("coachSeen", many)).andExpect(status().isBadRequest());
        // 나눠 보내 더해도 100개를 넘지 못한다
        putOnboarding(u, body("coachSeen", many.subList(0, 100))).andExpect(status().isOk());
        putOnboarding(u, body("coachSeen", List.of("one-more")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
        getOnboarding(u).andExpect(jsonPath("$.coachSeen.length()").value(100));
    }

    @Test
    void FR1b_AC26_본인만_읽고_쓴다_토큰이_없으면_401() throws Exception {
        long a = createUser("onb-a@vibenote.dev", "onba");
        long b = createUser("onb-b@vibenote.dev", "onbb");
        putOnboarding(a, body("welcomeDone", true));
        getOnboarding(b).andExpect(jsonPath("$.welcomeDoneAt").value(nullValue()));
        mockMvc.perform(get("/api/users/me/onboarding")).andExpect(status().isUnauthorized());
    }
}
