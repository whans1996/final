package com.vibenote.concept.selfexplain;

import com.vibenote.analysis.QuickExecutorConfig;
import com.vibenote.common.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 요청이 커밋된 뒤 설명 피드백을 짧은 작업 실행기({@code quickExecutor})에 넘긴다. 큐가 차면 그 설명만 FAILED·ANALYSIS_500. */
@Component
class SelfExplanationLauncher {

    private static final Logger log = LoggerFactory.getLogger(SelfExplanationLauncher.class);

    private final SelfExplanationGenerator generator;
    private final SelfExplanationSaveService saveService;
    private final TaskExecutor executor;

    SelfExplanationLauncher(
            SelfExplanationGenerator generator,
            SelfExplanationSaveService saveService,
            @Qualifier(QuickExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.generator = generator;
        this.saveService = saveService;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(SelfExplanationRequestedEvent event) {
        long id = event.explanationId();
        try {
            executor.execute(
                    () -> {
                        saveService.markStarted(id);
                        generator.generate(id);
                    });
        } catch (TaskRejectedException e) {
            log.warn("짧은 작업 실행기가 가득 차 설명 피드백 {}을 시작하지 못함", id);
            saveService.markFailed(id, ErrorCode.ANALYSIS_500);
        }
    }
}
