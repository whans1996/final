package com.vibenote.common.async;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.TaskRejectedException;

/** 강사 리뷰 24번: Launcher 11개가 함께 쓰는 작업 넘기기 순서. */
class JobSubmitterTest {

    private final List<String> calls = new ArrayList<>();

    @Test
    void 시작_시각을_남긴_뒤_작업을_한다() {
        JobSubmitter.submit(
                new SyncTaskExecutor(),
                "작업",
                7,
                id -> calls.add("started " + id),
                id -> calls.add("work " + id),
                id -> calls.add("rejected " + id));

        assertThat(calls).containsExactly("started 7", "work 7");
    }

    @Test
    void 시작_시각을_남기지_못해도_작업은_한다() {
        JobSubmitter.submit(
                new SyncTaskExecutor(),
                "작업",
                7,
                id -> {
                    throw new IllegalStateException("db");
                },
                id -> calls.add("work " + id),
                id -> calls.add("rejected " + id));

        assertThat(calls).containsExactly("work 7");
    }

    @Test
    void 대기열이_가득_차면_실패로_기록하고_작업하지_않는다() {
        JobSubmitter.submit(
                task -> {
                    throw new TaskRejectedException("full");
                },
                "작업",
                7,
                id -> calls.add("started " + id),
                id -> calls.add("work " + id),
                id -> calls.add("rejected " + id));

        assertThat(calls).containsExactly("rejected 7");
    }
}
