package com.vibenote.analysis.explain;

/** 요청 시 파일 설명을 PENDING으로 둔 트랜잭션이 커밋되면 {@link FileExplainLauncher}가 작업을 시작한다 (F-28b AC3). */
public record FileExplainRequestedEvent(long fileId) {}
