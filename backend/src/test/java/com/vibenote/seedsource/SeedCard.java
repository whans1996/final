package com.vibenote.seedsource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 출처 대조(K-3b)에 쓰는 시드 카드. 절 나누기는 {@code scripts/lib/seed/card.mjs parseCard}와 같다 (코드 블록 안의 {@code
 * ##}는 제목이 아니고, 절 이름은 영문 소문자. 본문의 {@code ## 핵심} 같은 줄은 본문에 남는다). 형식 검사는 Node가 하므로 여기서는 읽기만 한다.
 *
 * @param path {@code <category>/<slug>} (source-check.json 키)
 * @param sections 절 이름 → 앞뒤 빈 줄을 뺀 내용 (파일에 나온 순서)
 */
record SeedCard(
        String path, String name, String category, String reference, Map<String, String> sections) {

    /** 판정 대상 절 (K-1 수준별 절 포함). 카드 해시도 이 순서로 이어 붙인다 (AC11) */
    static final List<String> JUDGED_SECTIONS =
            List.of(
                    "summary",
                    "body",
                    "summary-beginner",
                    "summary-junior",
                    "summary-senior",
                    "body-beginner",
                    "body-junior",
                    "body-senior");

    /**
     * JS 정규식 {@code \s}와 같은 공백 문자. card.mjs와 같게 판정해야 카드 해시가 같다 (Java {@code \s}·{@code isBlank}는
     * NBSP 등을 공백으로 보지 않는다)
     */
    static final String JS_SPACE =
            "[\\t\\n"
                    + "\\u000B\\f\\r"
                    + " \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]";

    private static final Pattern SECTION =
            Pattern.compile("^## ([a-z][a-z0-9-]*)" + JS_SPACE + "*$");
    private static final Pattern BLANK = Pattern.compile("^" + JS_SPACE + "*$");
    private static final Pattern FENCE = Pattern.compile("^ {0,3}(`{3,}|~{3,})(.*)$");
    private static final Pattern FRONT = Pattern.compile("^([A-Za-z][\\w-]*):(.*)$");

    /** {@code src}(카드 폴더) 아래 카드를 경로순으로 읽는다 */
    static List<SeedCard> readAll(Path src) throws IOException {
        if (!Files.isDirectory(src)) return List.of();
        List<Path> files;
        try (Stream<Path> s = Files.walk(src)) {
            files =
                    s.filter(p -> p.toString().endsWith(".md"))
                            .sorted((a, b) -> key(src, a).compareTo(key(src, b)))
                            .toList();
        }
        List<SeedCard> cards = new ArrayList<>();
        for (Path p : files) {
            cards.add(parse(key(src, p), Files.readString(p, StandardCharsets.UTF_8)));
        }
        return cards;
    }

    private static String key(Path src, Path file) {
        String rel = src.relativize(file).toString().replace('\\', '/');
        return rel.substring(0, rel.length() - ".md".length());
    }

    static SeedCard parse(String path, String text) {
        String[] lines = text.replaceAll("\r\n?", "\n").split("\n", -1);
        Map<String, String> front = new LinkedHashMap<>();
        int i = 0;
        if (lines.length > 0 && lines[0].equals("---")) {
            int end = -1;
            for (int j = 1; j < lines.length; j++) {
                if (lines[j].equals("---")) {
                    end = j;
                    break;
                }
            }
            if (end > 0) {
                for (int j = 1; j < end; j++) {
                    Matcher m = FRONT.matcher(lines[j]);
                    if (m.matches()) front.put(m.group(1), frontValue(m.group(2)));
                }
                i = end + 1;
            }
        }

        Map<String, List<String>> buf = new LinkedHashMap<>();
        String current = null;
        String fenceChar = null;
        int fenceLen = 0;
        for (; i < lines.length; i++) {
            String line = lines[i];
            if (fenceChar != null) {
                if (line.matches(
                        "^ {0,3}"
                                + Pattern.quote(fenceChar)
                                + "{"
                                + fenceLen
                                + ",}"
                                + JS_SPACE
                                + "*$")) {
                    fenceChar = null;
                }
            } else {
                Matcher f = FENCE.matcher(line);
                if (f.matches() && !(f.group(1).charAt(0) == '`' && f.group(2).contains("`"))) {
                    fenceChar = f.group(1).substring(0, 1);
                    fenceLen = f.group(1).length();
                } else {
                    Matcher s = SECTION.matcher(line);
                    if (s.matches()) {
                        current = s.group(1);
                        buf.put(current, new ArrayList<>());
                        continue;
                    }
                }
            }
            if (current != null) buf.get(current).add(line);
        }

        Map<String, String> sections = new LinkedHashMap<>();
        buf.forEach((name, rows) -> sections.put(name, String.join("\n", trimBlank(rows))));
        return new SeedCard(
                path,
                front.getOrDefault("name", ""),
                front.getOrDefault("category", ""),
                front.getOrDefault("reference", ""),
                sections);
    }

    private static String frontValue(String raw) {
        String v = raw.strip();
        if (v.startsWith("\"") && v.endsWith("\"") && v.length() >= 2) {
            return v.substring(1, v.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return v;
    }

    private static List<String> trimBlank(List<String> rows) {
        int s = 0;
        int e = rows.size();
        while (s < e && BLANK.matcher(rows.get(s)).matches()) s++;
        while (e > s && BLANK.matcher(rows.get(e - 1)).matches()) e--;
        return rows.subList(s, e);
    }
}
