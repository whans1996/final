package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** WP-6 I3 설명 고치기·메모: AC21(고친 글은 누구에게나), AC22(메모는 주인만), AC23(되돌리기·검증 순서). */
class ExplanationNoteControllerTest extends ExplanationFeedbackTestSupport {

    private ResultActions putNote(long id, Long userId, String body) throws Exception {
        return perform(json(put("/api/analyses/{id}/explanation-notes", id), body), userId);
    }

    private static String note(
            String level, String type, long targetId, String field, String text, String memo) {
        return "{\"level\":%s,\"targetType\":%s,\"targetId\":%d,\"field\":%s,\"text\":%s,\"memo\":%s}"
                .formatted(q(level), q(type), targetId, q(field), q(text), q(memo));
    }

    private static String q(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }

    private ResultActions explanations(long id, String level, Long userId) throws Exception {
        var request = get("/api/analyses/{id}/explanations", id);
        if (level != null) {
            request.param("level", level);
        }
        return perform(request, userId);
    }

    private int noteRows(long analysisId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM explanation_notes WHERE analysis_id = ?",
                Integer.class,
                analysisId);
    }

    // ───────────── AC21 ─────────────

    @Test
    void AC21_주인이_고친_글은_누구에게나_작성자_수정으로_보이고_원본은_그대로() throws Exception {
        long owner = createUser("wp6n21", "JUNIOR");
        long other = createUser("wp6n21b", "JUNIOR");
        Fixture f = fixture(owner, true);

        putNote(f.id(), owner, note("JUNIOR", "FILE", f.fileA(), "summary", "고친 글", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("고친 글"))
                .andExpect(jsonPath("$.edited").value(true))
                .andExpect(jsonPath("$.aiText").value("A 설명"))
                .andExpect(jsonPath("$.memo").doesNotExist());

        for (Long viewer : new Long[] {owner, other, null}) {
            explanations(f.id(), null, viewer)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.files[0].summary.text").value("고친 글"))
                    .andExpect(jsonPath("$.files[0].summary.edited").value(true))
                    .andExpect(jsonPath("$.files[0].summary.aiText").value("A 설명"))
                    .andExpect(jsonPath("$.files[0].whyThisWay.edited").value(false))
                    .andExpect(jsonPath("$.files[0].whyThisWay.aiText").doesNotExist());
        }
        assertThat(
                        jdbc.queryForObject(
                                "SELECT summary FROM analysis_files WHERE id = ?",
                                String.class,
                                f.fileA()))
                .isEqualTo("A 설명");
    }

    @Test
    void AC21_수준_전환_설명과_흐름_단계도_고칠_수_있고_수준마다_따로다() throws Exception {
        long owner = createUser("wp6n21c", "JUNIOR");
        Fixture f = fixture(owner, false);

        putNote(f.id(), owner, note("SENIOR", "OVERVIEW", f.id(), "summary", "숙련 고침", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiText").value("숙련 개요"));
        putNote(f.id(), owner, note("JUNIOR", "FLOW", f.flow(), "steps.1", "단계 고침", null))
                .andExpect(status().isOk());

        explanations(f.id(), "SENIOR", owner)
                .andExpect(jsonPath("$.overview.summary.text").value("숙련 고침"))
                .andExpect(jsonPath("$.overview.summary.edited").value(true));
        explanations(f.id(), null, owner)
                .andExpect(jsonPath("$.overview.summary.text").value("할 일 앱"))
                .andExpect(jsonPath("$.overview.summary.edited").value(false))
                .andExpect(jsonPath("$.flows[0].steps[0].description.edited").value(false))
                .andExpect(jsonPath("$.flows[0].steps[1].description.text").value("단계 고침"))
                .andExpect(jsonPath("$.flows[0].steps[1].description.aiText").value("단계 2"));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT JSON_UNQUOTE(content->'$.summary') FROM"
                                        + " analysis_level_explanations WHERE analysis_id = ? AND"
                                        + " target_type = 'OVERVIEW'",
                                String.class,
                                f.id()))
                .isEqualTo("숙련 개요");
    }

    // ───────────── AC22 ─────────────

    @Test
    void AC22_메모는_주인_응답에만_있다() throws Exception {
        long owner = createUser("wp6n22", "JUNIOR");
        long other = createUser("wp6n22b", "JUNIOR");
        Fixture f = fixture(owner, false);
        String token = shareToken(f.id(), owner);

        putNote(f.id(), owner, note("JUNIOR", "FILE", f.fileA(), "summary", null, "면접에서 쓰기"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memo").value("면접에서 쓰기"))
                .andExpect(jsonPath("$.edited").value(false))
                .andExpect(jsonPath("$.text").value("A 설명"));

        explanations(f.id(), null, owner)
                .andExpect(jsonPath("$.files[0].summary.memo").value("면접에서 쓰기"));
        perform(get("/api/analyses/{id}/explanations", f.id()).header(SHARE_HEADER, token), other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files[0].summary.memo").doesNotExist());
        perform(get("/api/analyses/{id}/explanations", f.id()).header(SHARE_HEADER, token), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files[0].summary.memo").doesNotExist());
    }

    // ───────────── AC23 ─────────────

    @Test
    void AC23_text_null은_수정만_memo_null은_메모만_둘_다_null이면_행을_지운다() throws Exception {
        long owner = createUser("wp6n23", "JUNIOR");
        Fixture f = fixture(owner, false);
        putNote(f.id(), owner, note("JUNIOR", "FILE", f.fileA(), "summary", "고침", "메모"));

        putNote(f.id(), owner, note("JUNIOR", "FILE", f.fileA(), "summary", null, "메모"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.edited").value(false))
                .andExpect(jsonPath("$.text").value("A 설명"))
                .andExpect(jsonPath("$.memo").value("메모"));
        assertThat(noteRows(f.id())).isEqualTo(1);

        putNote(f.id(), owner, note("JUNIOR", "FILE", f.fileA(), "summary", null, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memo").doesNotExist());
        assertThat(noteRows(f.id())).isZero();
    }

    @Test
    void AC23_DELETE는_고친_글과_메모를_모두_지우고_204() throws Exception {
        long owner = createUser("wp6n23d", "JUNIOR");
        Fixture f = fixture(owner, false);
        putNote(f.id(), owner, note("JUNIOR", "FILE", f.fileA(), "summary", "고침", "메모"));

        perform(
                        delete("/api/analyses/{id}/explanation-notes", f.id())
                                .param("level", "JUNIOR")
                                .param("targetType", "FILE")
                                .param("targetId", String.valueOf(f.fileA()))
                                .param("field", "summary"),
                        owner)
                .andExpect(status().isNoContent());

        assertThat(noteRows(f.id())).isZero();
        explanations(f.id(), null, owner)
                .andExpect(jsonPath("$.files[0].summary.text").value("A 설명"))
                .andExpect(jsonPath("$.files[0].summary.edited").value(false));
    }

    @Test
    void AC23_검증_순서는_401_404_400_문단404() throws Exception {
        long owner = createUser("wp6n23v", "JUNIOR");
        long other = createUser("wp6n23w", "JUNIOR");
        Fixture f = fixture(owner, true);
        String valid = note("JUNIOR", "FILE", f.fileA(), "summary", "고침", null);
        String badField = note("JUNIOR", "FILE", f.fileA(), "nope", "고침", null);

        putNote(f.id(), null, valid).andExpect(status().isUnauthorized());
        // 공개 분석이어도 주인이 아니면 404이고, 형식이 틀려도 404가 먼저다
        putNote(f.id(), other, badField)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        putNote(999_999_999L, owner, valid)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));

        for (String bad :
                new String[] {
                    badField,
                    note(null, "FILE", f.fileA(), "summary", "고침", null),
                    note("MASTER", "FILE", f.fileA(), "summary", "고침", null),
                    note("JUNIOR", "FILES", f.fileA(), "summary", "고침", null),
                    note("JUNIOR", "OVERVIEW", f.id(), "whyThisWay", "고침", null),
                    note("JUNIOR", "FLOW", f.flow(), "steps.x", "고침", null),
                    note("JUNIOR", "FLOW", f.flow(), "steps.01", "고침", null),
                    note("JUNIOR", "FILE", f.fileA(), "summary", " ", null),
                    note("JUNIOR", "FILE", f.fileA(), "summary", "가".repeat(2001), null),
                    note("JUNIOR", "FILE", f.fileA(), "summary", null, "가".repeat(501))
                }) {
            putNote(f.id(), owner, bad)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"));
        }
        putNote(f.id(), owner, note("JUNIOR", "FILE", f.fileA(), "summary", "가".repeat(2000), null))
                .andExpect(status().isOk());

        for (String missing :
                new String[] {
                    // 숙련에서 만들지 않은 파일·흐름
                    note("SENIOR", "FILE", f.fileB(), "summary", "고침", null),
                    note("SENIOR", "FLOW", f.flow(), "summary", "고침", null),
                    // 만든 적 없는 수준, 없는 단계, 다른 분석의 파일, 글이 없는 문단
                    note("BEGINNER", "OVERVIEW", f.id(), "summary", "고침", null),
                    note("JUNIOR", "FLOW", f.flow(), "steps.2", "고침", null),
                    note("JUNIOR", "FILE", 999_999_999L, "summary", "고침", null),
                    note("JUNIOR", "FILE", f.fileA(), "commonMisconception", "고침", null)
                }) {
            putNote(f.id(), owner, missing)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_018"));
        }
    }

    @Test
    void AC23_주인은_선정_밖_파일도_고칠_수_있다() throws Exception {
        long owner = createUser("wp6n23s", "JUNIOR");
        Fixture f = fixture(owner, true);

        putNote(f.id(), owner, note("JUNIOR", "FILE", f.fileB(), "summary", "B 고침", null))
                .andExpect(status().isOk());
    }
}
