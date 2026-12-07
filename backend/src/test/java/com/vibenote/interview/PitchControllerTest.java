package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.TestProjects;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** I-2 AC1(202 응답)·AC4(실패 문구)·AC8(권한·상태)·AC9(조회). 생성기는 가짜로 둔다. */
class PitchControllerTest extends PitchTestSupport {

    @MockitoBean PitchGenerator generator;

    /** WP-2b: 비상 스위치·하루 상한을 테스트마다 바꾼다. 기본은 쓸 수 있음. */
    @MockitoBean com.vibenote.llm.LlmBudget llmBudget;

    @BeforeEach
    void llmAvailable() {
        // #404 (WP-9 AC43): 앞 테스트가 접수한 비동기 생성 호출 기록을 지우고 시작한다. never() 검증은 그래도 이 테스트의 id로 좁힌다
        org.mockito.Mockito.reset(generator);
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(true);
    }

    private String url(long analysisId) {
        return "/api/analyses/" + analysisId + "/pitch";
    }

    @Test
    void AC1_DONE_분석에_소개_자료를_요청하면_202와_PENDING을_받는다() throws Exception {
        long userId = createUser("pctl1");
        long analysisId = analysis(userId, "DONE", "JUNIOR");

        mockMvc.perform(post(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.analysisId").value(analysisId))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.errorCode").isEmpty())
                .andExpect(jsonPath("$.errorMessage").isEmpty())
                .andExpect(jsonPath("$.regenerationsLeft").value(2))
                .andExpect(jsonPath("$.content").value(nullValue()))
                .andExpect(jsonPath("$.generatedAt").isEmpty());
    }

    @Test
    void AC8_DONE이_아니면_409_남의_것_삭제된_것은_404_토큰_없으면_401() throws Exception {
        long userId = createUser("pctl2");
        long other = createUser("pctl2o");
        long running = analysis(userId, "QUIZ", "JUNIOR");
        long done = analysis(userId, "DONE", "JUNIOR");
        long deleted = analysis(userId, "DONE", "JUNIOR");
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", done);

        mockMvc.perform(post(url(running)).header("Authorization", bearer(userId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PITCH_409"));
        mockMvc.perform(post(url(done)).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get(url(done)).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get(url(deleted)).header("Authorization", bearer(userId)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(url(done))).andExpect(status().isUnauthorized());
        mockMvc.perform(get(url(done))).andExpect(status().isUnauthorized());
    }

    @Test
    void AC6_다시_만들기를_다_쓰면_429() throws Exception {
        long userId = createUser("pctl3");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertPitch(analysisId, "DONE", 2, null, contentJson(fileIds(analysisId).get(0), null));

        mockMvc.perform(post(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("PITCH_429"))
                .andExpect(jsonPath("$.message").value("이 분석의 소개 자료 다시 만들기 횟수(2회)를 모두 썼습니다."));
    }

    @Test
    void AC9_요청한_적이_없으면_진행_중_분석이어도_NONE이다() throws Exception {
        long userId = createUser("pctl4");
        long analysisId = analysis(userId, "EXPLAINING", "JUNIOR");

        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NONE"))
                .andExpect(jsonPath("$.content").value(nullValue()))
                .andExpect(jsonPath("$.regenerationsLeft").value(2));
    }

    @Test
    void AC9_DONE이면_내용을_주고_관련_카드는_숨김_카드를_뺀다() throws Exception {
        long userId = createUser("pctl5");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long shown = concept("P보임", "PUBLISHED");
        long hidden = concept("P숨김", "HIDDEN");
        link(analysisId, shown, "쓰임");
        link(analysisId, hidden, "숨김");
        long fileId = fileIds(analysisId).get(0);
        insertPitch(
                analysisId,
                "DONE",
                1,
                null,
                contentJson(fileId, shown)
                        .replace(
                                "\"conceptIds\":[" + shown + "]",
                                "\"conceptIds\":[" + shown + "," + hidden + "]"));

        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.regenerationsLeft").value(1))
                .andExpect(jsonPath("$.generatedAt").isNotEmpty())
                .andExpect(jsonPath("$.content.shortScript").value("30초 소개"))
                .andExpect(jsonPath("$.content.longScript").value("2분 소개"))
                .andExpect(jsonPath("$.content.techChoices.length()").value(2))
                .andExpect(jsonPath("$.content.techChoices[0].name").value("Spring MVC"))
                .andExpect(jsonPath("$.content.techChoices[0].alternatives[0]").value("WebFlux"))
                .andExpect(jsonPath("$.content.techChoices[0].evidence[0].fileId").value(fileId))
                .andExpect(jsonPath("$.content.techChoices[0].evidence[0].startLine").value(1))
                .andExpect(jsonPath("$.content.techChoices[0].concepts.length()").value(1))
                .andExpect(jsonPath("$.content.techChoices[0].concepts[0].id").value(shown))
                .andExpect(jsonPath("$.content.techChoices[0].concepts[0].name").value("I1A-P보임"))
                .andExpect(jsonPath("$.content.techChoices[1].concepts.length()").value(0));
    }

    @Test
    void AC4_LLM_502로_FAILED면_소개_자료_전용_문구를_주고_내용은_null이다() throws Exception {
        long userId = createUser("pctl6");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertPitch(analysisId, "FAILED", 0, "LLM_502");

        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("LLM_502"))
                .andExpect(
                        jsonPath("$.errorMessage")
                                .value("AI 응답 형식이 올바르지 않아 소개 자료를 만들지 못했습니다. 다시 요청해 주세요."))
                .andExpect(jsonPath("$.content").value(nullValue()));
    }

    private static final String REPO = "https://github.com/demo/todo-app";
    private static final String SHA = "a1b2c3d4e5f60718293a4b5c6d7e8f9012345678";

    /** 분석을 GitHub 저장소 프로젝트의 버전 3(커밋 SHA)에 붙인다. */
    private void githubVersion3(long userId, long analysisId) {
        long projectId = TestProjects.url(jdbc, userId, REPO);
        jdbc.update(
                "INSERT INTO project_versions (project_id, number, commit_sha, committed_at)"
                        + " VALUES (?, 3, ?, '2026-12-01 09:00:00')",
                projectId,
                SHA);
        long versionId =
                jdbc.queryForObject(
                        "SELECT id FROM project_versions WHERE project_id = ? AND number = 3",
                        Long.class,
                        projectId);
        jdbc.update(
                "UPDATE analyses SET project_id = ?, project_version_id = ?, source_type = 'URL',"
                        + " source_url = ? WHERE id = ?",
                projectId,
                versionId,
                REPO,
                analysisId);
    }

    private String portfolioUrl(long analysisId) {
        return "/api/analyses/" + analysisId + "/portfolio";
    }

    @Test
    void AC12_소개_자료가_DONE이면_Markdown_파일을_주고_근거는_커밋_고정_링크다() throws Exception {
        long userId = createUser("pctl7");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        githubVersion3(userId, analysisId);
        long fileId = fileIds(analysisId).get(0);
        insertPitch(analysisId, "DONE", 0, null, contentJson(fileId, null));
        long interviewId = insertInterview(analysisId, "DONE", 0, null);
        insertQuestion(interviewId, 1, fileId, "[]");

        String body =
                mockMvc.perform(
                                get(portfolioUrl(analysisId))
                                        .header("Authorization", bearer(userId)))
                        .andExpect(status().isOk())
                        .andExpect(header().string("Content-Type", startsWith("text/markdown")))
                        .andExpect(
                                header().string(
                                                "Content-Disposition",
                                                allOf(
                                                        startsWith("attachment;"),
                                                        containsString(
                                                                "filename*=UTF-8''todo-app-v3.md"))))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8);

        org.assertj.core.api.Assertions.assertThat(body)
                .startsWith("# todo-app\n\n> 할 일 앱\n")
                .contains("- 버전: v3 · 커밋 `a1b2c3d` (2026-12-01)")
                .contains("## 30초 소개\n\n30초 소개")
                .contains("### Spring MVC")
                .contains(
                        "[src/main/java/todo/TodoController.java#L1-L2]("
                                + REPO
                                + "/blob/"
                                + SHA
                                + "/src/main/java/todo/TodoController.java#L1-L2)")
                .contains("## 면접 예상 질문\n\n### 핵심 흐름\n\n1. 질문 1")
                .endsWith(PortfolioMarkdown.FOOTER + "\n");
    }

    @Test
    void AC13_면접_질문이_DONE이_아니면_면접_절을_빼고_ZIP이면_경로_줄로_쓴다() throws Exception {
        long userId = createUser("pctl8");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertPitch(analysisId, "DONE", 0, null, contentJson(fileIds(analysisId).get(0), null));
        insertInterview(analysisId, "PENDING", 0, null);

        mockMvc.perform(get(portfolioUrl(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("## 면접 예상 질문"))))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "- 근거:"
                                                    + " `src/main/java/todo/TodoController.java:L1-L2`")));
    }

    @Test
    void AC13_소개_자료가_DONE이_아니면_409_남의_것은_404_토큰_없으면_401() throws Exception {
        long userId = createUser("pctl9");
        long other = createUser("pctl9o");
        long none = analysis(userId, "DONE", "JUNIOR");
        long pending = analysis(userId, "DONE", "JUNIOR");
        insertPitch(pending, "PENDING", 1, null, contentJson(fileIds(pending).get(0), null));

        mockMvc.perform(get(portfolioUrl(none)).header("Authorization", bearer(userId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PITCH_001"))
                .andExpect(jsonPath("$.message").value("소개 자료를 먼저 만들어 주세요."));
        mockMvc.perform(get(portfolioUrl(pending)).header("Authorization", bearer(userId)))
                .andExpect(status().isConflict());
        mockMvc.perform(get(portfolioUrl(pending)).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get(portfolioUrl(pending))).andExpect(status().isUnauthorized());
    }

    @Test
    void AC13_삭제된_분석과_없는_id의_포트폴리오는_404() throws Exception {
        long userId = createUser("pctl10");
        long deleted = analysis(userId, "DONE", "JUNIOR");
        insertPitch(deleted, "DONE", 0, null, contentJson(fileIds(deleted).get(0), null));
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", deleted);

        mockMvc.perform(get(portfolioUrl(deleted)).header("Authorization", bearer(userId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get(portfolioUrl(Long.MAX_VALUE)).header("Authorization", bearer(userId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
    }

    @Test
    void AC8_AC13_팀에_공유된_분석도_주인이_아니면_소개_자료_포트폴리오_모두_404() throws Exception {
        long owner = createUser("pctl11");
        long member = createUser("pctl11m");
        long shared = analysis(owner, "DONE", "JUNIOR");
        insertPitch(shared, "DONE", 0, null, contentJson(fileIds(shared).get(0), null));
        jdbc.update(
                "INSERT INTO teams (name, invite_code, owner_id) VALUES ('i2팀', 'I2AC8TM1', ?)",
                owner);
        long teamId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update(
                "INSERT INTO team_members (team_id, user_id, role) VALUES (?, ?, 'OWNER'), (?, ?,"
                        + " 'MEMBER')",
                teamId,
                owner,
                teamId,
                member);
        jdbc.update(
                "INSERT INTO team_analyses (team_id, analysis_id) VALUES (?, ?)", teamId, shared);

        mockMvc.perform(post(url(shared)).header("Authorization", bearer(member)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get(url(shared)).header("Authorization", bearer(member)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get(portfolioUrl(shared)).header("Authorization", bearer(member)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get(portfolioUrl(shared)).header("Authorization", bearer(owner)))
                .andExpect(status().isOk());
        assertThat(pitchRow(shared).get("regenerations")).isEqualTo(0);
    }

    // ── WP-2 AC23 (R24): FAILED 다시 시도 상한 ──

    @Test
    void WP2_AC23_FAILED_소개_자료는_3번까지_다시_시도하고_4번째는_429_PITCH_002() throws Exception {
        long userId = createUser("wp2ac23p");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long pitchId = insertPitch(analysisId, "FAILED", 0, "LLM_503");
        jdbc.update("UPDATE analysis_pitches SET retry_count = 3 WHERE id = ?", pitchId);

        mockMvc.perform(post(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("PITCH_002"))
                .andExpect(jsonPath("$.message").value("이 분석의 소개 자료 다시 시도 횟수(3회)를 모두 썼습니다."));

        jdbc.update("UPDATE analysis_pitches SET retry_count = 2 WHERE id = ?", pitchId);
        mockMvc.perform(post(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isAccepted());
    }

    // ── WP-2b (#383): 비상 스위치·하루 상한이면 FAILED 다시 시도도 접수에서 거절 ──

    @Test
    void WP2b_비상_스위치면_FAILED_소개_자료_다시_시도는_503_LLM_001이고_retry_count가_그대로() throws Exception {
        long userId = createUser("wp2bp");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long id = insertPitch(analysisId, "FAILED", 1, "LLM_503");
        jdbc.update("UPDATE analysis_pitches SET retry_count = 1 WHERE id = ?", id);
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(false);

        mockMvc.perform(post(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("LLM_001"))
                .andExpect(jsonPath("$.message").value("AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요."));

        java.util.Map<String, Object> row =
                jdbc.queryForMap(
                        "SELECT status, retry_count, regenerations FROM analysis_pitches WHERE id ="
                                + " ?",
                        id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(((Number) row.get("retry_count")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("regenerations")).intValue()).isEqualTo(1);
        // 앞 테스트가 접수한 비동기 생성이 늦게 같은 목에 닿을 수 있어 이 행 id로만 본다 (#404)
        org.mockito.Mockito.verify(generator, org.mockito.Mockito.never()).generate(id);
    }

    @Test
    void WP2b_범위_밖_비상_스위치여도_처음_만들기와_DONE_다시_만들기는_202로_접수한다() throws Exception {
        long userId = createUser("wp2bp2");
        long none = analysis(userId, "DONE", "JUNIOR");
        long done = analysis(userId, "DONE", "JUNIOR");
        insertPitch(done, "DONE", 0, null, contentJson(fileIds(done).get(0), null));
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(false);

        // #383 결정: 처음 만들기·DONE 다시 만들기는 막지 않는다 (FAILED 다시 시도만)
        mockMvc.perform(post(url(none)).header("Authorization", bearer(userId)))
                .andExpect(status().isAccepted());
        mockMvc.perform(post(url(done)).header("Authorization", bearer(userId)))
                .andExpect(status().isAccepted());
    }

    // ── WP-9 나중 I7: 소개 글 고치기 (AC32·AC33) ──

    private org.springframework.test.web.servlet.ResultActions putScript(
            long userId, long analysisId, String shortScript, String longScript) throws Exception {
        return mockMvc.perform(
                put(url(analysisId) + "/script")
                        .header("Authorization", bearer(userId))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(
                                "{\"shortScript\":"
                                        + (shortScript == null ? "null" : "\"" + shortScript + "\"")
                                        + ",\"longScript\":"
                                        + (longScript == null ? "null" : "\"" + longScript + "\"")
                                        + "}"));
    }

    @Test
    void WP9_AC32_고친_글을_저장하면_editedScript가_있고_AI_원본은_그대로고_지우면_null이다() throws Exception {
        long userId = createUser("pc32");
        long other = createUser("pc32o");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertPitch(analysisId, "DONE", 0, null, contentJson(fileIds(analysisId).get(0), null));

        putScript(userId, analysisId, "내가 고친 30초", "내가 고친 2분")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.editedScript.shortScript").value("내가 고친 30초"))
                .andExpect(jsonPath("$.editedScript.longScript").value("내가 고친 2분"))
                .andExpect(jsonPath("$.editedScript.editedAt").isNotEmpty())
                .andExpect(jsonPath("$.content.shortScript").value("30초 소개"))
                .andExpect(jsonPath("$.editedBeforeRegeneration").value(false));
        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$.editedScript.shortScript").value("내가 고친 30초"))
                .andExpect(jsonPath("$.content.longScript").value("2분 소개"));

        // 길이·빈 값 400, 남의 분석 404
        putScript(userId, analysisId, "가".repeat(601), "b")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.shortScript").isNotEmpty());
        putScript(userId, analysisId, "a", "  ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.longScript").isNotEmpty());
        putScript(userId, analysisId, "a", "가".repeat(3001))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.longScript").isNotEmpty());
        putScript(other, analysisId, "a", "b")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(delete(url(analysisId) + "/script").header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete(url(analysisId) + "/script").header("Authorization", bearer(userId)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$.editedScript").value(nullValue()))
                .andExpect(jsonPath("$.content.shortScript").value("30초 소개"));
        assertThat(pitchRow(analysisId).get("edited_short_script")).isNull();

        // 소개 자료가 DONE이 아니면 409
        long pending = analysis(userId, "DONE", "JUNIOR");
        insertPitch(pending, "PENDING", 0, null);
        putScript(userId, pending, "a", "b")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PITCH_001"));
        mockMvc.perform(delete(url(pending) + "/script").header("Authorization", bearer(userId)))
                .andExpect(status().isConflict());
    }

    @Test
    void WP9_AC33_포트폴리오는_고친_글을_쓰고_다시_만들어도_고친_글이_남아_editedBeforeRegeneration이다() throws Exception {
        long userId = createUser("pc33");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertPitch(analysisId, "DONE", 0, null, contentJson(fileIds(analysisId).get(0), null));
        putScript(userId, analysisId, "내가 고친 30초", "내가 고친 2분").andExpect(status().isOk());

        String body =
                mockMvc.perform(
                                get(portfolioUrl(analysisId))
                                        .header("Authorization", bearer(userId)))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8);
        assertThat(body)
                .contains("## 30초 소개\n\n내가 고친 30초")
                .contains("## 2분 소개\n\n내가 고친 2분")
                .doesNotContain("## 30초 소개\n\n30초 소개");

        // 다시 만들어 DONE이 되면(generated_at이 고친 뒤) 고친 글은 남고 editedBeforeRegeneration
        jdbc.update(
                "UPDATE analysis_pitches SET edited_at = ?, generated_at = ? WHERE analysis_id = ?",
                java.time.LocalDateTime.now(KST).minusHours(1).withNano(0),
                java.time.LocalDateTime.now(KST).withNano(0),
                analysisId);
        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(jsonPath("$.editedScript.shortScript").value("내가 고친 30초"))
                .andExpect(jsonPath("$.editedBeforeRegeneration").value(true));
    }
}
