package com.vibenote.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.security.JwtTokenProvider;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * 강사 리뷰 23번: 권한 확인 뒤 {@link RequestValidator}로 검증하는 다섯 Service(글·댓글·팀·팀 분석·피어 질문)의 400 응답이 {@code
 * COMMON_400}과 필드 이름순 details로 같고, 권한 오류가 400보다 먼저 나온다.
 */
@Transactional
class RequestValidatorApiTest extends IntegrationTestBase {

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenProvider tokenProvider;

    private long owner;
    private long member;
    private long outsider;
    private long team;

    @BeforeEach
    void setUp() {
        owner = insertUser("rvo");
        member = insertUser("rvm");
        outsider = insertUser("rvx");
        LocalDateTime at = LocalDateTime.of(2026, 12, 1, 9, 0);
        jdbc.update(
                "INSERT INTO teams (name, owner_id, invite_code, created_at, updated_at) VALUES"
                        + " ('팀', ?, 'RV010101', ?, ?)",
                owner,
                at,
                at);
        team = lastId();
        for (long id : new long[] {owner, member}) {
            jdbc.update(
                    "INSERT INTO team_members (team_id, user_id, role, joined_at) VALUES (?, ?, ?,"
                            + " ?)",
                    team,
                    id,
                    id == owner ? "OWNER" : "MEMBER",
                    at);
        }
    }

    @Test
    void 글_수정은_403이_먼저이고_400은_필드_이름순이다() throws Exception {
        long postId = insertPost(owner);
        String bad = "{\"title\":\" \",\"content\":\"\",\"boardType\":\"X\"}";

        perform(put("/api/posts/{id}", postId), outsider, bad).andExpect(status().isForbidden());
        assertBadRequest(
                perform(put("/api/posts/{id}", postId), owner, bad),
                "{\"boardType\":\"게시판은 QNA, REVIEW, FREE 중 하나여야 합니다.\","
                        + "\"content\":\"본문을 입력해 주세요.\",\"title\":\"제목을 입력해 주세요.\"}");
    }

    @Test
    void 댓글_수정은_403이_먼저이고_400이다() throws Exception {
        long postId = insertPost(owner);
        jdbc.update(
                "INSERT INTO comments (post_id, user_id, content) VALUES (?, ?, '댓글')",
                postId,
                owner);
        long commentId = lastId();
        String bad = "{\"content\":\" \"}";

        perform(put("/api/posts/{p}/comments/{c}", postId, commentId), outsider, bad)
                .andExpect(status().isForbidden());
        assertBadRequest(
                perform(put("/api/posts/{p}/comments/{c}", postId, commentId), owner, bad),
                "{\"content\":\"댓글 내용을 입력해 주세요.\"}");
    }

    @Test
    void 팀_수정은_403이_먼저이고_400은_필드_이름순이다() throws Exception {
        String bad = "{\"name\":\" \",\"description\":\"" + "가".repeat(201) + "\"}";

        perform(put("/api/teams/{id}", team), member, bad).andExpect(status().isForbidden());
        assertBadRequest(
                perform(put("/api/teams/{id}", team), owner, bad),
                "{\"description\":\"소개는 200자 이하로 입력해 주세요.\",\"name\":\"팀 이름을 입력해 주세요.\"}");
    }

    @Test
    void 팀_분석_공유와_내용_공개는_404가_먼저이고_400이다() throws Exception {
        perform(post("/api/teams/{id}/analyses", team), outsider, "{}")
                .andExpect(status().isNotFound());
        assertBadRequest(
                perform(post("/api/teams/{id}/analyses", team), member, "{}"),
                "{\"analysisId\":\"공유할 분석을 골라 주세요.\"}");
        assertBadRequest(
                perform(put("/api/teams/{id}/analyses/{a}", team, 1), member, "{}"),
                "{\"openContent\":\"내용 공개 여부를 골라 주세요.\"}");
    }

    @Test
    void 피어_질문은_404가_먼저이고_400은_필드_이름순이다() throws Exception {
        String bad = "{\"question\":\" \",\"path\":\"" + "a".repeat(301) + "\"}";

        perform(post("/api/teams/{id}/peer-questions", team), outsider, bad)
                .andExpect(status().isNotFound());
        assertBadRequest(
                perform(post("/api/teams/{id}/peer-questions", team), member, bad),
                "{\"path\":\"폴더 경로는 300자 이하로 입력해 주세요.\",\"question\":\"질문을 입력해 주세요.\","
                        + "\"toUserId\":\"질문을 받을 팀원을 골라 주세요.\"}");
    }

    /** details는 순서까지 글자 그대로 비교한다. */
    private static void assertBadRequest(ResultActions actions, String details) throws Exception {
        String body =
                actions.andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.code").value("COMMON_400"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).contains("\"details\":" + details);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, long userId, String json)
            throws Exception {
        return mockMvc.perform(
                request.header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + tokenProvider.createAccessToken(userId, "USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json));
    }

    private long insertUser(String name) {
        jdbc.update(
                "INSERT INTO users (email, password_hash, nickname) VALUES (?, 'hash', ?)",
                name + "@rv.test",
                name);
        return lastId();
    }

    private long insertPost(long userId) {
        jdbc.update(
                "INSERT INTO posts (user_id, board_type, title, content) VALUES (?, 'FREE', '제목',"
                        + " '본문')",
                userId);
        return lastId();
    }

    private long lastId() {
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }
}
