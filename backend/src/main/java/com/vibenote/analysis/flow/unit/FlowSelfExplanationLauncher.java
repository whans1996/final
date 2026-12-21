package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.QuickExecutorConfig;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.selfexplain.SelfExplanationSaveService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 커밋 뒤 흐름 단위 첨삭을 짧은 작업 실행기에 넘긴다 (UX-8a AC15, 파일 단위 실행기와 같은 방식). */
@Component
class FlowSelfExplanationLauncher {

    private static final Logger log = LoggerFactory.getLogger(FlowSelfExplanationLauncher.class);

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
        long id = event.explanationId();
        try {
            executor.execute(
                    () -> {
                        try {
                            saveService.markStarted(id);
                        } catch (RuntimeException e) {
                            log.warn("작업 {} 시작 시각을 기록하지 못함", id, e);
                        }
                        generator.generate(id);
                    });
        } catch (TaskRejectedException e) {
            log.warn("짧은 작업 실행기가 가득 차 흐름 설명 첨삭 {}을 시작하지 못함", id);
            saveService.markFailed(id, ErrorCode.ANALYSIS_500);
        }
    }
}
