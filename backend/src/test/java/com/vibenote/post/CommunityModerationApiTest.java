package com.vibenote.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** WP-13b A2 관리자 글·댓글 삭제·신고 대기열 (docs/specs/WP-13b-social-settings.md AC22~AC25). */
class CommunityModerationApiTest extends PostApiTestBase {

    private static final String POST_REPORTS = "/api/posts/{postId}/reports";
    private static final String COMMENT_REPORTS =
            "/api/posts/{postId}/comments/{commentId}/reports";
    private static final String ADMIN_REPORTS = "/api/admin/community-reports";

    private long author;
    private long reader;
    private long other;
    private long admin;
    private long post;

    @BeforeEach
    void setUp() {
        author = insertUser("a2글쓴이");
        reader = insertUser("a2독자");
        other = insertUser("a2다른");
        admin = insertUser("a2관리자");
        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE id = ?", admin);
        post = insertPost(author, "QNA", "신고될 글 제목", BASE);
        jdbc.update("DELETE FROM community_reports");
    }

    private String adminBearer() {
        return "Bearer " + tokenProvider.createAccessToken(admin, "ADMIN");
    }

    private long insertReply(long parentId, long userId, LocalDateTime at) {
        jdbc.update(
                "INSERT INTO comments (post_id, user_id, content, parent_id, reply_to_user_id,"
                        + " created_at, updated_at) VALUES (?, ?, '답글', ?, NULL, ?, ?)",
                post,
                userId,
                parentId,
                at,
                at);
        return lastId();
    }

    private ResultActions report(String url, String authorization, String reason, Object... ids)
            throws Exception {
        return perform(
                post(url, ids)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"reason\": "
                                        + (reason == null ? "null" : "\"" + reason + "\"")
                                        + "}"),
                authorization);
    }

    private int reports(String targetType, long targetId) {
        return count(
                "SELECT COUNT(*) FROM community_reports WHERE target_type = ? AND target_id = ?",
                targetType,
                targetId);
    }

    // ── AC22 ──

    @Test
    void AC22_관리자는_남의_글을_지울_수_있고_일반_회원은_403이다() throws Exception {
        perform(delete(POST, post), bearer(reader))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("POST_403"));

        perform(delete(POST, post), adminBearer()).andExpect(status().isNoContent());

        assertThat(count("SELECT COUNT(*) FROM posts WHERE id = ?", post)).isZero();
    }

    @Test
    void AC22_관리자가_남의_댓글을_지우면_작성자가_지운_것과_같다() throws Exception {
        long lone = insertComment(post, reader, "혼자", BASE);
        long parent = insertComment(post, reader, "부모", BASE.plusMinutes(1));
        insertReply(parent, other, BASE.plusMinutes(2));

        perform(delete(COMMENT, post, lone), bearer(other))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("POST_004"));
        perform(delete(COMMENT, post, lone), adminBearer()).andExpect(status().isNoContent());
        perform(delete(COMMENT, post, parent), adminBearer()).andExpect(status().isNoContent());

        assertThat(count("SELECT COUNT(*) FROM comments WHERE id = ?", lone)).isZero();
        assertThat(commentRow(parent).get("deleted_at")).isNotNull();
    }

    @Test
    void AC22_관리자도_남의_글_댓글을_수정할_수는_없다() throws Exception {
        long comment = insertComment(post, reader, "댓글", BASE);

        perform(
                        put(POST, post)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body("QNA", "바꾼 제목", "바꾼 본문", null, null)),
                        adminBearer())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("POST_403"));
        perform(
                        put(COMMENT, post, comment)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(commentBody("바꾼 댓글")),
                        adminBearer())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("POST_004"));
    }

    // ── AC23 ──

    @Test
    void AC23_남의_글과_댓글을_신고하면_204이고_다시_신고하면_사유만_바뀐다() throws Exception {
        long comment = insertComment(post, other, "광고 링크", BASE);

        report(POST_REPORTS, bearer(reader), "SPAM", post).andExpect(status().isNoContent());
        report(POST_REPORTS, bearer(reader), "ABUSE", post).andExpect(status().isNoContent());
        report(COMMENT_REPORTS, bearer(reader), "PRIVACY", post, comment)
                .andExpect(status().isNoContent());

        assertThat(reports("POST", post)).isOne();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT reason FROM community_reports WHERE target_type = 'POST'"
                                        + " AND target_id = ?",
                                String.class,
                                post))
                .isEqualTo("ABUSE");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT post_id FROM community_reports WHERE target_type ="
                                        + " 'COMMENT' AND target_id = ?",
                                Long.class,
                                comment))
                .isEqualTo(post);
    }

    @Test
    void AC23_사유_허용값_밖_내_글_댓글_없는_대상_자리표시_비로그인() throws Exception {
        long mine = insertComment(post, reader, "내 댓글", BASE);
        long parent = insertComment(post, other, "부모", BASE.plusMinutes(1));
        insertReply(parent, author, BASE.plusMinutes(2));
        jdbc.update("UPDATE comments SET deleted_at = ?, content = '' WHERE id = ?", BASE, parent);

        report(POST_REPORTS, bearer(reader), "HATE", post)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.reason").exists());
        report(POST_REPORTS, bearer(reader), null, post)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.reason").exists());
        report(POST_REPORTS, bearer(author), "SPAM", post)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("POST_005"));
        report(COMMENT_REPORTS, bearer(reader), "SPAM", post, mine)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("POST_005"));
        report(POST_REPORTS, bearer(reader), "SPAM", 999_999_999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_404"));
        report(COMMENT_REPORTS, bearer(reader), "SPAM", post, 999_999_999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_003"));
        report(COMMENT_REPORTS, bearer(reader), "SPAM", post, parent)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_003"));
        report(POST_REPORTS, null, "SPAM", post)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    // ── AC24 ──

    @Test
    void AC24_대상마다_한_행으로_묶어_최근_신고_순으로_준다() throws Exception {
        long comment = insertComment(post, other, "광고 링크 ".repeat(20), BASE);
        jdbc.update(
                "INSERT INTO community_reports (user_id, target_type, target_id, post_id, reason,"
                        + " created_at, updated_at) VALUES (?, 'POST', ?, ?, 'SPAM', ?, ?), (?,"
                        + " 'COMMENT', ?, ?, 'SPAM', ?, ?), (?, 'COMMENT', ?, ?, 'ABUSE', ?, ?)",
                reader,
                post,
                post,
                BASE.plusHours(1),
                BASE.plusHours(1),
                reader,
                comment,
                post,
                BASE.plusHours(2),
                BASE.plusHours(2),
                author,
                comment,
                post,
                BASE.plusHours(3),
                BASE.plusHours(3));

        perform(get(ADMIN_REPORTS).param("page", "1").param("size", "20"), adminBearer())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[*].targetType").value(contains("COMMENT", "POST")))
                .andExpect(jsonPath("$.items[0].targetId").value(comment))
                .andExpect(jsonPath("$.items[0].postId").value(post))
                // 본문 앞 80자 ("광고 링크 " 6자 × 13 + "광고")
                .andExpect(jsonPath("$.items[0].excerpt").value("광고 링크 ".repeat(13) + "광고"))
                .andExpect(jsonPath("$.items[0].authorId").value(other))
                .andExpect(jsonPath("$.items[0].authorNickname").value("a2다른"))
                .andExpect(jsonPath("$.items[0].reportCount").value(2))
                .andExpect(jsonPath("$.items[0].reasons.SPAM").value(1))
                .andExpect(jsonPath("$.items[0].reasons.ABUSE").value(1))
                .andExpect(jsonPath("$.items[0].reasons.PRIVACY").doesNotExist())
                .andExpect(jsonPath("$.items[0].lastReportedAt").value("2026-01-01T12:00:00+09:00"))
                .andExpect(jsonPath("$.items[1].excerpt").value("신고될 글 제목"))
                .andExpect(jsonPath("$.items[1].reportCount").value(1));
    }

    @Test
    void AC24_일반_회원은_403_비로그인은_401() throws Exception {
        perform(get(ADMIN_REPORTS), bearer(reader))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_403"));
        perform(get(ADMIN_REPORTS), null).andExpect(status().isUnauthorized());
    }

    // ── AC25 ──

    @Test
    void AC25_무시하면_그_대상의_신고가_모두_지워지고_없어도_204_허용값_밖은_400() throws Exception {
        report(POST_REPORTS, bearer(reader), "SPAM", post).andExpect(status().isNoContent());
        report(POST_REPORTS, bearer(other), "ABUSE", post).andExpect(status().isNoContent());

        perform(
                        delete(ADMIN_REPORTS)
                                .param("targetType", "POST")
                                .param("targetId", String.valueOf(post)),
                        adminBearer())
                .andExpect(status().isNoContent());
        assertThat(reports("POST", post)).isZero();

        perform(
                        delete(ADMIN_REPORTS)
                                .param("targetType", "POST")
                                .param("targetId", String.valueOf(post)),
                        adminBearer())
                .andExpect(status().isNoContent());
        perform(
                        delete(ADMIN_REPORTS)
                                .param("targetType", "USER")
                                .param("targetId", String.valueOf(post)),
                        adminBearer())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"));
    }

    @Test
    void AC25_대상이_지워지면_신고도_지워진다_댓글_삭제_자리표시_글_삭제() throws Exception {
        long lone = insertComment(post, other, "혼자", BASE);
        long parent = insertComment(post, other, "부모", BASE.plusMinutes(1));
        insertReply(parent, author, BASE.plusMinutes(2));
        long kept = insertComment(post, other, "남는 댓글", BASE.plusMinutes(3));
        report(COMMENT_REPORTS, bearer(reader), "SPAM", post, lone)
                .andExpect(status().isNoContent());
        report(COMMENT_REPORTS, bearer(reader), "SPAM", post, parent)
                .andExpect(status().isNoContent());
        report(COMMENT_REPORTS, bearer(reader), "SPAM", post, kept)
                .andExpect(status().isNoContent());
        report(POST_REPORTS, bearer(reader), "SPAM", post).andExpect(status().isNoContent());

        perform(delete(COMMENT, post, lone), adminBearer()).andExpect(status().isNoContent());
        perform(delete(COMMENT, post, parent), bearer(other)).andExpect(status().isNoContent());

        assertThat(reports("COMMENT", lone)).isZero();
        assertThat(reports("COMMENT", parent)).isZero();
        assertThat(reports("COMMENT", kept)).isOne();

        perform(delete(POST, post), bearer(author)).andExpect(status().isNoContent());

        assertThat(count("SELECT COUNT(*) FROM community_reports WHERE post_id = ?", post))
                .isZero();
    }
}
