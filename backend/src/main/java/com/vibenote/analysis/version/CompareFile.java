package com.vibenote.analysis.version;

/** 고른 기준과 비교할 때 읽는 파일 (원문 없이 해시만, WP-11 AC16). */
public record CompareFile(
        long id, String path, String contentHash, boolean selected, String role) {}
