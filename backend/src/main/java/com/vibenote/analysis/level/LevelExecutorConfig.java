package com.vibenote.analysis.level;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 수준 전환 전용 실행기 (core 2, max 2, queue 10, WP-6). 작업 하나가 개요·파일 묶음·흐름마다 LLM을 여러 번 부르므로 분석·흐름·파일 설명
 * 실행기와 나눈다. 큐가 차면 거절되고 {@link LevelRunLauncher}가 그 작업을 FAILED로 표시한다 (AC11).
 */
@Configuration
public class LevelExecutorConfig {

    public static final String EXECUTOR = "levelRunExecutor";

    @Bean(EXECUTOR)
    ThreadPoolTaskExecutor levelRunExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(10);
        executor.setThreadNamePrefix("level-run-");
        return executor;
    }
}
