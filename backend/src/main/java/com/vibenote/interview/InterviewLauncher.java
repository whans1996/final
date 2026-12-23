package com.vibenote.interview;

import com.vibenote.analysis.flow.FlowExecutorConfig;
import com.vibenote.common.async.JobSubmitter;
import com.vibenote.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 요청 트랜잭션이 커밋된 뒤 면접 질문 생성을 요청 시 생성 실행기({@code flowExecutor}, F-07과 같이 씀)에 넘긴다. 큐가 차서 거절되면 그 면접만
 * FAILED·ANALYSIS_500 (AC10).
 */
@Component
class InterviewLauncher {

    private final InterviewGenerator generator;
    private final InterviewSaveService saveService;
    private final TaskExecutor executor;

    InterviewLauncher(
            InterviewGenerator generator,
            InterviewSaveService saveService,
            @Qualifier(FlowExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.generator = generator;
        this.saveService = saveService;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(InterviewRequestedEvent event) {
        JobSubmitter.submit(
                executor,
                "면접 질문",
                event.interviewId(),
                saveService::markStarted,
                generator::generate,
                id -> saveService.markFailed(id, ErrorCode.ANALYSIS_500));
    }
}
