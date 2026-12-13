package com.vibenote.analysis;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 분석 전용 실행기 (스레드·대기열은 jobs.executors.analysis, 기본 3·100, UC-1 S6). 큐가 차면 거절되고
 * AnalysisPipelineLauncher가 FAILED로 표시한다.
 */
@Configuration
public class AnalysisExecutorConfig {

    public static final String EXECUTOR = "analysisExecutor";

    @Bean(EXECUTOR)
    ThreadPoolTaskExecutor analysisExecutor(
            @Value("${jobs.executors.analysis.threads:3}") int threads,
            @Value("${jobs.executors.analysis.queue:100}") int queue) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(queue);
        executor.setThreadNamePrefix("analysis-");
        return executor;
    }
}
