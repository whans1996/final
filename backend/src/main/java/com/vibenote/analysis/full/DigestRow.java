package com.vibenote.analysis.full;

/** file_digests 행. JSON 열은 문자열 그대로 둔다 ({@link FullRunJson}이 바꾼다). */
public record DigestRow(
        String contentHash,
        String promptVersion,
        String model,
        String kind,
        String role,
        String summary,
        String tags,
        String symbols,
        String evidence,
        String extra,
        boolean grounded,
        int inputTokens,
        int outputTokens) {}
