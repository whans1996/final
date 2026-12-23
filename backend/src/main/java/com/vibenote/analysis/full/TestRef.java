package com.vibenote.analysis.full;

/** 파일을 대상으로 삼는 테스트 파일 하나 (AX-1 AC26). verifies는 요약의 "검증하는 것" (없으면 null). */
public record TestRef(long fileId, String path, boolean selected, String verifies) {}
