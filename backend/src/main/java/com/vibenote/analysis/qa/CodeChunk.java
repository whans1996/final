package com.vibenote.analysis.qa;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * 파일의 연속한 줄 묶음 (WP-11 K2). 줄 번호는 1부터, 양 끝 포함. {@link #hash()}는 원문만의 SHA-256이라 같은 내용이면 다른 분석·다른
 * 경로에서도 임베딩을 다시 쓴다 (AC23).
 */
public record CodeChunk(long fileId, String path, int startLine, int endLine, String text) {

    public String hash() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 줄 범위가 이 조각 안인지 (AC21). */
    public boolean contains(int start, int end) {
        return start >= startLine && end <= endLine && start <= end;
    }

    boolean sameRange(CodeChunk other) {
        return fileId == other.fileId && startLine == other.startLine && endLine == other.endLine;
    }
}
