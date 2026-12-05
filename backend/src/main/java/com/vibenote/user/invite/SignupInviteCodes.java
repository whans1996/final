package com.vibenote.user.invite;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;

/**
 * 가입 초대 코드 형식 (docs/specs/WP-3-account-notice.md AC1·AC6). 헷갈리는 0·O·1·I·L을 뺀 대문자·숫자 31자에서 12자를 뽑고
 * 4자마다 {@code -}로 나눠 보인다. DB에는 정규화(대문자, {@code -}·공백 제거)한 12자의 SHA-256 hex만 둔다. {@code
 * deploy/admin.sh invite}도 같은 글자·정규화·해시를 쓴다.
 */
public final class SignupInviteCodes {

    static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    static final int LENGTH = 12;

    private static final SecureRandom RANDOM = new SecureRandom();

    private SignupInviteCodes() {}

    /** 새 원문 코드 ({@code XXXX-XXXX-XXXX}). */
    public static String generate() {
        StringBuilder code = new StringBuilder(LENGTH + 2);
        for (int i = 0; i < LENGTH; i++) {
            if (i > 0 && i % 4 == 0) {
                code.append('-');
            }
            code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }

    /** 대소문자·{@code -}·공백을 무시한 형태. null은 빈 문자열. */
    public static String normalize(String code) {
        if (code == null) {
            return "";
        }
        // "\\s"로 써야 정규식 공백 클래스다. Java 15+의 "\s"는 공백 한 글자라 탭·줄바꿈을 지우지 않는다 (리뷰)
        return code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    /** 정규화한 코드의 SHA-256 hex. */
    public static String hash(String code) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(normalize(code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256을 쓸 수 없습니다.", e);
        }
    }
}
