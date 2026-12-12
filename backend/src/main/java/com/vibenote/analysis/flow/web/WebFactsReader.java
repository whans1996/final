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
    private static final Pattern ADVICE =
            Pattern.compile("@" + QUALIFIER + "(?:Rest)?ControllerAdvice\\b");

    /** {@code @Transactional} 뒤에 이어지는 다른 어노테이션 하나 (#462). */
    private static final Pattern NEXT_ANNOTATION = Pattern.compile("\\s*@" + QUALIFIER + "[\\w$]+");

    /** 어노테이션 뒤가 타입 선언이면 클래스 수준이다. */
    private static final Pattern TYPE_DECLARATION =
            Pattern.compile(
                    "\\s*(?:(?:public|protected|private|abstract|final|static|sealed|non-sealed|strictfp)\\s+)*"
                        + "(?:class|interface|record|enum)\\b");

    private static final Pattern METHOD_NAME = Pattern.compile("([\\w$]+)\\s*\\(");

    /** 메서드 선언 머리를 찾는 범위 (반환형 제네릭 포함). */
    private static final int MAX_DECLARATION_HEAD = 400;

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
        // 예외 처리기 근거는 흐름 입력과 같은 하나만 (PR #471 Codex)
        Long errorAdviceId =
                com.vibenote.analysis.flow.FlowContextBuilder.pickErrorAdvice(files)
                        .map(AnalysisFile::getId)
                        .orElse(null);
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
            Transactional tx = transactional(code);
            facts.put(
                    id,
                    new FileFacts(
                            id,
                            path,
                            file.isSelected(),
                            tx.classLine(),
                            firstLine(code, CONTROLLER),
                            rest != null ? rest : firstLine(code, RESPONSE_BODY),
                            tx.methodLines(),
                            Long.valueOf(id).equals(errorAdviceId)
                                    ? firstLine(code, ADVICE)
                                    : null));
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

    private record Transactional(Integer classLine, Map<String, Integer> methodLines) {}

    /**
     * {@code @Transactional}마다 이어지는 선언을 본다 (#462): 다른 어노테이션(인자 포함)을 건너뛰고 타입 선언이면 클래스 수준, 아니면 선언 머리({@code
     * {}·{@code ;}·{@code =} 전)의 첫 {@code 이름(}을 메서드로 본다. 주석·문자열은 이미 비웠다.
     */
    private static Transactional transactional(String code) {
        Integer classLine = null;
        Map<String, Integer> methods = new LinkedHashMap<>();
        Matcher m = TRANSACTIONAL.matcher(code);
        while (m.find()) {
            int line = lineOf(code, m.start());
            int at = skipArguments(code, m.end());
            Matcher next = NEXT_ANNOTATION.matcher(code);
            while (true) {
                next.region(at, code.length());
                if (!next.lookingAt()) {
                    break;
                }
                at = skipArguments(code, next.end());
            }
            Matcher type = TYPE_DECLARATION.matcher(code).region(at, code.length());
            if (type.lookingAt()) {
                if (classLine == null) {
                    classLine = line;
                }
                continue;
            }
            int end = Math.min(code.length(), at + MAX_DECLARATION_HEAD);
            for (int i = at; i < end; i++) {
                char c = code.charAt(i);
                if (c == '{' || c == ';' || c == '=') {
                    end = i;
                    break;
                }
            }
            Matcher name = METHOD_NAME.matcher(code).region(at, end);
            if (name.find()) {
                methods.putIfAbsent(name.group(1), line);
            }
        }
        return new Transactional(classLine, methods);
    }

    /** 공백 뒤 '('면 짝이 맞는 ')' 뒤를, 아니면 받은 위치를 돌려준다. */
    private static int skipArguments(String code, int from) {
        int i = from;
        while (i < code.length() && Character.isWhitespace(code.charAt(i))) {
            i++;
        }
        if (i >= code.length() || code.charAt(i) != '(') {
            return from;
        }
        int depth = 0;
        for (; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return i + 1;
            }
        }
        return code.length();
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
