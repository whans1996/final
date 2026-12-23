package com.vibenote.analysis.concept;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.concept.domain.Concept;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 개념 위치를 카드 대표 토큰으로 바로잡는다 (AU-1 AC9). 대표 토큰은 카드 이름에 든 애너테이션({@code @Scheduled}·{@code @Async} 등)이다.
 * 모델이 준 줄 범위에 토큰이 없으면 같은 파일에서 토큰이 처음 나오는 줄로, 거기에도 없으면 다른 선별 파일(id 순)에서 찾아 옮기고, 어디에도 없으면 줄을 비워 등급이
 * {@code AI}가 되게 한다. 토큰이 없는 일반 개념은 그대로 둔다. UX-7 B1: 한 언어 문법 카드(java·javascript·typescript)가 다른 언어
 * 파일에 붙으면 그 연결은 버린다.
 */
public final class ConceptAnchor {

    private static final Pattern ANNOTATION = Pattern.compile("@[A-Za-z_][\\w]*");
    private static final Pattern LINE_HINT = Pattern.compile("^L(\\d{1,9})(?:-L(\\d{1,9}))?$");

    /** UX-7 B1: 한 언어 문법 카드 분류 → 그 카드가 붙을 수 있는 파일 확장자. 여기 없는 분류(spring·web·database 등)는 거르지 않는다. */
    private static final Map<String, Set<String>> LANGUAGE_EXTENSIONS =
            Map.of(
                    "java", Set.of("java", "kt", "kts", "groovy", "gradle"),
                    "javascript",
                            Set.of("js", "mjs", "cjs", "jsx", "ts", "tsx", "vue", "html", "svelte"),
                    "typescript", Set.of("ts", "tsx", "mts", "cts", "vue", "svelte"));

    private ConceptAnchor() {}

    /** 카드 이름의 대표 토큰. 없으면 빈 집합. */
    public static Set<String> tokens(String name) {
        Set<String> tokens = new LinkedHashSet<>();
        if (name != null) {
            Matcher m = ANNOTATION.matcher(name);
            while (m.find()) {
                tokens.add(m.group());
            }
        }
        return tokens;
    }

    /**
     * @param concepts 기존 카드 (conceptId → 이름)
     * @param files 선별 파일 (원문 포함, id 오름차순)
     */
    public static List<ExtractedConcept> realign(
            List<ExtractedConcept> items, List<Concept> concepts, List<AnalysisFile> files) {
        Map<Long, String> names = new HashMap<>();
        Map<Long, String> categories = new HashMap<>();
        concepts.forEach(
                c -> {
                    names.put(c.getId(), c.getName());
                    if (c.getCategory() != null) {
                        categories.put(c.getId(), c.getCategory());
                    }
                });
        Map<Long, AnalysisFile> byId = new HashMap<>();
        files.forEach(f -> byId.put(f.getId(), f));
        List<ExtractedConcept> out = new ArrayList<>(items.size());
        for (ExtractedConcept item : items) {
            String name =
                    item.conceptId() != null
                            ? names.get(item.conceptId())
                            : item.draft() == null ? null : item.draft().name();
            String category =
                    item.conceptId() != null
                            ? categories.get(item.conceptId())
                            : item.draft() == null ? null : item.draft().category();
            if (wrongLanguage(category, byId.get(item.fileId()))) {
                // UX-7 B1: Java 카드(record)가 JS 파일(client.js)에 붙는 것처럼 언어가 다른 파일 연결은 버린다
                continue;
            }
            Set<String> tokens = tokens(name);
            if (tokens.isEmpty() || item.fileId() == null) {
                out.add(item);
                continue;
            }
            out.add(realign(item, tokens, byId.get(item.fileId()), files));
        }
        return out;
    }

    private static ExtractedConcept realign(
            ExtractedConcept item,
            Set<String> tokens,
            AnalysisFile file,
            List<AnalysisFile> files) {
        String[] lines = lines(file);
        int[] range = range(item.lineHint());
        if (range != null && anyLine(lines, tokens, range[0], range[1])) {
            return item;
        }
        int found = firstLine(lines, tokens);
        if (found > 0) {
            return with(item, item.fileId(), found);
        }
        for (AnalysisFile other : files) {
            if (other.getId().equals(item.fileId())) {
                continue;
            }
            found = firstLine(lines(other), tokens);
            if (found > 0) {
                return with(item, other.getId(), found);
            }
        }
        return with(item, item.fileId(), 0);
    }

    /** 카드 분류가 한 언어에만 쓰이는데 파일 확장자가 그 언어가 아니면 true. 분류·파일·확장자를 모르면 false (그대로 둔다). */
    static boolean wrongLanguage(String category, AnalysisFile file) {
        if (category == null || file == null || file.getPath() == null) {
            return false;
        }
        Set<String> allowed = LANGUAGE_EXTENSIONS.get(category.toLowerCase(java.util.Locale.ROOT));
        if (allowed == null) {
            return false;
        }
        String path = file.getPath();
        int dot = path.lastIndexOf('.');
        if (dot < 0 || dot < path.lastIndexOf('/')) {
            return false;
        }
        return !allowed.contains(path.substring(dot + 1).toLowerCase(java.util.Locale.ROOT));
    }

    private static ExtractedConcept with(ExtractedConcept item, Long fileId, int line) {
        return new ExtractedConcept(
                item.conceptId(),
                item.draft(),
                fileId,
                line > 0 ? "L" + line : null,
                item.contextNote());
    }

    private static String[] lines(AnalysisFile file) {
        return file == null || file.getContent() == null
                ? new String[0]
                : file.getContent().split("\n", -1);
    }

    private static int[] range(String hint) {
        if (hint == null) {
            return null;
        }
        Matcher m = LINE_HINT.matcher(hint);
        if (!m.matches()) {
            return null;
        }
        int start = Integer.parseInt(m.group(1));
        return new int[] {start, m.group(2) == null ? start : Integer.parseInt(m.group(2))};
    }

    private static boolean anyLine(String[] lines, Set<String> tokens, int start, int end) {
        for (int k = Math.max(1, start); k <= Math.min(end, lines.length); k++) {
            if (has(lines[k - 1], tokens)) {
                return true;
            }
        }
        return false;
    }

    private static int firstLine(String[] lines, Set<String> tokens) {
        for (int k = 0; k < lines.length; k++) {
            if (has(lines[k], tokens)) {
                return k + 1;
            }
        }
        return 0;
    }

    /** 글에 토큰 하나라도 있는지. 토큰 뒤가 이름 글자가 아니어야 한다 ({@code @Async}가 {@code @AsyncConfig}에 맞지 않게). */
    public static boolean mentions(String text, Set<String> tokens) {
        return text != null && has(text, tokens);
    }

    private static boolean has(String line, Set<String> tokens) {
        for (String token : tokens) {
            int at = line.indexOf(token);
            while (at >= 0) {
                int after = at + token.length();
                if (after >= line.length() || !Character.isJavaIdentifierPart(line.charAt(after))) {
                    return true;
                }
                at = line.indexOf(token, after);
            }
        }
        return false;
    }
}
