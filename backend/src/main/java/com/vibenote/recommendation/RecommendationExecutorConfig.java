package com.vibenote.recommendation;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 추천 이유 생성 전용 실행기 (WP-4 AC1, core 2·max 2·queue 20). 꽉 차면 그 요청은 LLM 없이 규칙 이유로 답한다 ({@link
 * RecommendationReasonJobs}).
 */
@Configuration
class RecommendationExecutorConfig {

    static final String EXECUTOR = "recommendationExecutor";

    @Bean(EXECUTOR)
    ThreadPoolTaskExecutor recommendationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(20);
        executor.setThreadNamePrefix("recommend-");
        return executor;
    }
}
