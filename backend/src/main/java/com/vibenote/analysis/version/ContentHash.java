package com.vibenote.analysis.version;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * 파일 원문의 SHA-256 소문자 hex (P-1b AC2·AC7). {@code analysis_files.content_hash}는 DB 생성 열 {@code
 * SHA2(content, 256)}이고, utf8mb4 원문의 바이트로 계산하므로 이 값과 같다.
 */
public final class ContentHash {

    private ContentHash() {}

    public static String sha256Hex(String content) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256을 쓸 수 없습니다.", e);
        }
    }
}
