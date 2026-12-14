package com.vibenote.analysis.concept;

import com.vibenote.analysis.flow.FlowExecutorConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 다시 뽑기 접수가 커밋된 뒤 요청 시 생성 실행기({@code flowExecutor}, 실행 흐름·면접 질문과 같음)에 넘긴다 (WP-5 AC35). 개념 추출은 입력이
 * 길고 LLM 응답을 몇 분까지 기다리므로 짧은 작업 실행기({@code quickExecutor})를 잡지 않는다 (PR③ 리뷰). 큐가 차면 FAILED.
 */
@Component
class ConceptRerunLauncher {

    private static final Logger log = LoggerFactory.getLogger(ConceptRerunLauncher.class);

    private final ConceptRerunJob job;
    private final ConceptRerunService service;
    private final TaskExecutor executor;

    ConceptRerunLauncher(
            ConceptRerunJob job,
            ConceptRerunService service,
            @Qualifier(FlowExecutorConfig.EXECUTOR) TaskExecutor executor) {
        this.job = job;
        this.service = service;
        this.executor = executor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void launch(ConceptRerunRequestedEvent event) {
        long id = event.analysisId();
        try {
            executor.execute(
                    () -> {
                        try {
                            service.markStarted(id);
                        } catch (RuntimeException e) {
                            // 시작 시각을 못 남겨도 생성은 한다. 실패는 생성기가 기록한다 (UC-1 리뷰)
                            log.warn("작업 {} 시작 시각을 기록하지 못함", id, e);
                        }
                        job.run(id);
                    });
        } catch (TaskRejectedException e) {
            log.warn("요청 시 생성 실행기가 가득 차 분석 {} 개념 다시 뽑기를 시작하지 못함", id);
            service.markFailed(id);
        }
    }
}
