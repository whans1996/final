package com.vibenote.analysis.full;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI가 쓴 요약 속 이름이 코드에 실제로 있는지 본다 (AX-1 AC10·AC11·AC14·AC23). 이름은 {@code symbols}와 본문의 백틱 조각(예:
 * {@code `TodoService.create()`} → {@code TodoService}, {@code create})에서 모은다. 경로·숫자·기호뿐인 조각은 이름이
 * 아니라 보지 않는다.
 */
public final class GroundingChecker {

    private static final Pattern BACKTICK = Pattern.compile("`([^`\\n]{1,120})`");
    private static final Pattern IDENT = Pattern.compile("[A-Za-z_$][\\w$]*");

    private GroundingChecker() {}

    /** 요약 글들과 symbols에서 검사할 이름을 모은다 (순서 유지, 중복 없음). */
    public static Set<String> names(Collection<String> symbols, String... texts) {
        Set<String> names = new LinkedHashSet<>();
        if (symbols != null) {
            for (String s : symbols) {
                names.addAll(identifiers(s));
            }
        }
        for (String text : texts) {
            if (text == null) {
                continue;
            }
            Matcher m = BACKTICK.matcher(text);
            while (m.find()) {
                names.addAll(identifiers(m.group(1)));
            }
        }
        return names;
    }

    /** 조각에서 이름을 뽑는다. 경로(/)·URL·공백 문장은 건너뛰고, {@code @Valid}·{@code a.b()}처럼 점·괄호로 이은 이름은 나눠 센다. */
    static List<String> identifiers(String piece) {
        if (piece == null) {
            return List.of();
        }
        String p = piece.trim();
        if (p.isEmpty() || p.contains("/") || p.contains(" ") || p.contains("=")) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        Matcher m = IDENT.matcher(p);
        while (m.find()) {
            String id = m.group();
            if (id.length() >= 2) {
                out.add(id);
            }
        }
        return out;
    }

    /** {@code name}이 {@code content}에 낱말로 있는가 (앞뒤가 이름 글자가 아님). */
    public static boolean occurs(String name, String content) {
        if (content == null || name == null || name.isEmpty()) {
            return false;
        }
        int from = 0;
        while (true) {
            int i = content.indexOf(name, from);
            if (i < 0) {
                return false;
            }
            int end = i + name.length();
            boolean leftOk = i == 0 || !isIdentPart(content.charAt(i - 1));
            boolean rightOk = end == content.length() || !isIdentPart(content.charAt(end));
            if (leftOk && rightOk) {
                return true;
            }
            from = i + 1;
        }
    }

    private static boolean isIdentPart(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '$';
    }

    /**
     * 코드에서 찾지 못한 이름. {@code content}(그 파일 또는 모듈 파일들)에 없고 {@code known}(인덱스의 파일 이름·선언 이름)에도 없으면 빠진
     * 것이다.
     */
    public static List<String> missing(Set<String> names, String content, Set<String> known) {
        List<String> out = new ArrayList<>();
        for (String name : names) {
            if (!occurs(name, content) && (known == null || !known.contains(name))) {
                out.add(name);
            }
        }
        return out;
    }

    /**
     * 근거 줄 범위가 실존하는가 (AC11): 1 ≤ start ≤ end ≤ 줄 수이고, symbol이 있으면 그 범위 줄 안에 낱말로 있어야 한다.
     *
     * @param lines 원문 줄 (0부터)
     */
    public static boolean validEvidence(
            List<String> lines, Integer start, Integer end, String symbol) {
        if (start == null || end == null || start < 1 || end < start || end > lines.size()) {
            return false;
        }
        if (symbol == null || symbol.isBlank()) {
            return true;
        }
        for (int i = start - 1; i < end; i++) {
            if (occurs(symbol.trim(), lines.get(i))) {
                return true;
            }
        }
        return false;
    }
}
