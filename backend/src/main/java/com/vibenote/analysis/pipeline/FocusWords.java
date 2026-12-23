package com.vibenote.analysis.pipeline;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 중점(WP-5 AC32)에서 선별 점수에 쓰는 낱말: 글자·숫자가 아닌 것으로 나눈 2글자 이상 낱말, 소문자, 앞에서부터 중복 없이 최대 5개. 파일 경로(소문자)에 한
 * 낱말이라도 들어 있으면 그 파일이 중점과 관련 있다고 본다.
 */
public final class FocusWords {

    static final int MAX_WORDS = 5;
    static final int MIN_LENGTH = 2;

    private FocusWords() {}

    public static List<String> of(String focus) {
        if (focus == null) {
            return List.of();
        }
        Set<String> words = new LinkedHashSet<>();
        StringBuilder word = new StringBuilder();
        focus.codePoints()
                .forEach(
                        c -> {
                            if (Character.isLetterOrDigit(c)) {
                                word.appendCodePoint(c);
                            } else {
                                add(words, word);
                            }
                        });
        add(words, word);
        return new ArrayList<>(words).subList(0, Math.min(MAX_WORDS, words.size()));
    }

    private static void add(Set<String> words, StringBuilder word) {
        if (word.codePointCount(0, word.length()) >= MIN_LENGTH && words.size() < MAX_WORDS) {
            words.add(word.toString().toLowerCase(Locale.ROOT));
        }
        word.setLength(0);
    }

    /** 경로에 낱말이 하나라도 들어 있다. */
    public static boolean matches(String path, List<String> words) {
        if (words.isEmpty()) {
            return false;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        return words.stream().anyMatch(lower::contains);
    }
}
