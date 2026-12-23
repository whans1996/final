package com.vibenote.analysis.explain;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 요청 시 파일 설명 전용 실행기 (jobs.executors.file-explain, 기본 2·20, F-28b·UC-1). 파일 하나가 LLM 호출(최대 180초 × 형식
 * 재시도 1회)로 스레드를 잡으므로 분석·흐름 실행기와 나눈다. 큐가 차면 거절되고 {@link FileExplainLauncher}가 그 파일을 FAILED로 표시한다
 * (AC5).
 */
@Configuration
public class FileExplainExecutorConfig {

    public static final String EXECUTOR = "fileExplainExecutor";

    @Bean(EXECUTOR)
    ThreadPoolTaskExecutor fileExplainExecutor(
            @Value("${jobs.executors.file-explain.threads:2}") int threads,
            @Value("${jobs.executors.file-explain.queue:20}") int queue) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(queue);
        executor.setThreadNamePrefix("file-explain-");
        return executor;
    }
}
