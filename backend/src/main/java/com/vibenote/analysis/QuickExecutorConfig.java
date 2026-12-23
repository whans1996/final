package com.vibenote.analysis;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 짧은 요청 시 작업 전용 실행기 (WP-2 AC27, N5, jobs.executors.quick 기본 2·20, UC-1). 면접 답 피드백과 퀴즈 재생성은 LLM 호출
 * 한두 번으로 끝나는데, 실행 흐름·면접 질문({@code flowExecutor})이나 분석 파이프라인({@code analysisExecutor})의 긴 작업 뒤에 줄 서면
 * 몇 분씩 기다린다. 큐가 차면 거절되고 각 Launcher가 그 항목만 FAILED로 표시한다.
 */
@Configuration
public class QuickExecutorConfig {

    public static final String EXECUTOR = "quickExecutor";

    @Bean(EXECUTOR)
    ThreadPoolTaskExecutor quickExecutor(
            @Value("${jobs.executors.quick.threads:2}") int threads,
            @Value("${jobs.executors.quick.queue:20}") int queue) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(queue);
        executor.setThreadNamePrefix("quick-");
        return executor;
    }
}
