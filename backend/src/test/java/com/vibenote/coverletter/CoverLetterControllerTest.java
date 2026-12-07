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
import java.time.LocalDate;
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

    @Autowired CoverLetterService coverLetterService;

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

        // 저장하지 않는 원문은 처리 중 조회(폴링)에도 싣지 않는다 (리뷰 반영)
        mockMvc.perform(get("/api/cover-letters/" + id).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.originalText").value(nullValue()));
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
    void AC8_기록이나_분석을_지워도_오늘_쓴_횟수는_남고_지운_FAILED는_세지_않는다() throws Exception {
        // Codex 리뷰(P1): 지운 기록을 세지 않으면 확인·삭제를 되풀이해 하루 한도를 넘길 수 있다
        long userId = createUser("ac8del");
        long analysisId = analysis(userId, "DONE");
        long other = analysis(userId, "DONE");
        java.util.List<Long> ids = new java.util.ArrayList<>();
        for (int i = 0; i < 4; i++) {
            long id = requestId(userId, analysisId, body("CHECK", TEXT, false, true));
            awaitDone(id);
            ids.add(id);
        }
        long failed = requestId(userId, other, body("CHECK", TEXT, false, true));
        awaitDone(failed);
        jdbc.update("UPDATE cover_letter_checks SET status = 'FAILED' WHERE id = ?", failed);
        String auth = bearer(userId);

        mockMvc.perform(delete("/api/cover-letters/" + ids.get(0)).header("Authorization", auth))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/cover-letters/" + failed).header("Authorization", auth))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/users/me/ai-usage").header("Authorization", auth))
                .andExpect(jsonPath("$.items[?(@.kind == 'COVER_LETTER')].used").value(4));

        long fifth = requestId(userId, other, body("MATERIAL", null, null, true));
        awaitDone(fifth);
        mockMvc.perform(delete("/api/analyses/" + other).header("Authorization", auth))
                .andExpect(status().isNoContent());

        request(userId, analysisId, body("CHECK", TEXT, false, true))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("COVER_LETTER_429"));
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
                .andExpect(
                        jsonPath("$[1].requestedAt")
                                .value(org.hamcrest.Matchers.endsWith("+09:00")))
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

    // ── 나중 L5·L6 (AC28·AC29) ──

    @Test
    void AC28_같은_회원이_같은_카드를_두_검증에서_동시에_복습에_넣어도_둘_다_성공하고_TODO는_하나다() throws Exception {
        // Codex 리뷰: 면접 피드백 저장처럼 READ COMMITTED가 아니면 REPEATABLE READ의 gap 잠금으로 교착이 나 한쪽이 500이 된다
        for (int round = 0; round < 5; round++) {
            long userId = createUser("ac28c" + round);
            long analysisId = analysis(userId, "DONE");
            long card = insertConcept("WP9-ac28-con" + round);
            linkAnalysis(analysisId, card, null);
            String result = resultJson(sentenceJson(1, "CONFIRMED", "", card), "");
            LocalDateTime now = LocalDateTime.now(KST).withNano(0);
            long c1 = insertCheck(userId, analysisId, "DONE", null, false, null, result, now);
            long c2 = insertCheck(userId, analysisId, "DONE", null, false, null, result, now);
            java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.ExecutorService pool =
                    java.util.concurrent.Executors.newFixedThreadPool(2);
            try {
                java.util.List<java.util.concurrent.Future<CoverLetterReviewResponse>> futures =
                        new java.util.ArrayList<>();
                for (long checkId : new long[] {c1, c2}) {
                    futures.add(
                            pool.submit(
                                    () -> {
                                        start.await();
                                        return coverLetterService.addReview(userId, checkId);
                                    }));
                }
                start.countDown();
                for (var f : futures) {
                    assertThat(f.get(10, java.util.concurrent.TimeUnit.SECONDS)).isNotNull();
                }
            } finally {
                pool.shutdown();
                pool.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS);
            }
            assertThat(
                            jdbc.queryForObject(
                                    "SELECT COUNT(*) FROM review_plans WHERE user_id = ? AND"
                                            + " concept_id = ? AND status = 'TODO'",
                                    Integer.class,
                                    userId,
                                    card))
                    .isEqualTo(1);
        }
    }

    private long insertConcept(String name) {
        jdbc.update(
                "INSERT INTO concepts (name, category, difficulty, summary, status, source)"
                        + " VALUES (?, 'backend', 'JUNIOR', '요약', 'PUBLISHED', 'SEED')",
                name);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void linkAnalysis(long analysisId, long conceptId, Long fileId) {
        jdbc.update(
                "INSERT INTO analysis_concepts (analysis_id, concept_id, file_id, line_hint)"
                        + " VALUES (?, ?, ?, 'L1-L3')",
                analysisId,
                conceptId,
                fileId);
    }

    private static String sentenceJson(int no, String label, String evidence, long... conceptIds) {
        StringBuilder ids = new StringBuilder();
        for (long id : conceptIds) {
            ids.append(ids.isEmpty() ? "" : ",").append(id);
        }
        return "{\"no\":%d,\"claim\":\"c%d\",\"label\":\"%s\",\"evidence\":[%s],\"conceptIds\":[%s],\"warning\":null}"
                .formatted(no, no, label, evidence, ids);
    }

    private static String evidenceJson(long fileId, String path) {
        return "{\"fileId\":%d,\"path\":\"%s\",\"startLine\":1,\"endLine\":3}"
                .formatted(fileId, path);
    }

    private static String resultJson(String sentences, String strengths) {
        return "{\"sentences\":["
                + sentences
                + "],\"questions\":[],\"missingStrengths\":["
                + strengths
                + "]}";
    }

    private ResultActions review(long userId, long checkId) throws Exception {
        return mockMvc.perform(
                post("/api/cover-letters/" + checkId + "/review")
                        .header("Authorization", bearer(userId)));
    }

    @Test
    @Transactional
    void AC28_확인된_문장과_빠진_강점의_카드를_내일부터_복습에_넣고_이미_있는_카드는_건너뛴다() throws Exception {
        long userId = createUser("ac28");
        long other = createUser("ac28o");
        long analysisId = analysis(userId, "DONE");
        long k1 = insertConcept("WP9-ac28-k1");
        long k2 = insertConcept("WP9-ac28-k2");
        long k3 = insertConcept("WP9-ac28-k3");
        long k4 = insertConcept("WP9-ac28-k4");
        for (long k : new long[] {k1, k2, k3, k4}) {
            linkAnalysis(analysisId, k, null);
        }
        jdbc.update(
                "INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason)"
                        + " VALUES (?, ?, ?, 'TODO', 'MANUAL')",
                userId,
                k2,
                LocalDate.now(KST).plusDays(5));
        String result =
                resultJson(
                        sentenceJson(1, "CONFIRMED", "", k1)
                                + ","
                                + sentenceJson(2, "PARTIAL", "", k2)
                                + ","
                                + sentenceJson(3, "NOT_FOUND", "", k4),
                        "{\"title\":\"t\",\"detail\":\"d\",\"evidence\":[],\"conceptIds\":["
                                + k3
                                + "]}");
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        long id = insertCheck(userId, analysisId, "DONE", null, false, null, result, now);

        review(userId, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.added").value(2))
                .andExpect(jsonPath("$.skipped").value(1));
        LocalDate tomorrow = LocalDate.now(KST).plusDays(1);
        for (long k : new long[] {k1, k3}) {
            Map<String, Object> plan =
                    jdbc.queryForMap(
                            "SELECT plan_date, status, reason FROM review_plans WHERE user_id = ?"
                                    + " AND concept_id = ?",
                            userId,
                            k);
            assertThat(plan.get("plan_date").toString()).isEqualTo(tomorrow.toString());
            assertThat(plan.get("status")).isEqualTo("TODO");
            assertThat(plan.get("reason")).isEqualTo("INTERVIEW");
        }
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM review_plans WHERE user_id = ? AND concept_id"
                                        + " IN (?, ?)",
                                Integer.class,
                                userId,
                                k2,
                                k4))
                .isEqualTo(1);

        // 남의 것 404, DONE CHECK가 아니면 409, 카드가 없으면 0·0
        review(other, id)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COVER_LETTER_404"));
        long pending = insertCheck(userId, analysisId, "PENDING", null, false, null, null, now);
        review(userId, pending)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COVER_LETTER_409"));
        long material = insertCheck(userId, analysisId, "DONE", null, false, null, result, now);
        jdbc.update("UPDATE cover_letter_checks SET mode = 'MATERIAL' WHERE id = ?", material);
        review(userId, material).andExpect(status().isConflict());
        long empty =
                insertCheck(
                        userId,
                        analysisId,
                        "DONE",
                        null,
                        false,
                        null,
                        resultJson(sentenceJson(1, "NOT_CODE", ""), ""),
                        now);
        review(userId, empty)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.added").value(0))
                .andExpect(jsonPath("$.skipped").value(0));
    }

    @Test
    @Transactional
    void AC29_희망_직무가_있으면_직무_파일을_자소서에_나온_것과_안_나온_것으로_나눈다() throws Exception {
        long userId = createUser("ac29");
        jdbc.update("UPDATE users SET desired_job = 'APP_SW' WHERE id = ?", userId);
        long analysisId = analysis(userId, "DONE");
        long f1 = insertFile(analysisId, "a/F1.java", "service", 70, "class F1 {}");
        long f2 = insertFile(analysisId, "b/F2.java", "service", 70, "class F2 {}");
        long f3 = insertFile(analysisId, "c/F3.java", "service", 70, "class F3 {}");
        long c1 = insertConcept("WP9-ac29-c1");
        long c2 = insertConcept("WP9-ac29-c2");
        long c3 = insertConcept("WP9-ac29-c3");
        String[] codes = {"2001020211_23v6", "2001020205_23v6", "2001020225_23v6"};
        long[] concepts = {c1, c2, c3};
        long[] files = {f1, f2, f3};
        for (int i = 0; i < 3; i++) {
            jdbc.update(
                    "INSERT INTO concept_ncs_units (concept_id, ncs_code) VALUES (?, ?)",
                    concepts[i],
                    codes[i]);
            linkAnalysis(analysisId, concepts[i], files[i]);
        }
        // 1번 문장 근거 f1, 2번 문장 개념 c3(f3), NOT_FOUND 3번 문장 근거 f2는 세지 않는다
        String result =
                resultJson(
                        sentenceJson(1, "CONFIRMED", evidenceJson(f1, "a/F1.java"))
                                + ","
                                + sentenceJson(2, "PARTIAL", "", c3)
                                + ","
                                + sentenceJson(3, "NOT_FOUND", evidenceJson(f2, "b/F2.java")),
                        "");
        LocalDateTime now = LocalDateTime.now(KST).withNano(0);
        long id = insertCheck(userId, analysisId, "DONE", null, false, null, result, now);

        mockMvc.perform(get("/api/cover-letters/" + id).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobMatch.job.code").value("APP_SW"))
                .andExpect(jsonPath("$.jobMatch.job.name").isNotEmpty())
                .andExpect(jsonPath("$.jobMatch.mentioned.length()").value(2))
                .andExpect(jsonPath("$.jobMatch.mentioned[0].path").value("a/F1.java"))
                .andExpect(jsonPath("$.jobMatch.mentioned[0].sentenceNos[0]").value(1))
                .andExpect(jsonPath("$.jobMatch.mentioned[0].sentenceNos.length()").value(1))
                .andExpect(jsonPath("$.jobMatch.mentioned[1].path").value("c/F3.java"))
                .andExpect(jsonPath("$.jobMatch.mentioned[1].sentenceNos[0]").value(2))
                .andExpect(jsonPath("$.jobMatch.notMentioned.length()").value(1))
                .andExpect(jsonPath("$.jobMatch.notMentioned[0].path").value("b/F2.java"))
                .andExpect(jsonPath("$.jobMatch.notMentioned[0].concepts[0].id").value(c2))
                .andExpect(
                        jsonPath("$.jobMatch.notMentioned[0].concepts[0].name")
                                .value("WP9-ac29-c2"));

        // 희망 직무가 없으면 null (같은 트랜잭션에서 desired_job을 지우면 MyBatis 세션 캐시가 옛 회원 행을 주므로 다른 회원으로 본다)
        long noJob = createUser("ac29n");
        long otherAnalysis = analysis(noJob, "DONE");
        long otherId = insertCheck(noJob, otherAnalysis, "DONE", null, false, null, result, now);
        mockMvc.perform(get("/api/cover-letters/" + otherId).header("Authorization", bearer(noJob)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobMatch").value(nullValue()));
    }
}
