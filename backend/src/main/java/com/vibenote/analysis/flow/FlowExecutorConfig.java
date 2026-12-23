package com.vibenote.analysis.flow;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 실행 흐름 전용 실행기 (스레드·대기열은 jobs.executors.flow, 기본 4·100, UC-1 S6). 흐름 1개가 LLM 호출(최대 180초 × 형식 재시도
 * 1회)로 스레드를 최대 360초 잡으므로 분석 파이프라인({@code analysisExecutor})과 나눠 흐름 요청이 몰려도 분석이 대기하지 않게 한다 (#24). 큐가
 * 차면 거절되고 {@link FlowLauncher}가 그 흐름을 FAILED로 표시한다.
 */
@Configuration
public class FlowExecutorConfig {

    public static final String EXECUTOR = "flowExecutor";

    @Bean(EXECUTOR)
    ThreadPoolTaskExecutor flowExecutor(
            @Value("${jobs.executors.flow.threads:4}") int threads,
            @Value("${jobs.executors.flow.queue:100}") int queue) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(queue);
        executor.setThreadNamePrefix("flow-");
        return executor;
    }
}
