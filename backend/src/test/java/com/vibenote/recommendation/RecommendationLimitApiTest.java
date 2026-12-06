package com.vibenote.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmBudget;
import com.vibenote.llm.LlmBudgetExceededException;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-4 AC3·AC4 추천 이유 LLM 하루 한도·실패 유예 (docs/specs/WP-4-analysis-request.md). 오늘 = 2026-11-20 10:00,
 * 한도 기본 20, 실패 유예 기본 10분.
 */
class RecommendationLimitApiTest extends RecommendationTestSupport {

    @MockitoSpyBean LlmClient llmClient;
    @MockitoSpyBean LlmBudget llmBudget;
    @MockitoSpyBean RecommendationMapper recommendationMapper;

    private ResultActions recommend(long userId) throws Exception {
        return mockMvc.perform(
                get("/api/recommendations").header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private long recommendCalls() {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(0)).complete(captor.capture());
        return captor.getAllValues().stream().filter(r -> r.stage() == LlmStage.RECOMMEND).count();
    }

    private void insertCalls(long userId, int n, boolean succeeded, LocalDateTime at) {
        for (int i = 0; i < n; i++) {
            jdbc.update(
                    "INSERT INTO recommendation_llm_calls (user_id, succeeded, created_at)"
                            + " VALUES (?, ?, ?)",
                    userId,
                    succeeded,
                    at);
        }
    }

    private void failRecommend() {
        doThrow(new BusinessException(ErrorCode.LLM_503))
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.RECOMMEND));
    }

    @Test
    void AC3_오늘_한도만큼_불렀으면_LLM_없이_200_RULE이고_aiPending은_false다() throws Exception {
        long me = createUser("wp4ac3", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");
        insertCalls(me, 20, true, FIXED_NOW.minusHours(1));

        recommend(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].reasonSource").value("RULE"))
                .andExpect(jsonPath("$.aiPending").value(false));
        assertThat(recommendCalls()).isZero();

        mockMvc.perform(get("/api/users/me/ai-usage").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.kind == 'RECOMMENDATION')].limit").value(20))
                .andExpect(jsonPath("$.items[?(@.kind == 'RECOMMENDATION')].used").value(20))
                .andExpect(jsonPath("$.items[?(@.kind == 'RECOMMENDATION')].remaining").value(0));
    }

    @Test
    void AC3_어제_호출은_세지_않고_성공도_1회로_센다() throws Exception {
        long me = createUser("wp4ac3y", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");
        insertCalls(me, 20, true, FIXED_NOW.minusDays(1));

        recommend(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].reasonSource").value("AI"))
                .andExpect(jsonPath("$.aiPending").value(false));
        assertThat(recommendCalls()).isEqualTo(1);
        assertThat(count("recommendation_llm_calls", "user_id = ? AND succeeded = TRUE", me))
                .isEqualTo(21);
    }

    @Test
    void AC3_비상_스위치나_전체_상한이면_503이_아니라_RULE이고_호출을_세지_않는다() throws Exception {
        long me = createUser("wp4ac3b", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");
        doReturn(false).when(llmBudget).available();

        recommend(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].reasonSource").value("RULE"))
                .andExpect(jsonPath("$.aiPending").value(false));
        assertThat(recommendCalls()).isZero();
        assertThat(count("recommendation_llm_calls", "user_id = ?", me)).isZero();
    }

    @Test
    void AC4_실패하면_실패를_1회로_세고_유예_안에는_다시_부르지_않으며_유예가_지나면_부른다() throws Exception {
        long me = createUser("wp4ac4", "JUNIOR");
        long other = createUser("wp4ac4o", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");
        failRecommend();

        recommend(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].reasonSource").value("RULE"))
                .andExpect(jsonPath("$.aiPending").value(false));
        assertThat(recommendCalls()).isEqualTo(1);
        assertThat(count("recommendation_llm_calls", "user_id = ? AND succeeded = FALSE", me))
                .isEqualTo(1);

        // 유예 안: 부르지 않는다
        recommend(me).andExpect(jsonPath("$.aiPending").value(false));
        assertThat(recommendCalls()).isEqualTo(1);

        // 유예는 회원별이다
        recommend(other).andExpect(status().isOk());
        assertThat(recommendCalls()).isEqualTo(2);

        // 9분 59초 전 실패는 아직 유예 안, 10분이 지나면 다시 부른다
        jdbc.update(
                "UPDATE recommendation_llm_calls SET created_at = ? WHERE user_id = ?",
                FIXED_NOW.minusMinutes(9).minusSeconds(59),
                me);
        recommend(me).andExpect(status().isOk());
        assertThat(recommendCalls()).isEqualTo(2);
        jdbc.update(
                "UPDATE recommendation_llm_calls SET created_at = ? WHERE user_id = ?",
                FIXED_NOW.minusMinutes(10),
                me);
        recommend(me).andExpect(status().isOk());
        assertThat(recommendCalls()).isEqualTo(3);
    }

    @Test
    void AC3_이유_저장이_실패해도_LLM_호출은_1회로_센다_리뷰_반영() throws Exception {
        long me = createUser("wp4ac3s", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");
        doThrow(new IllegalStateException("저장 실패"))
                .when(recommendationMapper)
                .upsertReasons(anyLong(), any(), any());

        recommend(me).andExpect(status().isOk());

        assertThat(recommendCalls()).isEqualTo(1);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM recommendation_llm_calls WHERE user_id = ?",
                                Integer.class,
                                me))
                .isEqualTo(1);
    }

    @Test
    void AC3_접수_뒤_실행_전에_전체_상한이_차면_공급자를_부르지_않고_호출도_유예도_세지_않는다_Codex() throws Exception {
        long me = createUser("wp4ac3g", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");
        // 요청 스레드(접수 mayCall)에서는 열려 있고, 백그라운드 실행 때는 다른 분석이 전체 상한을 채웠다
        Thread requestThread = Thread.currentThread();
        doAnswer(inv -> Thread.currentThread() == requestThread).when(llmBudget).available();

        recommend(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].reasonSource").value("RULE"));

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM recommendation_llm_calls WHERE user_id = ?",
                                Integer.class,
                                me))
                .isZero();
    }

    private int callRows(long userId, boolean succeeded) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM recommendation_llm_calls WHERE user_id = ? AND succeeded = ?",
                Integer.class,
                userId,
                succeeded);
    }

    @Test
    void AC4_상한_직전_마지막_호출이_실제로_실패하면_그_뒤_상한이_차도_실패_1회로_센다_Codex() throws Exception {
        long me = createUser("wp4ac4last", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");
        failRecommend();
        // 접수·실행 전 확인까지는 열려 있고, 실패한 호출이 기록된 뒤에는 상한이 찼다
        Thread requestThread = Thread.currentThread();
        AtomicInteger background = new AtomicInteger();
        doAnswer(
                        inv ->
                                Thread.currentThread() == requestThread
                                        || background.getAndIncrement() == 0)
                .when(llmBudget)
                .available();

        recommend(me).andExpect(status().isOk());

        assertThat(recommendCalls()).isEqualTo(1);
        assertThat(callRows(me, false)).isEqualTo(1);
    }

    @Test
    void AC4_첫_응답이_형식_오류이고_재시도가_비용_가드에_막혀도_이미_한_호출은_1회로_센다_Codex() throws Exception {
        long me = createUser("wp4ac4retry", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");
        doReturn(new LlmResponse("형식이 아닌 답", "mock", 1, 1))
                .doThrow(new LlmBudgetExceededException())
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.RECOMMEND));
        // 첫 호출 뒤 다른 요청이 전체 상한을 채워 재시도는 비용 가드가 막았다
        Thread requestThread = Thread.currentThread();
        AtomicInteger background = new AtomicInteger();
        doAnswer(
                        inv ->
                                Thread.currentThread() == requestThread
                                        || background.getAndIncrement() == 0)
                .when(llmBudget)
                .available();

        recommend(me).andExpect(status().isOk());

        assertThat(callRows(me, false)).isEqualTo(1);
    }

    @Test
    void AC4_같은_회원_동시_요청이_검사와_슬롯_사이에_실패를_남겨도_유예_중에_다시_부르지_않는다_Codex() throws Exception {
        long me = createUser("wp4ac4race", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");
        failRecommend();
        // 첫 요청이 실패 유예를 읽은 직후(아직 실패 없음), 같은 회원의 다른 요청이 생성·실패 기록·슬롯 반납까지 끝낸다
        AtomicBoolean raced = new AtomicBoolean();
        doAnswer(
                        inv -> {
                            // 매퍼는 인터페이스 프록시라 실제 메서드 대신 같은 SQL로 읽는다
                            LocalDateTime lastFailure =
                                    jdbc.queryForObject(
                                            "SELECT MAX(created_at) FROM recommendation_llm_calls"
                                                    + " WHERE user_id = ? AND succeeded = FALSE",
                                            LocalDateTime.class,
                                            me);
                            if (raced.compareAndSet(false, true)) {
                                recommend(me).andExpect(status().isOk());
                            }
                            return lastFailure;
                        })
                .when(recommendationMapper)
                .findLastFailedLlmCallAt(me);

        recommend(me).andExpect(status().isOk());

        assertThat(recommendCalls()).isEqualTo(1);
        assertThat(callRows(me, false)).isEqualTo(1);
    }
}
