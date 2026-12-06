package com.vibenote.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/**
 * WP-4 AC1·AC2 추천 이유 마감·백그라운드 생성 (docs/specs/WP-4-analysis-request.md). 마감은 300ms로 줄이고, 느린 LLM은
 * latch로 붙잡는다.
 */
@TestPropertySource(properties = "recommendation.reason-deadline=300ms")
class RecommendationDeadlineTest extends RecommendationTestSupport {

    private static final long DEADLINE_MS = 300;

    @MockitoSpyBean LlmClient llmClient;
    @Autowired RecommendationReasonJobs jobs;

    private final CountDownLatch release = new CountDownLatch(1);

    @AfterEach
    void finishBackground() throws Exception {
        release.countDown();
        waitUntil(() -> jobs.runningCount() == 0);
    }

    private void slowRecommend() {
        doAnswer(
                        inv -> {
                            release.await(10, TimeUnit.SECONDS);
                            return inv.callRealMethod();
                        })
                .when(llmClient)
                .complete(argThat(r -> r != null && r.stage() == LlmStage.RECOMMEND));
    }

    private ResultActions recommend(long userId) throws Exception {
        return mockMvc.perform(
                get("/api/recommendations").header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    private long recommendCalls() {
        ArgumentCaptor<LlmRequest> captor = ArgumentCaptor.forClass(LlmRequest.class);
        verify(llmClient, atLeast(0)).complete(captor.capture());
        return captor.getAllValues().stream().filter(r -> r.stage() == LlmStage.RECOMMEND).count();
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        long until = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > until) {
                throw new AssertionError("10초 안에 조건이 맞지 않음");
            }
            Thread.sleep(20);
        }
    }

    @Test
    void AC1_LLM이_마감보다_늦으면_마감_뒤_곧_RULE과_aiPending으로_답하고_늦은_결과는_저장해_다음에_AI로_준다() throws Exception {
        long me = createUser("wp4ac1", "JUNIOR");
        long p = insertConcept("P", "java", "JUNIOR");
        slowRecommend();

        long start = System.nanoTime();
        recommend(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].reasonSource").value("RULE"))
                .andExpect(jsonPath("$.aiPending").value(true));
        long elapsedMs = Duration.ofNanos(System.nanoTime() - start).toMillis();
        assertThat(elapsedMs).isBetween(DEADLINE_MS, DEADLINE_MS + 1000);

        release.countDown();
        waitUntil(
                () ->
                        count("recommendation_reasons", "user_id = ? AND concept_id = ?", me, p)
                                == 1);
        waitUntil(() -> jobs.runningCount() == 0);
        assertThat(count("recommendation_llm_calls", "user_id = ? AND succeeded = TRUE", me))
                .isEqualTo(1);

        recommend(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].reasonSource").value("AI"))
                .andExpect(jsonPath("$.aiPending").value(false));
        assertThat(recommendCalls()).isEqualTo(1);
    }

    @Test
    void AC1_마감_안에_끝나면_AI이고_aiPending은_false다() throws Exception {
        long me = createUser("wp4ac1f", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");

        recommend(me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].reasonSource").value("AI"))
                .andExpect(jsonPath("$.aiPending").value(false));
    }

    @Test
    void AC2_생성_중이면_수준을_바꿔도_새로_부르지_않고_다른_회원은_막히지_않는다() throws Exception {
        long me = createUser("wp4ac2", "JUNIOR");
        long other = createUser("wp4ac2o", "JUNIOR");
        insertConcept("P", "java", "JUNIOR");
        insertConcept("Q", "java", "SENIOR");
        slowRecommend();

        recommend(me).andExpect(jsonPath("$.aiPending").value(true));
        jdbc.update("UPDATE users SET level = 'SENIOR' WHERE id = ?", me);

        long start = System.nanoTime();
        recommend(me)
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.items[*].reasonSource")
                                .value(
                                        org.hamcrest.Matchers.everyItem(
                                                org.hamcrest.Matchers.is("RULE"))))
                .andExpect(jsonPath("$.aiPending").value(true));
        assertThat(Duration.ofNanos(System.nanoTime() - start).toMillis()).isLessThan(DEADLINE_MS);
        assertThat(recommendCalls()).isEqualTo(1);

        recommend(other).andExpect(status().isOk()).andExpect(jsonPath("$.aiPending").value(true));
        assertThat(recommendCalls()).isEqualTo(2);
    }
}
