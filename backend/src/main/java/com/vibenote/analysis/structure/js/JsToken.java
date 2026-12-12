package com.vibenote.analysis.structure.js;

import java.util.List;

/**
 * JS 토큰 하나 (F-21a AC5). 주석은 토큰이 아니다.
 *
 * @param text 원문
 * @param value STRING이면 이스케이프를 푼 값, 그 밖에는 원문
 * @param line 원본 파일 줄 번호 (1부터, .vue도 파일 기준). 여러 줄 토큰이면 시작 줄
 * @param start 원본에서 시작 위치 (포함)
 * @param end 원본에서 끝 위치 (제외)
 * @param quasis TEMPLATE의 고정 문자열 조각 (표현식 수 + 1개)
 * @param parts TEMPLATE의 {@code ${}} 안 토큰들
 * @param endLine 토큰이 끝나는 줄. 템플릿·줄 이음 문자열처럼 여러 줄에 걸치면 line보다 크다 (WP-5 AC21, #121). 두 토큰 사이에 줄바꿈이
 *     있는지는 앞 토큰의 endLine과 뒤 토큰의 line으로 본다
 */
public record JsToken(
        Kind kind,
        String text,
        String value,
        int line,
        int start,
        int end,
        List<String> quasis,
        List<List<JsToken>> parts,
        int endLine) {

    /** 한 줄 토큰. */
    public JsToken(
            Kind kind,
            String text,
            String value,
            int line,
            int start,
            int end,
            List<String> quasis,
            List<List<JsToken>> parts) {
        this(kind, text, value, line, start, end, quasis, parts, line);
    }

    public enum Kind {
        IDENT,
        NUMBER,
        STRING,
        TEMPLATE,
        REGEX,
        PUNCT
    }

    public boolean is(String punctOrWord) {
        return (kind == Kind.PUNCT || kind == Kind.IDENT) && text.equals(punctOrWord);
    }
}
