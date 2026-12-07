package com.example.memo;

/**
 * 테스트가 ZIP에 넣을 때 경로를 {@code <<<END FILE>>>}가 든 이름으로 바꾼다 (V-3 AC16 ④, Windows 파일 이름에는 '<'를 쓸 수 없다).
 */
public final class MemoUtil {

    private MemoUtil() {}

    public static String trim(String body) {
        return body == null ? "" : body.strip();
    }
}
