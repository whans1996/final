package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.flow.FlowExecutorConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 커밋 뒤 선택 단원 만들기를 흐름 실행기에 넘긴다 (FR-1d AC46, 흐름 내 말로 설명과 같은 방식). */
@Component
class FlowUnitCustomLauncher {

    private static final Logger log = LoggerFactory.getLogger(FlowUnitCustomLauncher.class);

    private final FlowUnitCustomGenerator generator;
    private final FlowUnitCustomSaver saver;
    private final TaskExecutor executor;

    FlowUnitCustomLauncher(
            FlowUnitCustomGenerator generator,
            FlowUnitCustomSaver saver,
            @Qualifier(FlowExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.generator = generator;
        this.saver = saver;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(FlowUnitCustomRequestedEvent event) {
        try {
            executor.execute(
                    () -> generator.generate(event.analysisId(), event.unitId(), event.level()));
        } catch (TaskRejectedException e) {
            log.warn("흐름 실행기가 가득 차 선택 단원 {}을 시작하지 못함", event.unitId());
            saver.fail(event.unitId());
        }
    }
}
