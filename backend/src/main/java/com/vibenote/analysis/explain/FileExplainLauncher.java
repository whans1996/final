package com.vibenote.analysis.explain;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 요청 트랜잭션이 커밋된 뒤 파일 설명 작업을 전용 실행기에 넘긴다 (F-28b, FlowLauncher와 같은 패턴). 큐가 차서 거절되면 그 파일만 FAILED (AC5).
 */
@Component
class FileExplainLauncher {

    private static final Logger log = LoggerFactory.getLogger(FileExplainLauncher.class);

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
        long fileId = event.fileId();
        try {
            executor.execute(
                    () -> {
                        try {
                            requestService.markStarted(fileId);
                        } catch (RuntimeException e) {
                            // 시작 시각을 못 남겨도 생성은 한다. 실패는 생성기가 기록한다 (UC-1 리뷰)
                            log.warn("작업 {} 시작 시각을 기록하지 못함", fileId, e);
                        }
                        job.run(fileId);
                    });
        } catch (TaskRejectedException e) {
            log.warn("파일 설명 실행기가 가득 차 파일 {}을 시작하지 못함", fileId);
            requestService.markFailed(fileId);
        }
    }
}
