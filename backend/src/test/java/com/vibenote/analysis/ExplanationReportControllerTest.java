package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** WP-6 C5 "틀렸어요" 신고: AC18(저장·다시 신고·myReport), AC19(검증 순서). */
class ExplanationReportControllerTest extends ExplanationFeedbackTestSupport {

    private ResultActions report(long id, Long userId, String body) throws Exception {
        return perform(json(post("/api/analyses/{id}/explanation-reports", id), body), userId);
    }

    private static String body(
            String level, String type, long targetId, String field, String reason) {
        return "{\"level\":\"%s\",\"targetType\":\"%s\",\"targetId\":%d,\"field\":\"%s\",\"reason\":\"%s\"}"
                .formatted(level, type, targetId, field, reason);
    }

    // ───────────── AC18 ─────────────

    @Test
    void AC18_같은_문단을_다시_신고하면_행은_하나이고_이유만_바뀐다() throws Exception {
        long owner = createUser("wp6r18", "JUNIOR");
        long other = createUser("wp6r18b", "JUNIOR");
        Fixture f = fixture(owner, true);

        report(f.id(), other, body("JUNIOR", "FLOW", f.flow(), "steps.1", "CODE_MISMATCH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reason").value("CODE_MISMATCH"));
        report(f.id(), other, body("JUNIOR", "FLOW", f.flow(), "steps.1", "LEVEL_MISMATCH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reason").value("LEVEL_MISMATCH"));

        assertThat(
                        jdbc.queryForList(
                                "SELECT reason FROM explanation_reports WHERE analysis_id = ?",
                                String.class,
                                f.id()))
                .containsExactly("LEVEL_MISMATCH");
        perform(get("/api/analyses/{id}/explanations", f.id()), other)
                .andExpect(
                        jsonPath("$.flows[0].steps[1].description.myReport")
                                .value("LEVEL_MISMATCH"))
                .andExpect(jsonPath("$.flows[0].steps[0].description.myReport").doesNotExist());
        // 다른 회원·비회원 응답에는 남의 신고가 없다
        perform(get("/api/analyses/{id}/explanations", f.id()), owner)
                .andExpect(jsonPath("$.flows[0].steps[1].description.myReport").doesNotExist());
        perform(get("/api/analyses/{id}/explanations", f.id()), null)
                .andExpect(jsonPath("$.flows[0].steps[1].description.myReport").doesNotExist());
    }

    @Test
    void AC18_주인도_수준_전환_설명을_신고할_수_있고_그_수준에만_보인다() throws Exception {
        long owner = createUser("wp6r18c", "JUNIOR");
        Fixture f = fixture(owner, false);

        report(f.id(), owner, body("SENIOR", "OVERVIEW", f.id(), "summary", "HARD_TO_UNDERSTAND"))
                .andExpect(status().isOk());

        perform(get("/api/analyses/{id}/explanations", f.id()).param("level", "SENIOR"), owner)
                .andExpect(jsonPath("$.overview.summary.myReport").value("HARD_TO_UNDERSTAND"));
        perform(get("/api/analyses/{id}/explanations", f.id()), owner)
                .andExpect(jsonPath("$.overview.summary.myReport").doesNotExist());
    }

    @Test
    void AC18_비밀_링크로_본_로그인_회원도_신고할_수_있다() throws Exception {
        long owner = createUser("wp6r18d", "JUNIOR");
        long other = createUser("wp6r18e", "JUNIOR");
        Fixture f = fixture(owner, false);
        String token = shareToken(f.id(), owner);

        perform(
                        json(
                                        post("/api/analyses/{id}/explanation-reports", f.id()),
                                        body(
                                                "JUNIOR",
                                                "FILE",
                                                f.fileA(),
                                                "summary",
                                                "CODE_MISMATCH"))
                                .header(SHARE_HEADER, token),
                        other)
                .andExpect(status().isOk());
    }

    // ───────────── AC19 ─────────────

    @Test
    void AC19_검증_순서는_401_404_400_문단404() throws Exception {
        long owner = createUser("wp6r19", "JUNIOR");
        long other = createUser("wp6r19b", "JUNIOR");
        Fixture privateAnalysis = fixture(owner, false);
        Fixture f = fixture(owner, true);
        String valid = body("JUNIOR", "FILE", f.fileA(), "summary", "CODE_MISMATCH");
        String token = shareToken(privateAnalysis.id(), owner);

        report(f.id(), null, valid).andExpect(status().isUnauthorized());
        perform(
                        json(
                                        post(
                                                "/api/analyses/{id}/explanation-reports",
                                                privateAnalysis.id()),
                                        valid)
                                .header(SHARE_HEADER, token),
                        null)
                .andExpect(status().isUnauthorized());
        // 볼 수 없는 분석이면 형식이 틀려도 404가 먼저다
        report(
                        privateAnalysis.id(),
                        other,
                        body("JUNIOR", "FILE", privateAnalysis.fileA(), "summary", "WRONG"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));

        for (String bad :
                new String[] {
                    body("JUNIOR", "FILE", f.fileA(), "summary", "WRONG"),
                    body("JUNIOR", "FILE", f.fileA(), "summary", ""),
                    body("JUNIOR", "NOTE", f.fileA(), "summary", "CODE_MISMATCH"),
                    body("JUNIOR", "FILE", f.fileA(), "steps.0", "CODE_MISMATCH"),
                    body("EXPERT", "FILE", f.fileA(), "summary", "CODE_MISMATCH")
                }) {
            report(f.id(), other, bad)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("COMMON_400"));
        }

        for (String missing :
                new String[] {
                    // 남에게 안 보이는 선정 밖 파일, 만들지 않은 수준 단위, 없는 단계
                    body("JUNIOR", "FILE", f.fileB(), "summary", "CODE_MISMATCH"),
                    body("SENIOR", "FLOW", f.flow(), "summary", "CODE_MISMATCH"),
                    body("JUNIOR", "FLOW", f.flow(), "steps.9", "CODE_MISMATCH")
                }) {
            report(f.id(), other, missing)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ANALYSIS_018"));
        }
        // 주인에게는 선정 밖 파일도 보이므로 신고할 수 있다
        report(f.id(), owner, body("JUNIOR", "FILE", f.fileB(), "summary", "CODE_MISMATCH"))
                .andExpect(status().isOk());
    }
}
