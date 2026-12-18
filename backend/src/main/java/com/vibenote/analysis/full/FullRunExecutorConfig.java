package com.vibenote.analysis.full;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** 전체 파일 해설 실행기 (AX-1 AC3). 실행 하나 안의 LLM 동시 호출 수는 {@link LlmCallGate}가 따로 막는다. */
@Configuration
@EnableConfigurationProperties(FullRunProperties.class)
public class FullRunExecutorConfig {

    public static final String EXECUTOR = "fullRunExecutor";

    @Bean(EXECUTOR)
    ThreadPoolTaskExecutor fullRunExecutor(
            @Value("${jobs.executors.full-run.threads:2}") int threads,
            @Value("${jobs.executors.full-run.queue:50}") int queue) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(queue);
        executor.setThreadNamePrefix("full-run-");
        return executor;
    }
}
