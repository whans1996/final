package com.vibenote.quiz;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import tools.jackson.databind.JsonNode;

/**
 * 문항의 근거 인용 (UC-2 Q9, spec 1.1절 1). 모델이 본 파일 원문에 그대로 있는 1~5줄이어야 한다. {@code
 * quiz_questions.evidence}에 JSON으로 저장한다.
 *
 * @param path 근거 파일 경로
 * @param quote 인용 (줄 앞 번호를 뗀 원문 줄)
 */
public record QuizEvidence(String path, String quote) {

    static final int MIN_QUOTE = 5;
    static final int MAX_QUOTE = 300;
    static final int MAX_LINES = 5;

    /** 줄 앞 번호 {@code 12: } ({@code ExplainPrompts.numberLines} 형식). */
    private static final Pattern LINE_NO = Pattern.compile("^\\s*\\d+:\\s?");

    private static final Pattern SPACES = Pattern.compile("\\s+");

    /**
     * 프롬프트 코드 구획에 넣은 파일 하나.
     *
     * @param path 경로
     * @param seen 모델이 본 내용 (줄 번호를 붙이고 상한에서 자른 뒤, 구분자를 바꿔 넣기 전)
     */
    public record Source(String path, String seen) {}

    /**
     * 응답의 {@code evidence}를 검사한다.
     *
     * @param node 문항의 {@code evidence} ({@code {fileNo, quote}})
     * @param sources 파일 번호 → 그 파일 원문 (코드 구획에 넣은 파일만)
     * @return 맞으면 저장할 근거, 없거나 형식이 틀리거나 원문에 없으면 null
     */
    static QuizEvidence check(JsonNode node, Map<Integer, Source> sources) {
        if (node == null || !node.isObject()) {
            return null;
        }
        JsonNode fileNo = node.get("fileNo");
        JsonNode quote = node.get("quote");
        if (fileNo == null
                || !fileNo.isIntegralNumber()
                || !fileNo.canConvertToInt()
                || quote == null
                || !quote.isString()) {
            return null;
        }
        Source source = sources.get(fileNo.asInt());
        if (source == null) {
            return null;
        }
        // 인용은 줄 번호를 붙여 옮겼을 수도, 뗀 채 옮겼을 수도 있다. 원문 줄이 "200: …"처럼 숫자로 시작하면 번호를 한 번 더 떼면 안 되므로
        // 뗀 것과 그대로인 것을 차례로 맞춰 본다 (UC-2 리뷰). 원문 쪽 줄 번호는 한 번만 뗀다
        String raw = quote.asString().replace("‹‹‹", "<<<").strip();
        String haystack = normalize(source.seen());
        List<String> candidates =
                List.of(stripLineNumbers(raw).strip(), raw).stream()
                        .filter(
                                c ->
                                        c.length() >= MIN_QUOTE
                                                && c.length() <= MAX_QUOTE
                                                && codeLines(c) <= MAX_LINES)
                        .toList();
        // 인용 전체가 그대로 있는 것을 먼저 고르고(번호를 뗀 것 → 그대로), 없으면 생략·줄 조각으로 맞춘다 (AU-1 AC2)
        for (String candidate : candidates) {
            String needle = spaces(candidate);
            if (needle.length() >= MIN_QUOTE && haystack.contains(needle)) {
                return new QuizEvidence(source.path(), candidate);
            }
        }
        for (String candidate : candidates) {
            if (match(haystack, pieces(candidate)) != null) {
                return new QuizEvidence(source.path(), candidate);
            }
        }
        return null;
    }

    /**
     * 생략 표시: {@code ...}·{@code …}와, 그것만 있는 주석 줄({@code // ...}, {@code /* ... *}{@code /}, {@code
     * # ...}, {@code <!-- ... -->}) (AU-1 AC2).
     */
    private static final Pattern ELLIPSIS = Pattern.compile("\\.\\.\\.+|…");

    private static final Pattern COMMENT_ONLY =
            Pattern.compile("^(//+|#+|/\\*+|\\*+/?|<!--|-->)?\\s*(-->|\\*+/)?$");

    /**
     * 인용을 생략 표시와 줄로 나눈 조각 (공백을 줄인 것). 생략 표시만 남은 주석 줄은 버린다. 모델이 공백·들여쓰기를 바꾸거나 가운데를 줄여 옮겨도 조각마다 원문에서
     * 찾을 수 있게 한다 (AU-1 AC2).
     */
    static List<String> pieces(String quote) {
        List<String> out = new ArrayList<>();
        for (String line : quote.split("\\R")) {
            for (String part : ELLIPSIS.split(line, -1)) {
                String text = spaces(part);
                if (!text.isEmpty() && !COMMENT_ONLY.matcher(text).matches()) {
                    out.add(text);
                }
            }
        }
        return out;
    }

    /**
     * 조각이 공백을 줄인 원문에 <b>앞에서부터 순서대로</b> 모두 있으면 첫 조각의 시작과 끝 조각의 끝(제외) 위치, 아니면 null. 가장 긴 조각이 {@value
     * #MIN_QUOTE}자보다 짧으면({@code }}만 같은 조각) 근거로 보지 않는다.
     */
    static int[] match(CharSequence haystack, List<String> pieces) {
        if (pieces.isEmpty()
                || pieces.stream().mapToInt(String::length).max().orElse(0) < MIN_QUOTE) {
            return null;
        }
        String text = haystack.toString();
        int from = 0;
        int start = -1;
        int end = -1;
        for (String piece : pieces) {
            int at = text.indexOf(piece, from);
            if (at < 0) {
                return null;
            }
            if (start < 0) {
                start = at;
            }
            end = at + piece.length();
            from = end;
        }
        return new int[] {start, end};
    }

    /** 생략 표시·빈 줄을 뺀 코드 줄 수. */
    private static long codeLines(String quote) {
        return quote.lines()
                .map(line -> spaces(ELLIPSIS.matcher(line).replaceAll("")))
                .filter(line -> !line.isEmpty() && !COMMENT_ONLY.matcher(line).matches())
                .count();
    }

    /** 줄마다 앞 번호를 한 번 떼고 공백 연속을 공백 하나로 줄인다 (모델이 본 원문 비교용). */
    static String normalize(String text) {
        return spaces(stripLineNumbers(text));
    }

    static String spaces(String text) {
        return SPACES.matcher(text).replaceAll(" ").strip();
    }

    static String stripLineNumbers(String text) {
        return text.lines()
                .map(line -> LINE_NO.matcher(line).replaceFirst("").strip())
                .collect(Collectors.joining("\n"));
    }
}
