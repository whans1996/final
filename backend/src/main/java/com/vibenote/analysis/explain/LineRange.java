package com.vibenote.analysis.explain;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 모델이 쓴 줄 범위({@code L12-L30}·{@code L12}). 프롬프트는 {@code L} 접두어를 요구하지만 실제 모델은 {@code 67-84}·{@code
 * L2 - L3}·{@code l4~l5}·{@code L6–L7}처럼 쓰기도 해서 받아 준다 (#558: 배포에서 근거가 모두 버려져 면접 질문 만들기가 실패했다).
 * 저장·표시는 {@link #toString()}의 {@code L시작-L끝} 꼴로 맞춘다.
 *
 * @param start 1부터
 * @param end start 이상
 */
public record LineRange(int start, int end) {

    private static final Pattern RANGE =
            Pattern.compile(
                    "^[Ll]?\\s*(\\d{1,9})\\s*(?:[-~\\u2010-\\u2015\\u2212]\\s*[Ll]?\\s*(\\d{1,9}))?$");

    /** 형식이 틀리거나 시작이 0 이하·끝보다 크면 null. */
    public static LineRange parse(String text) {
        if (text == null) {
            return null;
        }
        Matcher m = RANGE.matcher(text.strip());
        if (!m.matches()) {
            return null;
        }
        int start = Integer.parseInt(m.group(1));
        int end = m.group(2) == null ? start : Integer.parseInt(m.group(2));
        return start < 1 || start > end ? null : new LineRange(start, end);
    }

    /** 모델이 본 마지막 줄 {@code visible} 안인지. */
    public boolean within(int visible) {
        return end <= visible;
    }

    @Override
    public String toString() {
        return start == end ? "L" + start : "L" + start + "-L" + end;
    }
}
