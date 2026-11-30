package com.vibenote.analysis.version;

/** 비교에 쓰는 analysis_files 행의 일부 (원문 없이 경로·해시만). */
public record FileHash(long id, String path, String contentHash) {}
