package com.vibenote.seedsource;

import com.vibenote.seedsource.PageExtractor.Page;
import com.vibenote.seedsource.SentenceSplitter.Sentence;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 판정에 보낼 단락을 고른다 (K-3b AC4). 합계가 상한 이하면 전부, 넘으면 첫 단락과 조각 절을 먼저 넣고 나머지는 카드 문장과 겹치는 단어 수가 많은 순으로 상한까지
 * 채운다(겹침이 0인 단락은 넣지 않는다). 고른 단락은 원래 순서로 1부터 번호를 붙인다.
 */
final class PassageSelector {

    static final int DEFAULT_LIMIT = 12_000;

    /**
     * @param no 프롬프트·판정 결과에 쓰는 단락 번호 (1부터)
     * @param index 페이지 단락 번호 (0부터)
     */
    record Passage(int no, int index, String text) {}

    private static final Pattern WORD = Pattern.compile("[A-Za-z][A-Za-z0-9_]+");
    private static final Pattern HANGUL = Pattern.compile("[가-힣]+");

    private PassageSelector() {}

    static List<Passage> select(Page page, List<Sentence> sentences, int limit) {
        List<String> paragraphs = page.paragraphs();
        int total = paragraphs.stream().mapToInt(String::length).sum();
        TreeSet<Integer> chosen = new TreeSet<>();
        if (total <= limit) {
            for (int i = 0; i < paragraphs.size(); i++) chosen.add(i);
            return number(paragraphs, chosen);
        }

        int used = 0;
        LinkedHashSet<Integer> first = new LinkedHashSet<>();
        if (!paragraphs.isEmpty()) first.add(0);
        first.addAll(page.fragment());
        for (int i : first) {
            int len = paragraphs.get(i).length();
            if (used + len <= limit) {
                chosen.add(i);
                used += len;
            }
        }

        Set<String> cardTokens = new HashSet<>();
        sentences.forEach(s -> cardTokens.addAll(tokens(s.text())));
        List<int[]> scored = new ArrayList<>();
        for (int i = 0; i < paragraphs.size(); i++) {
            if (chosen.contains(i) || first.contains(i)) continue;
            Set<String> t = tokens(paragraphs.get(i));
            t.retainAll(cardTokens);
            if (!t.isEmpty()) scored.add(new int[] {i, t.size()});
        }
        scored.sort(Comparator.<int[]>comparingInt(s -> -s[1]).thenComparingInt(s -> s[0]));
        for (int[] s : scored) {
            int len = paragraphs.get(s[0]).length();
            if (used + len <= limit) {
                chosen.add(s[0]);
                used += len;
            }
        }
        return number(paragraphs, chosen);
    }

    private static List<Passage> number(List<String> paragraphs, TreeSet<Integer> chosen) {
        List<Passage> out = new ArrayList<>();
        for (int i : chosen) out.add(new Passage(out.size() + 1, i, paragraphs.get(i)));
        return out;
    }

    /** 영문·식별자는 소문자 단어, 한글은 2글자 조각 */
    static Set<String> tokens(String text) {
        Set<String> out = new HashSet<>();
        Matcher w = WORD.matcher(text);
        while (w.find()) out.add(w.group().toLowerCase(Locale.ROOT));
        Matcher h = HANGUL.matcher(text);
        while (h.find()) {
            String run = h.group();
            for (int i = 0; i + 2 <= run.length(); i++) out.add(run.substring(i, i + 2));
        }
        return out;
    }
}
