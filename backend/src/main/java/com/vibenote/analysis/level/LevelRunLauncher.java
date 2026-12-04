package com.vibenote.analysis.level;

import com.vibenote.common.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 요청 트랜잭션이 커밋된 뒤 수준 전환 작업을 전용 실행기에 넘긴다 (WP-6, F-28b FileExplainLauncher와 같은 패턴). 큐가 차서 거절되면 그 작업은
 * FAILED(ANALYSIS_500)이고 한도에서 빠진다 (AC11).
 */
@Component
class LevelRunLauncher {

    private static final Logger log = LoggerFactory.getLogger(LevelRunLauncher.class);

    private final LevelRunJob job;
    private final LevelRunService service;
    private final TaskExecutor executor;

    LevelRunLauncher(
            LevelRunJob job,
            LevelRunService service,
            @Qualifier(LevelExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.job = job;
        this.service = service;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(LevelRunRequestedEvent event) {
        long runId = event.runId();
        try {
            executor.execute(() -> job.run(runId));
        } catch (TaskRejectedException e) {
            log.warn("수준 전환 실행기가 가득 차 작업 {}을 시작하지 못함", runId);
            service.markFailed(runId, ErrorCode.ANALYSIS_500);
        }
    }
}
