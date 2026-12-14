package com.vibenote.quiz;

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
        for (String candidate : List.of(stripLineNumbers(raw).strip(), raw)) {
            if (candidate.length() < MIN_QUOTE
                    || candidate.length() > MAX_QUOTE
                    || candidate.lines().count() > MAX_LINES) {
                continue;
            }
            String needle = spaces(candidate);
            if (needle.length() >= MIN_QUOTE && haystack.contains(needle)) {
                return new QuizEvidence(source.path(), candidate);
            }
        }
        return null;
    }

    /** 줄마다 앞 번호를 한 번 떼고 공백 연속을 공백 하나로 줄인다 (모델이 본 원문 비교용). */
    static String normalize(String text) {
        return spaces(stripLineNumbers(text));
    }

    private static String spaces(String text) {
        return SPACES.matcher(text).replaceAll(" ").strip();
    }

    private static String stripLineNumbers(String text) {
        return text.lines()
                .map(line -> LINE_NO.matcher(line).replaceFirst("").strip())
                .collect(Collectors.joining("\n"));
    }
}
