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
 * {@code AI}가 되게 한다. 토큰이 없는 일반 개념은 그대로 둔다.
 */
public final class ConceptAnchor {

    private static final Pattern ANNOTATION = Pattern.compile("@[A-Za-z_][\\w]*");
    private static final Pattern LINE_HINT = Pattern.compile("^L(\\d{1,9})(?:-L(\\d{1,9}))?$");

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
        concepts.forEach(c -> names.put(c.getId(), c.getName()));
        Map<Long, AnalysisFile> byId = new HashMap<>();
        files.forEach(f -> byId.put(f.getId(), f));
        List<ExtractedConcept> out = new ArrayList<>(items.size());
        for (ExtractedConcept item : items) {
            String name =
                    item.conceptId() != null
                            ? names.get(item.conceptId())
                            : item.draft() == null ? null : item.draft().name();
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
