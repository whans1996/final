package com.vibenote.coverletter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.BDDMockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * WP-9 AC1~AC10·AC18·AC30 (자소서 검증 요청·조회·삭제). 처리를 막아야 하는 테스트는 {@code @Transactional}이다: 요청 트랜잭션이 테스트
 * 트랜잭션에 합류해 커밋되지 않으므로 처리(AFTER_COMMIT)가 시작되지 않는다.
 */
class CoverLetterControllerTest extends CoverLetterTestSupport {

    @Autowired CoverLetterSaveService saveService;

    private ResultActions request(long userId, long analysisId, String body) throws Exception {
        return mockMvc.perform(
                post("/api/analyses/" + analysisId + "/cover-letters")
                        .header("Authorization", bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    private long requestId(long userId, long analysisId, String body) throws Exception {
        String json =
                request(userId, analysisId, body)
                        .andExpect(status().isAccepted())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    @Test
    @Transactional
    void AC1_주인이_자소서를_보내면_202와_PENDING을_받고_처리_전에는_원문이_있다() throws Exception {
        long userId = createUser("ac1");
        long analysisId = analysis(userId, "DONE");

        String json =
                request(userId, analysisId, body("CHECK", TEXT, false, true))
                        .andExpect(status().isAccepted())
                        .andExpect(jsonPath("$.status").value("PENDING"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        long id = ((Number) JsonPath.read(json, "$.id")).longValue();

        Map<String, Object> row = row(id);
        assertThat(row.get("status")).isEqualTo("PENDING");
        assertThat(row.get("mode")).isEqualTo("CHECK");
        assertThat(((Number) row.get("sentence_count")).intValue()).isEqualTo(3);
        assertThat(row.get("original_text")).isEqualTo(TEXT);
        assertThat((LocalDateTime) row.get("requested_at"))
                .isAfter(LocalDateTime.now(KST).minusMinutes(1));
    }

    @Test
    void AC2_원문_저장을_끄면_DONE_뒤_원문이_NULL이고_claim과_라벨만_남는다() throws Exception {
        long userId = createUser("ac2");
        long analysisId = analysis(userId, "DONE");
        long id = requestId(userId, analysisId, body("CHECK", TEXT, false, true));

        Map<String, Object> row = awaitDone(id);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("original_text")).isNull();
        assertThat((String) row.get("result")).doesNotContain("등록 API를 직접 만들었습니다");

        mockMvc.perform(get("/api/cover-letters/" + id).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.analysisId").value(analysisId))
                .andExpect(jsonPath("$.originalSaved").value(false))
                .andExpect(jsonPath("$.originalText").value(nullValue()))
                .andExpect(jsonPath("$.sentences.length()").value(3))
                .andExpect(jsonPath("$.sentences[0].no").value(1))
                .andExpect(jsonPath("$.sentences[0].text").value(nullValue()))
                .andExpect(jsonPath("$.sentences[0].claim").isNotEmpty())
                .andExpect(jsonPath("$.sentences[0].label").value("CONFIRMED"))
                .andExpect(jsonPath("$.sentences[0].evidence[0].path").isNotEmpty())
                .andExpect(jsonPath("$.sentences[0].evidence[0].startLine").value(1))
                .andExpect(jsonPath("$.sentences[0].concepts").isArray())
                .andExpect(jsonPath("$.sentences[0].warning").value(nullValue()))
                .andExpect(jsonPath("$.sentences[1].label").value("PARTIAL"))
                .andExpect(jsonPath("$.sentences[2].label").value("NOT_CODE"))
                .andExpect(jsonPath("$.sentences[2].evidence.length()").value(0))
                .andExpect(jsonPath("$.questions.length()").value(3))
                .andExpect(jsonPath("$.questions[0].sentenceNo").value(1))
                .andExpect(jsonPath("$.missingStrengths.length()").value(1))
                .andExpect(jsonPath("$.ownedPaths.length()").value(0))
                .andExpect(jsonPath("$.materials.length()").value(0))
                .andExpect(jsonPath("$.completedAt").isNotEmpty());
    }

    @Test
    void AC3_원문을_저장하면_문장_text가_있고_원문을_지우면_text만_null이_된다() throws Exception {
        long userId = createUser("ac3");
        long analysisId = analysis(userId, "DONE");
        long id = requestId(userId, analysisId, body("CHECK", TEXT, true, true));
        awaitDone(id);

        mockMvc.perform(get("/api/cover-letters/" + id).header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$.originalSaved").value(true))
                .andExpect(jsonPath("$.originalText").value(TEXT))
                .andExpect(jsonPath("$.sentences[0].text").value("저는 할 일 앱에서 등록 API를 직접 만들었습니다."))
                .andExpect(jsonPath("$.sentences[2].text").value("팀원과 매일 코드 리뷰를 하며 구조를 맞췄습니다."));

        mockMvc.perform(
                        delete("/api/cover-letters/" + id + "/original")
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isNoContent());
        Map<String, Object> row = row(id);
        assertThat(row.get("original_text")).isNull();
        assertThat(row.get("save_original")).isEqualTo(false);

        mockMvc.perform(get("/api/cover-letters/" + id).header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$.originalSaved").value(false))
                .andExpect(jsonPath("$.originalText").value(nullValue()))
                .andExpect(jsonPath("$.sentences[0].text").value(nullValue()))
                .andExpect(jsonPath("$.sentences[0].claim").isNotEmpty())
                .andExpect(jsonPath("$.sentences[0].label").value("CONFIRMED"))
                .andExpect(jsonPath("$.sentences[0].evidence.length()").value(1));
        // 원문이 이미 없어도 204
        mockMvc.perform(
                        delete("/api/cover-letters/" + id + "/original")
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isNoContent());
    }

    @Test
    void AC4_FAILED가_되면_원문을_지우고_전용_문구와_빈_문장을_준다() throws Exception {
        long userId = createUser("ac4");
        long analysisId = analysis(userId, "DONE");
        long kept =
                insertCheck(
                        userId,
                        analysisId,
                        "PENDING",
                        null,
                        true,
                        TEXT,
                        null,
                        LocalDateTime.now(KST).withNano(0));
        long dropped =
                insertCheck(
                        userId,
                        analysisId,
                        "PENDING",
                        null,
                        false,
                        TEXT,
                        null,
                        LocalDateTime.now(KST).withNano(0));

        saveService.markFailed(kept, com.vibenote.common.exception.ErrorCode.LLM_502);
        saveService.markFailed(dropped, com.vibenote.common.exception.ErrorCode.LLM_502);

        assertThat(row(kept).get("original_text")).isEqualTo(TEXT);
        assertThat(row(dropped).get("original_text")).isNull();
        assertThat(row(dropped).get("error_code")).isEqualTo("LLM_502");
        mockMvc.perform(
                        get("/api/cover-letters/" + dropped)
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(
                        jsonPath("$.errorMessage")
                                .value("AI 응답 형식이 올바르지 않아 자소서를 확인하지 못했어요. 다시 보내 주세요."))
                .andExpect(jsonPath("$.errorMessage", not(containsString("등록 API"))))
                .andExpect(jsonPath("$.sentences.length()").value(0))
                .andExpect(jsonPath("$.questions.length()").value(0))
                .andExpect(jsonPath("$.originalText").value(nullValue()));
    }

    @Test
    void AC5_재시작하면_PENDING은_FAILED_ANALYSIS_500이고_저장_안_할_원문을_지운다() throws Exception {
        long userId = createUser("ac5");
        long analysisId = analysis(userId, "DONE");
        long dropped =
                insertCheck(
                        userId,
                        analysisId,
                        "PENDING",
                        null,
                        false,
                        TEXT,
                        null,
                        LocalDateTime.now(KST).withNano(0));
        long kept =
                insertCheck(
                        userId,
                        analysisId,
                        "PENDING",
                        null,
                        true,
                        TEXT,
                        null,
                        LocalDateTime.now(KST).withNano(0));

        assertThat(saveService.failInterrupted()).isGreaterThanOrEqualTo(2);

        Map<String, Object> d = row(dropped);
        assertThat(d.get("status")).isEqualTo("FAILED");
        assertThat(d.get("error_code")).isEqualTo("ANALYSIS_500");
        assertThat(d.get("original_text")).isNull();
        assertThat(row(kept).get("original_text")).isEqualTo(TEXT);
        mockMvc.perform(
                        get("/api/cover-letters/" + dropped)
                                .header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$.errorMessage").value("자소서 확인이 중단되었어요. 다시 보내 주세요."));
    }

    @Test
    @Transactional
    void AC6_값이_틀리면_400_COMMON_400과_이유() throws Exception {
        long userId = createUser("ac6");
        long analysisId = analysis(userId, "DONE");

        request(userId, analysisId, body("CHECK", "짧은 글입니다.", false, true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400"))
                .andExpect(jsonPath("$.details.text").isNotEmpty());
        request(userId, analysisId, body("CHECK", "가".repeat(3001), false, true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.text").isNotEmpty());
        request(userId, analysisId, body("CHECK", "문장입니다. ".repeat(41), false, true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.text").value("문장이 40개를 넘어요"));
        request(userId, analysisId, body("CHECK", TEXT, false, false))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.consent").isNotEmpty());
        request(userId, analysisId, body("REWRITE", TEXT, false, true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.mode").isNotEmpty());
        request(userId, analysisId, body("MATERIAL", TEXT, null, true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.text").isNotEmpty());
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM cover_letter_checks WHERE user_id = ?",
                                Integer.class,
                                userId))
                .isZero();
    }

    @Test
    @Transactional
    void AC7_남의_것_삭제된_것_없는_분석은_404_DONE_아님_처리_중은_409_토큰_없으면_401() throws Exception {
        long userId = createUser("ac7");
        long other = createUser("ac7o");
        long done = analysis(userId, "DONE");
        long running = analysis(userId, "QUIZ");
        long deleted = analysis(userId, "DONE");
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);
        String ok = body("CHECK", TEXT, false, true);

        // 404가 400보다 먼저다 (판단 순서)
        request(other, done, body("CHECK", "짧음", false, false))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        request(userId, deleted, ok).andExpect(status().isNotFound());
        request(userId, 999_999_999L, ok).andExpect(status().isNotFound());
        mockMvc.perform(
                        get("/api/analyses/" + done + "/cover-letters")
                                .header("Authorization", bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        request(userId, running, ok)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COVER_LETTER_409"));
        insertCheck(
                userId,
                done,
                "PENDING",
                null,
                false,
                TEXT,
                null,
                LocalDateTime.now(KST).withNano(0));
        request(userId, done, ok)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COVER_LETTER_409"));
        mockMvc.perform(
                        post("/api/analyses/" + done + "/cover-letters")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(ok))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    void AC8_오늘_5개를_보냈으면_429_비상_스위치면_503_사용량에_COVER_LETTER가_있다() throws Exception {
        long userId = createUser("ac8");
        long analysisId = analysis(userId, "DONE");
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        for (int i = 0; i < 4; i++) {
            insertCheck(userId, analysisId, "DONE", null, false, null, null, now);
        }
        jdbc.update(
                "UPDATE cover_letter_checks SET mode = 'MATERIAL' WHERE user_id = ? LIMIT 1",
                userId);
        // FAILED와 어제 것은 세지 않는다
        insertCheck(userId, analysisId, "FAILED", "LLM_503", false, null, null, now);
        insertCheck(userId, analysisId, "DONE", null, false, null, null, now.minusDays(1));

        mockMvc.perform(get("/api/users/me/ai-usage").header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.kind == 'COVER_LETTER')].limit").value(5))
                .andExpect(jsonPath("$.items[?(@.kind == 'COVER_LETTER')].used").value(4))
                .andExpect(jsonPath("$.items[?(@.kind == 'COVER_LETTER')].remaining").value(1));

        request(userId, analysisId, body("CHECK", TEXT, false, true))
                .andExpect(status().isAccepted());
        jdbc.update(
                "UPDATE cover_letter_checks SET status = 'DONE' WHERE user_id = ? AND status ="
                        + " 'PENDING'",
                userId);
        request(userId, analysisId, body("MATERIAL", null, null, true))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("COVER_LETTER_429"))
                .andExpect(
                        jsonPath("$.message").value("오늘 자소서 확인 횟수(5회)를 모두 사용했습니다. 내일 다시 시도해 주세요."));

        BDDMockito.given(llmBudget.available()).willReturn(false);
        request(userId, analysisId, body("CHECK", TEXT, false, true))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("LLM_001"));
    }

    @Test
    void AC9_분석별_내_기록을_최근_순으로_라벨_개수와_함께_주고_원문은_없다() throws Exception {
        long userId = createUser("ac9");
        long a = analysis(userId, "DONE");
        long b = analysis(userId, "DONE");
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        String result =
                "{\"sentences\":[{\"no\":1,\"claim\":\"c1\",\"label\":\"CONFIRMED\",\"evidence\":[],"
                    + "\"conceptIds\":[],\"warning\":null},{\"no\":2,\"claim\":\"c2\",\"label\":"
                    + "\"NOT_CODE\",\"evidence\":[],\"conceptIds\":[],\"warning\":null},{\"no\":3,"
                    + "\"claim\":\"c3\",\"label\":\"NOT_CODE\",\"evidence\":[],\"conceptIds\":[],"
                    + "\"warning\":null}],\"questions\":[],\"missingStrengths\":[]}";
        long older = insertCheck(userId, a, "DONE", null, true, TEXT, result, now.minusHours(1));
        long newer = insertCheck(userId, a, "FAILED", "LLM_503", false, null, null, now);
        insertCheck(userId, b, "DONE", null, false, null, result, now);

        mockMvc.perform(
                        get("/api/analyses/" + a + "/cover-letters")
                                .header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(newer))
                .andExpect(jsonPath("$[0].labelCounts.CONFIRMED").value(0))
                .andExpect(jsonPath("$[1].id").value(older))
                .andExpect(jsonPath("$[1].mode").value("CHECK"))
                .andExpect(jsonPath("$[1].status").value("DONE"))
                .andExpect(jsonPath("$[1].sentenceCount").value(3))
                .andExpect(jsonPath("$[1].labelCounts.CONFIRMED").value(1))
                .andExpect(jsonPath("$[1].labelCounts.PARTIAL").value(0))
                .andExpect(jsonPath("$[1].labelCounts.NOT_FOUND").value(0))
                .andExpect(jsonPath("$[1].labelCounts.NOT_CODE").value(2))
                .andExpect(jsonPath("$[1].originalSaved").value(true))
                .andExpect(jsonPath("$[1].requestedAt").isNotEmpty())
                .andExpect(jsonPath("$[1].originalText").doesNotExist())
                .andExpect(jsonPath("$[1].claim").doesNotExist());
    }

    @Test
    void AC10_주인은_지우고_남과_관리자는_404() throws Exception {
        long userId = createUser("ac10");
        long other = createUser("ac10o");
        long analysisId = analysis(userId, "DONE");
        long id =
                insertCheck(
                        userId, analysisId, "DONE", null, true, TEXT, null, LocalDateTime.now(KST));

        for (String auth : new String[] {bearer(other), adminBearer(other)}) {
            mockMvc.perform(get("/api/cover-letters/" + id).header("Authorization", auth))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("COVER_LETTER_404"));
            mockMvc.perform(delete("/api/cover-letters/" + id).header("Authorization", auth))
                    .andExpect(status().isNotFound());
            mockMvc.perform(
                            delete("/api/cover-letters/" + id + "/original")
                                    .header("Authorization", auth))
                    .andExpect(status().isNotFound());
        }
        assertThat(row(id).get("original_text")).isEqualTo(TEXT);

        mockMvc.perform(delete("/api/cover-letters/" + id).header("Authorization", bearer(userId)))
                .andExpect(status().isNoContent());
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM cover_letter_checks WHERE id = ?",
                                Integer.class,
                                id))
                .isZero();
    }

    @Test
    void AC18_분석을_지우거나_탈퇴하면_검증이_hard_delete된다() throws Exception {
        long userId = createUser("ac18");
        long a = analysis(userId, "DONE");
        long b = analysis(userId, "DONE");
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        insertCheck(userId, a, "DONE", null, true, TEXT, null, now);
        insertCheck(userId, b, "DONE", null, true, TEXT, null, now);

        mockMvc.perform(delete("/api/analyses/" + a).header("Authorization", bearer(userId)))
                .andExpect(status().isNoContent());
        assertThat(count("analysis_id = " + a)).isZero();
        assertThat(count("analysis_id = " + b)).isEqualTo(1);

        mockMvc.perform(
                        delete("/api/users/me")
                                .header("Authorization", bearer(userId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"password\":\"vibe1234\"}"))
                .andExpect(status().isNoContent());
        assertThat(count("user_id = " + userId)).isZero();
    }

    private int count(String where) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM cover_letter_checks WHERE " + where, Integer.class);
    }

    @Test
    void AC30_MATERIAL은_소재_빈칸_STAR를_주고_행동_결과는_null이다() throws Exception {
        long userId = createUser("ac30");
        long analysisId = analysis(userId, "DONE");
        long id = requestId(userId, analysisId, body("MATERIAL", null, null, true));

        Map<String, Object> row = awaitDone(id);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("original_text")).isNull();
        mockMvc.perform(get("/api/cover-letters/" + id).header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$.mode").value("MATERIAL"))
                .andExpect(jsonPath("$.sentences.length()").value(0))
                .andExpect(jsonPath("$.questions.length()").value(0))
                .andExpect(jsonPath("$.jobMatch").value(nullValue()))
                .andExpect(jsonPath("$.materials.length()").value(2))
                .andExpect(jsonPath("$.materials[0].evidence[0].path").isNotEmpty())
                .andExpect(jsonPath("$.blanks.length()").value(3))
                .andExpect(jsonPath("$.star.length()").value(2))
                .andExpect(jsonPath("$.star[0].situation").isNotEmpty())
                .andExpect(jsonPath("$.star[0].action").value(nullValue()))
                .andExpect(jsonPath("$.star[0].result").value(nullValue()));
    }
}
