package com.vibenote.analysis.flow.web;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.flow.web.WebFacts.FileFacts;
import com.vibenote.analysis.flow.web.WebFacts.FilterFact;
import com.vibenote.analysis.flow.web.WebFacts.FilterKind;
import com.vibenote.analysis.structure.HttpCallSite;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 파일 내용에서 웹 바깥 층의 근거를 찾는다 (W-1 AC4~AC6, 5.2절). 순수 함수다. Java 파일만 보고, 주석과 문자열 내용을 줄 수를 유지한 채 비운 뒤
 * 정규식으로 찾는다 ({@code JavaComments.strip}은 블록 주석을 한 칸으로 줄여 줄 번호가 밀린다).
 */
public final class WebFactsReader {

    private static final String QUALIFIER = "(?:[\\w$]+\\.)*";

    private static final Pattern TRANSACTIONAL =
            Pattern.compile("@" + QUALIFIER + "Transactional\\b");
    private static final Pattern REST_CONTROLLER =
            Pattern.compile("@" + QUALIFIER + "RestController\\b");
    private static final Pattern CONTROLLER =
            Pattern.compile("@" + QUALIFIER + "(?:Rest)?Controller\\b");
    private static final Pattern RESPONSE_BODY =
            Pattern.compile("@" + QUALIFIER + "ResponseBody\\b");

    private static final Pattern FILTER_EXTENDS =
            Pattern.compile(
                    "\\bextends\\s+"
                            + QUALIFIER
                            + "(OncePerRequestFilter|GenericFilterBean|HandlerInterceptorAdapter)\\b");
    private static final Pattern WEB_FILTER = Pattern.compile("@" + QUALIFIER + "(WebFilter)\\b");
    private static final Pattern IMPLEMENTS = Pattern.compile("\\bimplements\\s+([^{;]+)\\{");
    private static final Pattern TYPE_NAME =
            Pattern.compile(QUALIFIER + "([\\w$]+)\\s*(?:<[^,]*>)?");
    private static final Pattern SECURITY_CHAIN =
            Pattern.compile("\\b(SecurityFilterChain)\\s+[\\w$]+\\s*\\(");

    private WebFactsReader() {}

    /**
     * @param files 선별 파일과 controller 파일 (선별 밖이면 {@code selected = false})
     * @param httpCalls 구조 계산이 남긴, 받는 API가 하나로 정해진 FE 호출
     */
    public static WebFacts read(List<AnalysisFile> files, List<HttpCallSite> httpCalls) {
        Map<Long, FileFacts> facts = new LinkedHashMap<>();
        List<FilterFact> filters = new ArrayList<>();
        for (AnalysisFile file : files) {
            if (file.getId() == null || facts.containsKey(file.getId())) {
                continue;
            }
            long id = file.getId();
            String path = file.getPath();
            if (!isJava(path) || file.getContent() == null) {
                facts.put(id, new FileFacts(id, path, file.isSelected(), null, null, null));
                continue;
            }
            String code = blank(file.getContent());
            Integer rest = firstLine(code, REST_CONTROLLER);
            facts.put(
                    id,
                    new FileFacts(
                            id,
                            path,
                            file.isSelected(),
                            firstLine(code, TRANSACTIONAL),
                            firstLine(code, CONTROLLER),
                            rest != null ? rest : firstLine(code, RESPONSE_BODY)));
            if (file.isSelected()) {
                filter(code)
                        .ifPresent(
                                f -> filters.add(new FilterFact(id, path, true, f.line, f.kind)));
            }
        }
        filters.sort(Comparator.comparingLong(FilterFact::fileId));
        return new WebFacts(facts, filters, httpCalls);
    }

    private static boolean isJava(String path) {
        return path != null && path.endsWith(".java");
    }

    private record Hit(int index, int line, FilterKind kind) {}

    /** 파일에서 가장 먼저 나온 필터·인터셉터·보안 설정 근거. */
    private static Optional<Hit> filter(String code) {
        List<Hit> hits = new ArrayList<>();
        Matcher m = FILTER_EXTENDS.matcher(code);
        if (m.find()) {
            FilterKind kind =
                    m.group(1).equals("HandlerInterceptorAdapter")
                            ? FilterKind.INTERCEPTOR
                            : FilterKind.FILTER;
            hits.add(hit(code, m.start(1), kind));
        }
        m = WEB_FILTER.matcher(code);
        if (m.find()) {
            hits.add(hit(code, m.start(1), FilterKind.FILTER));
        }
        m = SECURITY_CHAIN.matcher(code);
        if (m.find()) {
            hits.add(hit(code, m.start(1), FilterKind.SECURITY));
        }
        m = IMPLEMENTS.matcher(code);
        while (m.find()) {
            int offset = m.start(1);
            for (String part : m.group(1).split(",", -1)) {
                Matcher t = TYPE_NAME.matcher(part);
                if (t.find()) {
                    String name = t.group(1);
                    FilterKind kind =
                            switch (name) {
                                case "Filter" -> FilterKind.FILTER;
                                case "HandlerInterceptor", "AsyncHandlerInterceptor" ->
                                        FilterKind.INTERCEPTOR;
                                default -> null;
                            };
                    if (kind != null) {
                        hits.add(hit(code, offset + t.start(1), kind));
                    }
                }
                offset += part.length() + 1;
            }
        }
        return hits.stream().min(Comparator.comparingInt(Hit::index));
    }

    private static Hit hit(String code, int index, FilterKind kind) {
        return new Hit(index, lineOf(code, index), kind);
    }

    private static Integer firstLine(String code, Pattern pattern) {
        Matcher m = pattern.matcher(code);
        return m.find() ? lineOf(code, m.start()) : null;
    }

    private static int lineOf(String code, int index) {
        int line = 1;
        for (int i = 0; i < index; i++) {
            if (code.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    /** 주석과 문자열·문자 리터럴(텍스트 블록 포함)의 내용을 공백으로 바꾼다. 줄바꿈은 그대로 두어 줄 번호가 유지된다. */
    static String blank(String code) {
        StringBuilder out = new StringBuilder(code);
        int n = code.length();
        int i = 0;
        while (i < n) {
            char c = code.charAt(i);
            char next = i + 1 < n ? code.charAt(i + 1) : '\0';
            if (c == '/' && next == '/') {
                int end = code.indexOf('\n', i);
                end = end < 0 ? n : end;
                fill(out, i, end);
                i = end;
            } else if (c == '/' && next == '*') {
                int close = code.indexOf("*/", i + 2);
                int end = close < 0 ? n : close + 2;
                fill(out, i, end);
                i = end;
            } else if (c == '"' && code.startsWith("\"\"\"", i)) {
                int close = code.indexOf("\"\"\"", i + 3);
                int end = close < 0 ? n : close + 3;
                fill(out, i + 3, Math.max(i + 3, end - 3));
                i = end;
            } else if (c == '"' || c == '\'') {
                int end = i + 1;
                while (end < n && code.charAt(end) != c && code.charAt(end) != '\n') {
                    end += code.charAt(end) == '\\' ? 2 : 1;
                }
                end = Math.min(end, n);
                fill(out, i + 1, end);
                i = Math.min(end + 1, n);
            } else {
                i++;
            }
        }
        return out.toString();
    }

    private static void fill(StringBuilder out, int from, int to) {
        for (int k = from; k < to && k < out.length(); k++) {
            if (out.charAt(k) != '\n') {
                out.setCharAt(k, ' ');
            }
        }
    }
}
