package com.vibenote.analysis.level;

/** 수준 전환 작업을 PENDING으로 둔 트랜잭션이 커밋되면 {@link LevelRunLauncher}가 작업을 시작한다 (WP-6 AC2). */
public record LevelRunRequestedEvent(long runId) {}
