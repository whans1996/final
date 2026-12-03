package com.vibenote.interview;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** I-2 AC1(202 응답)·AC4(실패 문구)·AC8(권한·상태)·AC9(조회). 생성기는 가짜로 둔다. */
class PitchControllerTest extends PitchTestSupport {

    @MockitoBean PitchGenerator generator;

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
}
