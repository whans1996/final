package com.vibenote.analysis.share;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * 비밀 링크 토큰 (WP-1 AC16·AC18, R3). 원문은 32바이트 {@link SecureRandom}을 패딩 없는 base64url(43자)로 만들어 만들 때
 * 응답에만 주고, DB에는 SHA-256 hex(64자)만 저장한다.
 */
public final class ShareTokens {

    /** 비밀 링크 토큰을 싣는 요청 헤더. 토큰이 URL·쿼리에 들어가지 않게 헤더로만 받는다 (R3). */
    public static final String HEADER = "X-Share-Token";

    private static final int BYTES = 32;
    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");
    private static final SecureRandom RANDOM = new SecureRandom();

    private ShareTokens() {}

    /** 새 원문 토큰 (43자 base64url). */
    public static String generate() {
        byte[] bytes = new byte[BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** 원문 토큰의 SHA-256 hex. 형식(43자 base64url)이 아니거나 비었으면 null (아무 링크와도 맞지 않는다). */
    public static String hashOrNull(String token) {
        if (token == null || !FORMAT.matcher(token).matches()) {
            return null;
        }
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256을 쓸 수 없습니다", e);
        }
    }
}
