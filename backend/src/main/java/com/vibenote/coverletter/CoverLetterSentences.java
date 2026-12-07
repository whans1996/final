package com.vibenote.coverletter;

import java.util.ArrayList;
import java.util.List;

/**
 * 자소서 문장 나누기 (WP-9 1.3절). LLM이 아니라 서버가 정한다: 줄바꿈으로 먼저 나누고, 줄 안에서는 {@code .}·{@code !}·{@code ?} 뒤에
 * 공백이나 끝이 오면 나눈다. 숫자 사이 점({@code 3.5})과 줄임표({@code ...})에서는 나누지 않는다. 앞뒤 공백을 지우고 빈 조각은 버린다.
 */
public final class CoverLetterSentences {

    private CoverLetterSentences() {}

    public static List<String> split(String text) {
        List<String> result = new ArrayList<>();
        if (text == null) {
            return result;
        }
        for (String line : text.split("\\R")) {
            splitLine(line, result);
        }
        return List.copyOf(result);
    }

    private static void splitLine(String line, List<String> out) {
        int start = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c != '.' && c != '!' && c != '?') {
                continue;
            }
            boolean atBoundary =
                    i + 1 == line.length() || Character.isWhitespace(line.charAt(i + 1));
            boolean ellipsis = c == '.' && i > 0 && line.charAt(i - 1) == '.';
            if (atBoundary && !ellipsis) {
                add(line.substring(start, i + 1), out);
                start = i + 1;
            }
        }
        add(line.substring(start), out);
    }

    private static void add(String piece, List<String> out) {
        String stripped = piece.strip();
        if (!stripped.isEmpty()) {
            out.add(stripped);
        }
    }
}
