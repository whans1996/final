package com.vibenote.concept.check;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 확인 문항 보기 글에서 카드 이름을 가린다 (WP-13a AC12). 가릴 말은 이름 전체와, 이름을 공백·{@code ·}·{@code /}·괄호·쉼표로 나눈 2자 이상
 * 조각이고 영문은 대소문자를 무시한다. 긴 말부터 가려 조각이 전체 이름을 쪼개지 않게 한다.
 */
final class ConceptCheckMasker {

    static final String MASK = "○○";
    private static final Pattern SEPARATORS = Pattern.compile("[\\s·/(),]+");

    private ConceptCheckMasker() {}

    static String mask(String text, String... names) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        List<String> words = new ArrayList<>(terms(names));
        if (words.isEmpty()) {
            return text;
        }
        words.sort(Comparator.comparingInt(String::length).reversed());
        StringBuilder alternation = new StringBuilder();
        for (String word : words) {
            if (!alternation.isEmpty()) alternation.append('|');
            alternation.append(Pattern.quote(word));
        }
        Pattern pattern =
                Pattern.compile(
                        alternation.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        return pattern.matcher(text).replaceAll(Matcher.quoteReplacement(MASK));
    }

    static Set<String> terms(String... names) {
        Set<String> terms = new LinkedHashSet<>();
        for (String name : names) {
            if (name == null || name.isBlank()) continue;
            String whole = name.strip();
            terms.add(whole);
            for (String piece : SEPARATORS.split(whole)) {
                if (piece.length() >= 2) {
                    terms.add(piece);
                }
            }
        }
        return terms;
    }
}
