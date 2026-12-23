package com.vibenote.common.async;

import java.util.function.LongConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;

/**
 * 커밋된 작업을 실행기에 넘기는 공통 순서: 시작 시각 기록 → 실행, 대기열이 가득 차면 {@code onRejected}. 작업마다 다른 것(이벤트 타입·실행기·생성기)은
 * 각 Launcher에 남긴다.
 */
public final class JobSubmitter {

    private static final Logger log = LoggerFactory.getLogger(JobSubmitter.class);

    private JobSubmitter() {}

    /**
     * @param name 로그에 적을 작업 이름
     * @param markStarted 시작 시각 기록 (멈춘 작업 감시가 이 시각부터 잰다). 실패해도 작업은 한다
     * @param onRejected 대기열이 가득 차 시작하지 못했을 때
     */
    public static void submit(
            TaskExecutor executor,
            String name,
            long id,
            LongConsumer markStarted,
            LongConsumer work,
            LongConsumer onRejected) {
        try {
            executor.execute(
                    () -> {
                        try {
                            markStarted.accept(id);
                        } catch (RuntimeException e) {
                            // 시작 시각을 못 남겨도 실행은 한다. 실패는 생성기가 기록한다 (UC-1 리뷰)
                            log.warn("{} {} 시작 시각을 기록하지 못함", name, id, e);
                        }
                        work.accept(id);
                    });
        } catch (TaskRejectedException e) {
            log.warn("실행기가 가득 차 {} {}을 시작하지 못함", name, id);
            onRejected.accept(id);
        }
    }
}
