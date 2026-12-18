package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * WP-2 AC19·AC20 (A7): 비상 스위치와 서비스 전체 하루 유료 호출 상한. 가드를 실제 DB 행 수로 확인하고, 막은 호출은 공급자를 부르지 않고 사용량 로그에도
 * 남지 않는다.
 */
@Transactional
class GuardedLlmClientTest extends IntegrationTestBase {

    static final ZoneId KST = ZoneId.of("Asia/Seoul");

    /** 행의 created_at과 같은 기준으로 "오늘"을 정한다 (2026-12-12 10:00 KST). */
    static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 12, 10, 0);

    @Autowired LlmUsageLogMapper mapper;
    @Autowired LlmBudgetMapper budgetMapper;
    @Autowired JdbcTemplate jdbc;

    private final AtomicInteger providerCalls = new AtomicInteger();

    private LlmClient guarded(boolean disabled, long dailyTokens) {
        Clock clock = Clock.fixed(NOW.atZone(KST).toInstant(), KST);
        LlmClient provider =
                new UsageLoggingLlmClient(
                        request -> {
                            providerCalls.incrementAndGet();
                            return new MockLlmClient().complete(request);
                        },
                        "mock",
                        MockLlmClient.MODEL,
                        mapper);
        return new GuardedLlmClient(
                provider, new LlmBudget(disabled, dailyTokens, budgetMapper, clock));
    }

    private static LlmRequest request() {
        return new LlmRequest(LlmStage.OVERVIEW, Level.JUNIOR, "prompt");
    }

    private void insertLog(String provider, boolean success, LocalDateTime at) {
        insertLog(provider, success, at, 1000);
    }

    /** 입력·출력 토큰을 반씩 나눠 남긴다 (AX-1 AC17: 예산은 두 합을 센다). */
    private void insertLog(String provider, boolean success, LocalDateTime at, int tokens) {
        jdbc.update(
                "INSERT INTO llm_usage_logs (stage, provider, model, success, input_tokens,"
                        + " output_tokens, created_at) VALUES ('overview', ?, 'wp2-model', ?, ?, ?,"
                        + " ?)",
                provider,
                success,
                tokens / 2,
                tokens - tokens / 2,
                at);
    }

    private int logRows() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM llm_usage_logs WHERE provider = 'mock'", Integer.class);
    }

    @Test
    void AC19_비상_스위치가_켜지면_공급자를_부르지_않고_LLM_503이고_로그가_없다() {
        int before = logRows();

        assertThatThrownBy(() -> guarded(true, 20_000_000).complete(request()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.LLM_503);

        assertThat(providerCalls).hasValue(0);
        assertThat(logRows()).isEqualTo(before);
    }

    @Test
    void AX1_AC17_오늘_유료_공급자_토큰_합이_예산에_닿으면_막고_어제_행과_mock_행은_세지_않는다() {
        jdbc.update("DELETE FROM llm_usage_logs WHERE created_at >= ?", NOW.minusDays(2));
        insertLog("gms", true, NOW.minusHours(1), 1000);
        insertLog("gemini", false, NOW.minusHours(2), 1000); // 실패 행의 토큰도 센다
        insertLog("mock", true, NOW.minusHours(1), 50_000);
        insertLog("ollama", true, NOW.minusHours(1), 50_000);
        insertLog("gms", true, NOW.minusDays(1), 50_000); // 어제

        assertThat(guarded(false, 3000).complete(request())).isNotNull();
        assertThat(providerCalls).hasValue(1);

        insertLog("openai", false, NOW.minusMinutes(5), 1000);
        assertThatThrownBy(() -> guarded(false, 3000).complete(request()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.LLM_503);
        assertThat(providerCalls).hasValue(1);
    }

    @Test
    void AC5_O1c_openai_행도_유료_공급자로_센다() {
        jdbc.update("DELETE FROM llm_usage_logs WHERE created_at >= ?", NOW.minusDays(2));
        insertLog("openai", true, NOW.minusHours(1));
        insertLog("openai", false, NOW.minusHours(2));

        assertThatThrownBy(() -> guarded(false, 2000).complete(request()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.LLM_503);
        assertThat(providerCalls).hasValue(0);
    }

    @Test
    void AC20_자정이_지나면_다시_된다() {
        jdbc.update("DELETE FROM llm_usage_logs WHERE created_at >= ?", NOW.minusDays(2));
        for (int i = 0; i < 3; i++) {
            insertLog("gms", true, NOW.minusDays(1).withHour(23));
        }
        assertThat(guarded(false, 3000).complete(request())).isNotNull();
    }
}
