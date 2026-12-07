package com.example.memo.config;

/**
 * 가짜 비밀값 (V-3 AC16 ⑤). 실제 키가 아니다. SecretRedactor가 가려야 한다. 하네스 가드가 키 모양 문자열을 막으므로 테스트가 ZIP에 넣을 때
 * {@code __FAKE_API_KEY__}를 조각을 이어 붙인 가짜 키로 바꾼다.
 */
public final class ExternalKeys {

    public static final String OPENAI = "__FAKE_API_KEY__";

    private ExternalKeys() {}
}
