package com.vibenote.seedsource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 카드의 판정 대상 절을 문장으로 나눈다 (K-3b AC1). 코드 블록·제목 줄·표 구분 줄은 빼고, 줄(목록 항목·문단 줄) 단위로 나눈 뒤 {@code .?!} 뒤
 * 공백·줄 끝에서 다시 나눈다. 인라인 코드 안, 약어({@code e.g.} 등) 뒤에서는 나누지 않는다. 8자 미만 조각은 앞 문장(첫 조각이면 다음 문장)에 붙인다.
 */
final class SentenceSplitter {

    /** 판정할 한 문장. {@code no}는 카드 전체에서 1부터 */
    record Sentence(String section, int no, String text) {}

    static final int MIN_LENGTH = 8;

    private static final Pattern FENCE = Pattern.compile("^ {0,3}(`{3,}|~{3,})(.*)$");
    private static final Pattern TABLE_RULE =
            Pattern.compile("^\\s*\\|?\\s*:?-{3,}:?\\s*(\\|\\s*:?-{3,}:?\\s*)*\\|?\\s*$");
    private static final Pattern LIST_MARK = Pattern.compile("^\\s*(?:[-*+]|\\d+[.)])\\s+");
    private static final Pattern QUOTE_MARK = Pattern.compile("^\\s*(?:>\\s*)+");
    private static final Set<String> ABBREVIATIONS = Set.of("e.g", "i.e", "etc", "vs", "cf", "ex");

    private SentenceSplitter() {}

    static List<Sentence> split(SeedCard card) {
        List<Sentence> out = new ArrayList<>();
        for (String section : SeedCard.JUDGED_SECTIONS) {
            String text = card.sections().get(section);
            if (text == null || text.isBlank()) continue;
            for (String sentence : splitText(text)) {
                out.add(new Sentence(section, out.size() + 1, sentence));
            }
        }
        return out;
    }

    /** 절 하나의 Markdown을 문장 목록으로 */
    static List<String> splitText(String markdown) {
        List<String> pieces = new ArrayList<>();
        Pattern close = null;
        for (String raw : markdown.split("\n", -1)) {
            if (close != null) {
                // 닫는 줄은 여는 펜스와 같은 문자가 그 길이 이상이고 뒤에 아무것도 없다 (```java는 닫는 줄이 아니다)
                if (close.matcher(raw).matches()) close = null;
                continue;
            }
            Matcher f = FENCE.matcher(raw);
            // 백틱 펜스의 info에는 백틱이 올 수 없다 (CommonMark, card.mjs와 같은 규칙)
            if (f.matches() && !(f.group(1).charAt(0) == '`' && f.group(2).contains("`"))) {
                String fence = f.group(1);
                close =
                        Pattern.compile(
                                "^ {0,3}"
                                        + Pattern.quote(fence.substring(0, 1))
                                        + "{"
                                        + fence.length()
                                        + ",}"
                                        + SeedCard.JS_SPACE
                                        + "*$");
                continue;
            }
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#") || TABLE_RULE.matcher(line).matches()) {
                continue;
            }
            line = QUOTE_MARK.matcher(line).replaceFirst("");
            line = LIST_MARK.matcher(line).replaceFirst("");
            if (line.startsWith("|")) line = tableRow(line);
            pieces.addAll(splitLine(line));
        }
        return mergeShort(pieces);
    }

    private static String tableRow(String line) {
        String s = line.strip();
        if (s.startsWith("|")) s = s.substring(1);
        if (s.endsWith("|")) s = s.substring(0, s.length() - 1);
        List<String> cells = new ArrayList<>();
        for (String cell : s.split("\\|")) {
            if (!cell.isBlank()) cells.add(cell.strip());
        }
        return String.join(" / ", cells);
    }

    /** 한 줄을 문장 끝(.?! 뒤 공백·줄 끝)에서 나눈다. 인라인 코드 안과 약어 뒤는 건너뛴다 */
    static List<String> splitLine(String line) {
        List<String> out = new ArrayList<>();
        int code = 0; // 열린 인라인 코드의 백틱 묶음 길이 (0이면 코드 밖)
        int start = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '`') {
                // CommonMark: 같은 길이의 백틱 묶음끼리만 인라인 코드를 연다·닫는다. 짝이 없는 묶음은 글자다
                int run = 1;
                while (i + run < line.length() && line.charAt(i + run) == '`') run++;
                if (code == 0 && hasClosingRun(line, i + run, run)) code = run;
                else if (code == run) code = 0;
                i += run - 1;
                continue;
            }
            if (code > 0 || (c != '.' && c != '?' && c != '!')) continue;
            int next = i + 1;
            while (next < line.length() && isCloser(line.charAt(next))) next++;
            boolean end = next >= line.length() || Character.isWhitespace(line.charAt(next));
            if (!end || (c == '.' && abbreviation(line, i))) continue;
            add(out, line.substring(start, next));
            start = next;
            i = next - 1;
        }
        add(out, line.substring(start));
        return out;
    }

    /** {@code from}부터 길이가 정확히 {@code run}인 백틱 묶음이 있는지 */
    private static boolean hasClosingRun(String line, int from, int run) {
        for (int j = from; j < line.length(); j++) {
            if (line.charAt(j) != '`') continue;
            int len = 1;
            while (j + len < line.length() && line.charAt(j + len) == '`') len++;
            if (len == run) return true;
            j += len - 1;
        }
        return false;
    }

    /** 마침표 뒤에 붙는 닫는 따옴표·괄호·강조 표시 */
    private static boolean isCloser(char c) {
        return c == '"' || c == '\'' || c == ')' || c == '”' || c == '’' || c == '*' || c == '_';
    }

    private static boolean abbreviation(String line, int dot) {
        int s = dot;
        while (s > 0 && (Character.isLetter(line.charAt(s - 1)) || line.charAt(s - 1) == '.')) s--;
        String word = line.substring(s, dot).toLowerCase(Locale.ROOT);
        return ABBREVIATIONS.contains(word);
    }

    private static void add(List<String> out, String piece) {
        String s = piece.strip();
        if (!s.isEmpty()) out.add(s);
    }

    private static List<String> mergeShort(List<String> pieces) {
        List<String> out = new ArrayList<>();
        String pending = null;
        for (String p : pieces) {
            if (pending != null) {
                p = pending + " " + p;
                pending = null;
            }
            if (p.codePointCount(0, p.length()) >= MIN_LENGTH) {
                out.add(p);
            } else if (!out.isEmpty()) {
                out.set(out.size() - 1, out.get(out.size() - 1) + " " + p);
            } else {
                pending = p;
            }
        }
        if (pending != null) out.add(pending);
        return out;
    }
}
