package com.vibenote.reviewplan.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 수준 본문 뒤에 사람이 다듬은 공통 본문 "## 주의" 항목 중 수준 본문에 없는 것을 "## 놓치기 쉬운 점"으로 붙인다 (이슈 461 (가)). 카드 상세는 FE
 * {@code utils/conceptLevels.js levelContent}가, 오늘 복습 카드는 이 클래스가 같은 규칙으로 합친다.
 */
public final class CautionMerge {

    private static final Pattern HEADING = Pattern.compile("^#{1,6}\\s.*");
    private static final Pattern BULLET = Pattern.compile("^[-*]\\s+");
    private static final Pattern READ_MORE = Pattern.compile("^더 읽기\\s*:.*");
    private static final Pattern SPACE = Pattern.compile("\\s+");

    private CautionMerge() {}

    /** 수준 본문이 없으면 null(호출자가 공통 본문을 쓴다). 붙일 항목이 없으면 수준 본문 그대로. */
    public static String merge(String levelBody, String commonBody) {
        if (levelBody == null || levelBody.isBlank()) {
            return null;
        }
        if (commonBody == null || commonBody.isBlank()) {
            return levelBody;
        }
        String known = squash(levelBody);
        List<String> missing = new ArrayList<>();
        for (String item : cautionItems(commonBody)) {
            if (!known.contains(squash(item))) {
                missing.add("- " + item);
            }
        }
        if (missing.isEmpty()) {
            return levelBody;
        }
        return levelBody.stripTrailing() + "\n\n## 놓치기 쉬운 점\n" + String.join("\n", missing);
    }

    /** "## 주의" 절의 줄: 목록 기호는 떼고, 문단 줄은 그대로, "더 읽기:" 링크 줄은 뺀다. */
    static List<String> cautionItems(String body) {
        String[] lines = body.split("\\r?\\n", -1);
        int start = -1;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].strip().equals("## 주의")) {
                start = i;
                break;
            }
        }
        List<String> items = new ArrayList<>();
        if (start < 0) {
            return items;
        }
        for (int i = start + 1; i < lines.length; i++) {
            String line = lines[i].strip();
            if (HEADING.matcher(line).matches()) {
                break;
            }
            if (line.isEmpty() || READ_MORE.matcher(line).matches()) {
                continue;
            }
            items.add(BULLET.matcher(line).replaceFirst(""));
        }
        return items;
    }

    private static String squash(String text) {
        return SPACE.matcher(text).replaceAll("");
    }
}
