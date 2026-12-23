package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.QuickExecutorConfig;
import com.vibenote.common.async.JobSubmitter;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.selfexplain.SelfExplanationSaveService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 커밋 뒤 흐름 단위 첨삭을 짧은 작업 실행기에 넘긴다 (UX-8a AC15, 파일 단위 실행기와 같은 방식). */
@Component
class FlowSelfExplanationLauncher {

    private final FlowSelfExplanationGenerator generator;
    private final SelfExplanationSaveService saveService;
    private final TaskExecutor executor;

    FlowSelfExplanationLauncher(
            FlowSelfExplanationGenerator generator,
            SelfExplanationSaveService saveService,
            @Qualifier(QuickExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.generator = generator;
        this.saveService = saveService;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(FlowSelfExplanationRequestedEvent event) {
        JobSubmitter.submit(
                executor,
                "흐름 설명 첨삭",
                event.explanationId(),
                saveService::markStarted,
                generator::generate,
                id -> saveService.markFailed(id, ErrorCode.ANALYSIS_500));
    }
}
