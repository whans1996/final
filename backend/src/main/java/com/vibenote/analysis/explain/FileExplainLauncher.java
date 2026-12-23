package com.vibenote.analysis.explain;

import com.vibenote.common.async.JobSubmitter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 요청 트랜잭션이 커밋된 뒤 파일 설명 작업을 전용 실행기에 넘긴다 (F-28b, FlowLauncher와 같은 패턴). 큐가 차서 거절되면 그 파일만 FAILED (AC5).
 */
@Component
class FileExplainLauncher {

    private final FileExplainJob job;
    private final FileExplainRequestService requestService;
    private final TaskExecutor executor;

    FileExplainLauncher(
            FileExplainJob job,
            FileExplainRequestService requestService,
            @Qualifier(FileExplainExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.job = job;
        this.requestService = requestService;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(FileExplainRequestedEvent event) {
        JobSubmitter.submit(
                executor,
                "파일 설명",
                event.fileId(),
                requestService::markStarted,
                job::run,
                requestService::markFailed);
    }
}
