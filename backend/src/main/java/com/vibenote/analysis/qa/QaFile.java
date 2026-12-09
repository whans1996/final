package com.vibenote.analysis.qa;

/** 코드 Q&A가 읽는 분석 파일 한 개 (원문 포함, 이미 비밀값을 가린 {@code file_blobs}). */
public record QaFile(long id, String path, boolean selected, String content) {}
