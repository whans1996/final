package com.vibenote.analysis.version;

/** 이번 버전에서 새로 생기거나 바뀐 선별 파일 하나 (P-1b AC10 면접 프롬프트). */
public record ChangedPath(String path, ChangeType change) {}
