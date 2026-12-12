package com.vibenote.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;

/** WP-13b J7 대댓글 (docs/specs/WP-13b-social-settings.md AC7~AC11). 1단계: 답글의 답글은 같은 부모 아래에 붙는다. */
class CommentReplyApiTest extends PostApiTestBase {

    private long author; // 글쓴이
    private long alice; // 최상위 댓글 작성자
    private long bob; // 답글 작성자
    private long post;

    @BeforeEach
    void setUp() {
        author = insertUser("j7글쓴이");
        alice = insertUser("j7앨리스");
        bob = insertUser("j7밥");
        post = insertPost(author, "QNA", "프록시 질문", BASE);
    }

    private long insertReply(long parentId, long userId, long replyToUserId, LocalDateTime at) {
        jdbc.update(
                "INSERT INTO comments (post_id, user_id, content, parent_id, reply_to_user_id,"
                        + " created_at, updated_at) VALUES (?, ?, '답글', ?, ?, ?, ?)",
                post,
                userId,
                parentId,
                replyToUserId,
                at,
                at);
        return lastId();
    }

    private String replyBody(String content, Long parentId) throws Exception {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("content", content);
        map.put("parentId", parentId);
        return objectMapper.writeValueAsString(map);
    }

    private ResultActions reply(long postId, long userId, Long parentId) throws Exception {
        return perform(
                post(COMMENTS, postId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replyBody("저도 같은 데서 막혔어요.", parentId)),
                bearer(userId));
    }

    private long idOf(ResultActions result) throws Exception {
        JsonNode node =
                objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
        return node.get("id").asLong();
    }

    private List<Map<String, Object>> notifications(long userId) {
        return jdbc.queryForList(
                "SELECT type, actor_id, message, link FROM notifications WHERE recipient_id = ?"
                        + " ORDER BY id",
                userId);
    }

    // ── AC7 ──

    @Test
    void AC7_최상위_댓글에_답하면_parentId가_그_댓글이고_replyToNickname은_그_작성자다() throws Exception {
        long c = insertComment(post, alice, "최상위", BASE.plusMinutes(1));

        reply(post, bob, c)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").value(c))
                .andExpect(jsonPath("$.replyToNickname").value("j7앨리스"))
                .andExpect(jsonPath("$.deleted").value(false))
                .andExpect(jsonPath("$.authorNickname").value("j7밥"));
    }

    @Test
    void AC7_답글에_답하면_같은_부모_아래에_붙고_replyToNickname은_답글_작성자다() throws Exception {
        long c = insertComment(post, alice, "최상위", BASE.plusMinutes(1));
        long d = insertReply(c, bob, alice, BASE.plusMinutes(2));

        long e =
                idOf(
                        reply(post, alice, d)
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.parentId").value(c))
                                .andExpect(jsonPath("$.replyToNickname").value("j7밥")));

        Map<String, Object> row = commentRow(e);
        assertThat(((Number) row.get("parent_id")).longValue()).isEqualTo(c);
        assertThat(((Number) row.get("reply_to_user_id")).longValue()).isEqualTo(bob);
    }

    @Test
    void AC7_parentId_없이_보내면_최상위_댓글이다() throws Exception {
        reply(post, bob, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").value(nullValue()))
                .andExpect(jsonPath("$.replyToNickname").value(nullValue()))
                .andExpect(jsonPath("$.deleted").value(false));
    }

    // ── AC8 ──

    @Test
    void AC8_다른_글_없는_자리표시_댓글에_답하면_POST_003_글이_없으면_POST_404() throws Exception {
        long other = insertPost(author, "FREE", "다른 글", BASE);
        long otherComment = insertComment(other, alice, "다른 글 댓글", BASE);
        long c = insertComment(post, alice, "최상위", BASE.plusMinutes(1));
        insertReply(c, bob, alice, BASE.plusMinutes(2));
        jdbc.update("UPDATE comments SET deleted_at = ?, content = '' WHERE id = ?", BASE, c);

        reply(post, bob, otherComment)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_003"));
        reply(post, bob, 999_999_999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_003"));
        reply(post, bob, c)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_003"));
        reply(999_999_999L, bob, c)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_404"));
    }

    // ── AC9 ──

    @Test
    void AC9_답글은_받은_댓글_작성자에게_REPLY를_보내고_글쓴이에게_COMMENT를_보내지_않는다() throws Exception {
        long c = insertComment(post, alice, "최상위", BASE.plusMinutes(1));

        long d = idOf(reply(post, bob, c).andExpect(status().isCreated()));

        assertThat(notifications(alice))
                .singleElement()
                .satisfies(
                        n -> {
                            assertThat(n.get("type")).isEqualTo("REPLY");
                            assertThat(((Number) n.get("actor_id")).longValue()).isEqualTo(bob);
                            assertThat(n.get("message")).isEqualTo("회원님의 댓글에 답글을 남겼어요 · 프록시 질문");
                            assertThat(n.get("link"))
                                    .isEqualTo("/community/" + post + "#comment-" + d);
                        });
        assertThat(notifications(author)).isEmpty();
    }

    @Test
    void AC9_답글의_답글은_그_답글_작성자에게_보내고_자기_댓글에_답하면_보내지_않는다() throws Exception {
        long c = insertComment(post, alice, "최상위", BASE.plusMinutes(1));
        long d = insertReply(c, bob, alice, BASE.plusMinutes(2));

        reply(post, alice, d).andExpect(status().isCreated());
        reply(post, alice, c).andExpect(status().isCreated());

        assertThat(notifications(bob))
                .singleElement()
                .extracting(n -> n.get("type"))
                .isEqualTo("REPLY");
        assertThat(notifications(alice)).isEmpty();
    }

    @Test
    void AC9_REPLY를_끈_회원에게는_보내지_않는다() throws Exception {
        long c = insertComment(post, alice, "최상위", BASE.plusMinutes(1));
        perform(
                        put("/api/users/me/notification-settings")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"type\": \"REPLY\", \"enabled\": false}"),
                        bearer(alice))
                .andExpect(status().isOk());

        reply(post, bob, c).andExpect(status().isCreated());

        assertThat(notifications(alice)).isEmpty();
    }

    // ── AC10 ──

    @Test
    void AC10_답글이_있는_댓글을_지우면_자리표시로_남고_답글은_그대로다() throws Exception {
        long c = insertComment(post, alice, "최상위", BASE.plusMinutes(1));
        long d = insertReply(c, bob, alice, BASE.plusMinutes(2));

        perform(delete(COMMENT, post, c), bearer(alice)).andExpect(status().isNoContent());

        assertThat(commentRow(c).get("deleted_at")).isNotNull();
        perform(get(COMMENTS, post), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[*].id").value(contains((int) c, (int) d)))
                .andExpect(jsonPath("$.items[0].deleted").value(true))
                .andExpect(jsonPath("$.items[0].content").value(""))
                .andExpect(jsonPath("$.items[0].authorId").value(nullValue()))
                .andExpect(jsonPath("$.items[0].authorNickname").value(nullValue()))
                .andExpect(jsonPath("$.items[0].edited").value(false))
                .andExpect(jsonPath("$.items[1].deleted").value(false))
                .andExpect(jsonPath("$.items[1].content").value("답글"))
                // 자리표시 작성자에게 단 답글은 "@닉네임"을 숨긴다 (spec 3절 예시, PR 리뷰)
                .andExpect(jsonPath("$.items[1].replyToNickname").value(nullValue()));
        perform(get(POST, post), null).andExpect(jsonPath("$.commentCount").value(1));
        perform(get(POSTS).param("boardType", "QNA"), null)
                .andExpect(
                        jsonPath("$.items[?(@.id == " + post + ")].commentCount")
                                .value(contains(1)));
    }

    @Test
    void AC10_답글이_없는_댓글은_행을_지우고_자리표시의_마지막_답글이_지워지면_자리표시도_지운다() throws Exception {
        long lone = insertComment(post, bob, "혼자", BASE);
        long c = insertComment(post, alice, "최상위", BASE.plusMinutes(1));
        long d = insertReply(c, bob, alice, BASE.plusMinutes(2));
        long e = insertReply(c, author, bob, BASE.plusMinutes(3));

        perform(delete(COMMENT, post, lone), bearer(bob)).andExpect(status().isNoContent());
        perform(delete(COMMENT, post, c), bearer(alice)).andExpect(status().isNoContent());
        perform(delete(COMMENT, post, d), bearer(bob)).andExpect(status().isNoContent());

        assertThat(count("SELECT COUNT(*) FROM comments WHERE id = ?", lone)).isZero();
        assertThat(count("SELECT COUNT(*) FROM comments WHERE id = ?", c)).isOne();

        perform(delete(COMMENT, post, e), bearer(author)).andExpect(status().isNoContent());

        assertThat(count("SELECT COUNT(*) FROM comments WHERE post_id = ?", post)).isZero();
    }

    @Test
    void AC10_자리표시_댓글은_수정_삭제가_POST_003이다() throws Exception {
        long c = insertComment(post, alice, "최상위", BASE.plusMinutes(1));
        insertReply(c, bob, alice, BASE.plusMinutes(2));
        perform(delete(COMMENT, post, c), bearer(alice)).andExpect(status().isNoContent());

        perform(
                        put(COMMENT, post, c)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(commentBody("되살리기")),
                        bearer(alice))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_003"));
        perform(delete(COMMENT, post, c), bearer(alice))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_003"));
    }

    // ── AC11 ──

    @Test
    void AC11_최상위를_작성순으로_각_최상위_뒤에_그_답글을_작성순으로_늘어놓는다() throws Exception {
        long c1 = insertComment(post, alice, "첫 최상위", BASE.plusMinutes(1));
        long c2 = insertComment(post, bob, "둘째 최상위", BASE.plusMinutes(2));
        long r2 = insertReply(c2, alice, bob, BASE.plusMinutes(3));
        long r1a = insertReply(c1, bob, alice, BASE.plusMinutes(4));
        long r1b = insertReply(c1, alice, bob, BASE.plusMinutes(5));
        withdraw(bob);

        perform(get(COMMENTS, post), null)
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.items[*].id")
                                .value(
                                        contains(
                                                (int) c1, (int) r1a, (int) r1b, (int) c2,
                                                (int) r2)))
                .andExpect(jsonPath("$.items[0].parentId").value(nullValue()))
                .andExpect(jsonPath("$.items[0].replyToNickname").value(nullValue()))
                .andExpect(jsonPath("$.items[1].parentId").value(c1))
                .andExpect(jsonPath("$.items[1].replyToNickname").value("j7앨리스"))
                // 탈퇴한 상대에게 단 답글은 replyToNickname이 null이다
                .andExpect(jsonPath("$.items[2].replyToNickname").value(nullValue()))
                .andExpect(jsonPath("$.items[2].deleted").value(false));
    }
}
