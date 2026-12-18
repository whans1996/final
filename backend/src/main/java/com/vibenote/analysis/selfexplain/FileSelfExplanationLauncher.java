package com.vibenote.analysis.selfexplain;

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

/** 커밋 뒤 파일 단위 첨삭을 짧은 작업 실행기에 넘긴다 (AX-1 AC35, 카드 단위 실행기와 같은 방식). */
@Component
class FileSelfExplanationLauncher {

    private static final Logger log = LoggerFactory.getLogger(FileSelfExplanationLauncher.class);

    private final FileSelfExplanationGenerator generator;
    private final SelfExplanationSaveService saveService;
    private final TaskExecutor executor;

    FileSelfExplanationLauncher(
            FileSelfExplanationGenerator generator,
            SelfExplanationSaveService saveService,
            @Qualifier(QuickExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.generator = generator;
        this.saveService = saveService;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(FileSelfExplanationRequestedEvent event) {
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
            log.warn("짧은 작업 실행기가 가득 차 파일 설명 첨삭 {}을 시작하지 못함", id);
            saveService.markFailed(id, ErrorCode.ANALYSIS_500);
        }
    }
}
