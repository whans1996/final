package com.vibenote.coverletter;

import com.vibenote.analysis.flow.FlowExecutorConfig;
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
 * 요청이 커밋된 뒤 검증을 요청 시 생성 실행기({@code flowExecutor}, 면접 질문과 같음)에 넘긴다. 큐가 차면 그 검증만 FAILED·ANALYSIS_500.
 */
@Component
class CoverLetterLauncher {

    private static final Logger log = LoggerFactory.getLogger(CoverLetterLauncher.class);

    private final CoverLetterGenerator generator;
    private final CoverLetterSaveService saveService;
    private final TaskExecutor executor;

    CoverLetterLauncher(
            CoverLetterGenerator generator,
            CoverLetterSaveService saveService,
            @Qualifier(FlowExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.generator = generator;
        this.saveService = saveService;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(CoverLetterRequestedEvent event) {
        long id = event.checkId();
        try {
            executor.execute(
                    () -> {
                        try {
                            saveService.markStarted(id);
                        } catch (RuntimeException e) {
                            // 시작 시각을 못 남겨도 생성은 한다. 실패는 생성기가 기록한다 (UC-1 리뷰)
                            log.warn("작업 {} 시작 시각을 기록하지 못함", id, e);
                        }
                        generator.generate(id);
                    });
        } catch (TaskRejectedException e) {
            log.warn("요청 시 생성 실행기가 가득 차 자소서 검증 {}을 시작하지 못함", id);
            saveService.markFailed(id, ErrorCode.ANALYSIS_500);
        }
    }
}
