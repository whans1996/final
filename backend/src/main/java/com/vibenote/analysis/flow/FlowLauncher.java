package com.vibenote.analysis.flow;

import com.vibenote.common.async.JobSubmitter;
import com.vibenote.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 요청 트랜잭션이 커밋된 뒤 흐름 생성을 흐름 전용 실행기({@link FlowExecutorConfig}, #24)에 흐름별로 넘긴다 (F-05a
 * AnalysisPipelineLauncher와 같은 패턴). 큐가 차서 거절되면 그 흐름만 FAILED·ANALYSIS_500 (AC11).
 */
@Component
class FlowLauncher {

    private final FlowGenerator generator;
    private final FlowService flowService;
    private final TaskExecutor executor;

    FlowLauncher(
            FlowGenerator generator,
            FlowService flowService,
            @Qualifier(FlowExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.generator = generator;
        this.flowService = flowService;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(FlowRequestedEvent event) {
        for (long flowId : event.flowIds()) {
            JobSubmitter.submit(
                    executor,
                    "실행 흐름",
                    flowId,
                    flowService::markStarted,
                    generator::generate,
                    id -> flowService.markFailed(id, ErrorCode.ANALYSIS_500));
        }
    }
}
