package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** I-1a AC1(202 응답)·AC8(권한·상태)·AC9(조회). 생성기는 가짜로 둔다. */
class InterviewControllerTest extends InterviewTestSupport {

    @MockitoBean InterviewGenerator generator;

    /** WP-2b: 비상 스위치·하루 상한을 테스트마다 바꾼다. 기본은 쓸 수 있음. */
    @MockitoBean com.vibenote.llm.LlmBudget llmBudget;

    @BeforeEach
    void llmAvailable() {
        // #404 (WP-9 AC43): 앞 테스트가 접수한 비동기 생성 호출 기록을 지우고 시작한다. never() 검증은 그래도 이 테스트의 id로 좁힌다
        org.mockito.Mockito.reset(generator);
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(true);
    }

    private String url(long analysisId) {
        return "/api/analyses/" + analysisId + "/interview";
    }

    @Test
    void AC1_DONE_분석에_면접_질문을_요청하면_202와_PENDING을_받는다() throws Exception {
        long userId = createUser("ctl1");
        long analysisId = analysis(userId, "DONE", "JUNIOR");

        mockMvc.perform(post(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.analysisId").value(analysisId))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.errorCode").isEmpty())
                .andExpect(jsonPath("$.errorMessage").isEmpty())
                .andExpect(jsonPath("$.regenerationsLeft").value(2))
                .andExpect(jsonPath("$.questions").value(nullValue()))
                .andExpect(jsonPath("$.generatedAt").isEmpty());
    }

    @Test
    void AC8_DONE이_아니면_409_남의_것_없는_것_삭제된_것은_404_토큰_없으면_401() throws Exception {
        long userId = createUser("ctl2");
        long other = createUser("ctl2o");
        long running = analysis(userId, "QUIZ", "JUNIOR");
        long done = analysis(userId, "DONE", "JUNIOR");
        long deleted = analysis(userId, "DONE", "JUNIOR");
        jdbc.update(
                "UPDATE analyses SET deleted_at = NOW(), is_public = TRUE WHERE id = ?", deleted);
        jdbc.update("UPDATE analyses SET is_public = TRUE WHERE id = ?", done);

        mockMvc.perform(post(url(running)).header("Authorization", bearer(userId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INTERVIEW_409"));
        mockMvc.perform(post(url(done)).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(get(url(done)).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ANALYSIS_404"));
        mockMvc.perform(post(url(deleted)).header("Authorization", bearer(userId)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(url(deleted)).header("Authorization", bearer(userId)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(url(999_999_999L)).header("Authorization", bearer(userId)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(url(done)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
        mockMvc.perform(get(url(done))).andExpect(status().isUnauthorized());
    }

    @Test
    void AC8_팀에_공유된_분석도_주인이_아니면_POST_GET_모두_404() throws Exception {
        long owner = createUser("ctl2t");
        long member = createUser("ctl2m");
        long shared = analysis(owner, "DONE", "JUNIOR");
        jdbc.update(
                "INSERT INTO teams (name, invite_code, owner_id) VALUES ('i1a팀', 'I1AAC8TM', ?)",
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
        Integer rows =
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM analysis_interviews WHERE analysis_id = ?",
                        Integer.class,
                        shared);
        assertThat(rows).isZero();
    }

    @Test
    void AC6_다시_만들기_횟수를_다_쓰면_429() throws Exception {
        long userId = createUser("ctl3");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertInterview(analysisId, "DONE", 2, null);

        mockMvc.perform(post(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("INTERVIEW_429"))
                .andExpect(jsonPath("$.message").value("이 분석의 면접 질문 다시 만들기 횟수(2회)를 모두 썼습니다."));
    }

    @Test
    void AC9_요청한_적이_없으면_진행_중_분석이어도_NONE이다() throws Exception {
        long userId = createUser("ctl4");
        long running = analysis(userId, "EXPLAINING", "JUNIOR");

        mockMvc.perform(get(url(running)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NONE"))
                .andExpect(jsonPath("$.questions").value(nullValue()))
                .andExpect(jsonPath("$.regenerationsLeft").value(2));
    }

    @Test
    void AC9_DONE이면_질문을_no_순으로_주고_관련_카드는_숨김_삭제된_카드를_뺀다() throws Exception {
        long userId = createUser("ctl5");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long fileId = fileIds(analysisId).get(0);
        long shown = concept("보임", "PUBLISHED");
        long draft = concept("초안", "DRAFT");
        long hidden = concept("숨김", "HIDDEN");
        long removed = concept("지움", "DRAFT");
        link(analysisId, shown, null);
        link(analysisId, draft, null);
        link(analysisId, hidden, null);
        link(analysisId, removed, null);
        long interviewId = insertInterview(analysisId, "DONE", 1, null);
        insertQuestion(interviewId, 2, fileId, "[]");
        insertQuestion(
                interviewId,
                1,
                fileId,
                "[%d, %d, %d, %d]".formatted(hidden, shown, removed, draft));
        jdbc.update("DELETE FROM concepts WHERE id = ?", removed);

        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.regenerationsLeft").value(1))
                .andExpect(jsonPath("$.generatedAt").isNotEmpty())
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andExpect(jsonPath("$.questions[0].no").value(1))
                .andExpect(jsonPath("$.questions[0].category").value("FLOW"))
                .andExpect(jsonPath("$.questions[0].question").value("질문 1"))
                .andExpect(jsonPath("$.questions[0].keyPoints[0]").value("포인트"))
                .andExpect(jsonPath("$.questions[0].evidence[0].fileId").value(fileId))
                .andExpect(jsonPath("$.questions[0].evidence[0].startLine").value(1))
                .andExpect(jsonPath("$.questions[0].evidence[0].endLine").value(2))
                .andExpect(jsonPath("$.questions[0].concepts.length()").value(2))
                .andExpect(jsonPath("$.questions[0].concepts[0].id").value(shown))
                .andExpect(jsonPath("$.questions[0].concepts[0].name").value("I1A-보임"))
                .andExpect(jsonPath("$.questions[0].concepts[1].id").value(draft))
                .andExpect(jsonPath("$.questions[1].no").value(2))
                .andExpect(jsonPath("$.questions[1].concepts.length()").value(0));
    }

    @Test
    void AC9_FAILED면_오류_코드와_문구를_주고_질문은_null이다() throws Exception {
        long userId = createUser("ctl6");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertInterview(analysisId, "FAILED", 0, "LLM_503");

        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("LLM_503"))
                .andExpect(jsonPath("$.errorMessage").value("AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요."))
                .andExpect(jsonPath("$.questions").value(nullValue()));
    }

    @Test
    void AC9_이슈473_다시_만들기가_실패해_DONE으로_돌아왔으면_질문과_함께_오류_코드와_문구를_준다() throws Exception {
        long userId = createUser("ctl473");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "DONE", 0, "LLM_503");
        insertQuestion(interviewId, 1, fileIds(analysisId).get(0), "[]");

        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.errorCode").value("LLM_503"))
                .andExpect(jsonPath("$.errorMessage").value("AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요."))
                .andExpect(jsonPath("$.questions.length()").value(1))
                .andExpect(jsonPath("$.generatedAt").isNotEmpty());
    }

    @Test
    void AC4_LLM_502로_FAILED면_면접_질문_전용_문구를_준다() throws Exception {
        // 공통 LLM_502 문구는 "설명을 만들지 못했습니다"라 면접 탭에 맞지 않는다 (reviewer 권장, 결정로그 11-28)
        long userId = createUser("ctl7");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        insertInterview(analysisId, "FAILED", 0, "LLM_502");

        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errorCode").value("LLM_502"))
                .andExpect(
                        jsonPath("$.errorMessage")
                                .value("AI 응답 형식이 올바르지 않아 면접 질문을 만들지 못했습니다. 다시 요청해 주세요."));
    }

    // ── T-1b AC6 (docs/specs/T-1b-interview-not-mine.md) ──

    @Test
    void T1b_AC6_DONE이면_만들_때_쓴_담당_폴더와_NOT_MINE_범주를_준다() throws Exception {
        long userId = createUser("ctl9");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "DONE", 0, null);
        insertQuestion(interviewId, 1, fileIds(analysisId).get(0), "[]");
        insertQuestion(interviewId, 2, fileIds(analysisId).get(1), "[]");
        jdbc.update(
                "UPDATE interview_questions SET category = 'NOT_MINE' WHERE interview_id = ? AND"
                        + " no = 2",
                interviewId);
        jdbc.update(
                "UPDATE analysis_interviews SET owned_paths = JSON_ARRAY('src/main/java/todo/web',"
                        + " 'src/main/java/todo/TodoController.java') WHERE id = ?",
                interviewId);

        mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.ownedPaths[0]").value("src/main/java/todo/web"))
                .andExpect(
                        jsonPath("$.ownedPaths[1]").value("src/main/java/todo/TodoController.java"))
                .andExpect(jsonPath("$.questions[0].category").value("FLOW"))
                .andExpect(jsonPath("$.questions[1].category").value("NOT_MINE"));
    }

    @Test
    void T1b_AC6_담당_없이_만들었거나_DONE이_아니면_ownedPaths는_null이다() throws Exception {
        long userId = createUser("ctl10");
        long plain = analysis(userId, "DONE", "JUNIOR");
        long plainInterview = insertInterview(plain, "DONE", 0, null);
        insertQuestion(plainInterview, 1, fileIds(plain).get(0), "[]");
        long pending = analysis(userId, "DONE", "JUNIOR");
        long pendingInterview = insertInterview(pending, "PENDING", 1, null);
        jdbc.update(
                "UPDATE analysis_interviews SET owned_paths = JSON_ARRAY('old') WHERE id = ?",
                pendingInterview);
        long none = analysis(userId, "DONE", "JUNIOR");

        for (long analysisId : new long[] {plain, pending, none}) {
            mockMvc.perform(get(url(analysisId)).header("Authorization", bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.ownedPaths").value(nullValue()));
        }
        mockMvc.perform(post(url(plain)).header("Authorization", bearer(userId)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.ownedPaths").value(nullValue()));
    }

    // ── WP-2 AC23 (R24): FAILED 다시 시도 상한, DONE 다시 만들기와 따로 센다 ──

    @Test
    void WP2_AC23_FAILED_면접_질문은_3번까지_다시_시도하고_4번째는_429_INTERVIEW_003() throws Exception {
        long userId = createUser("wp2ac23");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long interviewId = insertInterview(analysisId, "FAILED", 2, "LLM_503");
        jdbc.update("UPDATE analysis_interviews SET retry_count = 2 WHERE id = ?", interviewId);

        mockMvc.perform(post(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isAccepted());

        jdbc.update(
                "UPDATE analysis_interviews SET status = 'FAILED', error_code = 'LLM_503' WHERE id"
                        + " = ?",
                interviewId);
        mockMvc.perform(post(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("INTERVIEW_003"));
        org.assertj.core.api.Assertions.assertThat(
                        jdbc.queryForObject(
                                "SELECT regenerations FROM analysis_interviews WHERE id = ?",
                                Integer.class,
                                interviewId))
                .isEqualTo(2);
    }

    // ── WP-2b (#383): 비상 스위치·하루 상한이면 FAILED 다시 시도도 접수에서 거절 ──

    @Test
    void WP2b_비상_스위치면_FAILED_면접_질문_다시_시도는_503_LLM_001이고_retry_count가_그대로() throws Exception {
        long userId = createUser("wp2bi");
        long analysisId = analysis(userId, "DONE", "JUNIOR");
        long id = insertInterview(analysisId, "FAILED", 1, "LLM_503");
        jdbc.update("UPDATE analysis_interviews SET retry_count = 1 WHERE id = ?", id);
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(false);

        mockMvc.perform(post(url(analysisId)).header("Authorization", bearer(userId)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("LLM_001"))
                .andExpect(jsonPath("$.message").value("AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요."));

        java.util.Map<String, Object> row =
                jdbc.queryForMap(
                        "SELECT status, retry_count, regenerations FROM analysis_interviews WHERE"
                                + " id = ?",
                        id);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(((Number) row.get("retry_count")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("regenerations")).intValue()).isEqualTo(1);
        // 앞 테스트가 접수한 비동기 생성이 늦게 같은 목에 닿을 수 있어 이 행 id로만 본다 (#404)
        org.mockito.Mockito.verify(generator, org.mockito.Mockito.never()).generate(id);
    }

    @Test
    void WP2b_범위_밖_비상_스위치여도_처음_만들기와_DONE_다시_만들기는_202로_접수한다() throws Exception {
        long userId = createUser("wp2bi2");
        long none = analysis(userId, "DONE", "JUNIOR");
        long done = analysis(userId, "DONE", "JUNIOR");
        insertInterview(done, "DONE", 0, null);
        org.mockito.BDDMockito.given(llmBudget.available()).willReturn(false);

        // #383 결정: 처음 만들기·DONE 다시 만들기는 막지 않는다 (FAILED 다시 시도만)
        mockMvc.perform(post(url(none)).header("Authorization", bearer(userId)))
                .andExpect(status().isAccepted());
        mockMvc.perform(post(url(done)).header("Authorization", bearer(userId)))
                .andExpect(status().isAccepted());
    }

    // ── WP-9 AC21 (T4): 팀 프로젝트 분석인지 ──

    @Test
    void WP9_AC21_팀_프로젝트_분석이면_담당_없이도_teamProject는_true_개인_프로젝트는_false() throws Exception {
        long userId = createUser("wp9t4");
        long team = analysis(userId, "DONE", "JUNIOR");
        own(userId, team);
        long personal = analysis(userId, "DONE", "JUNIOR");
        insertInterview(team, "DONE", 0, null);

        mockMvc.perform(get(url(team)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamProject").value(true))
                .andExpect(jsonPath("$.ownedPaths").value(nullValue()));
        mockMvc.perform(get(url(personal)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NONE"))
                .andExpect(jsonPath("$.teamProject").value(false));

        // WP-4 AC23과 같은 규칙: 같은 주소라도 브랜치·하위 폴더 분석은 팀 프로젝트로 보지 않는다 (담당도 못 찾으므로, 리뷰 반영)
        long branch = analysis(userId, "DONE", "JUNIOR");
        jdbc.update(
                "INSERT INTO projects (user_id, source_type, source_url, source_ref, source_subdir,"
                        + " name) VALUES (?, 'URL', 'https://github.com/demo/todo-app', 'dev', '',"
                        + " 'todo-app')",
                userId);
        jdbc.update(
                "UPDATE analyses SET project_id = (SELECT id FROM projects WHERE user_id = ? AND"
                        + " source_ref = 'dev') WHERE id = ?",
                userId,
                branch);
        mockMvc.perform(get(url(branch)).header("Authorization", bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamProject").value(false));
    }
}
