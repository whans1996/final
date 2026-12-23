package com.vibenote.analysis.explain;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.pipeline.JavaComments;
import com.vibenote.analysis.pipeline.Layer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Spring 컨트롤러의 매핑 어노테이션으로 API 목록을 만든다 (F-06 AC7). LLM이 아니라 규칙으로 탐지해 개요의 {@code apis}와 F-07의 선택지로
 * 쓴다.
 *
 * <p>controller layer {@code .java} 파일만 본다. 주석을 지운 뒤, 첫 {@code class}·{@code interface} 선언 앞의
 * {@code @RequestMapping}을 클래스 경로로, 그 뒤의 매핑 어노테이션을 메서드 경로로 읽는다. 경로는 문자열 리터럴 하나나 리터럴 배열만 인식한다. 메서드
 * 경로가 상수·연결식이면 그 메서드를, 클래스 경로가 그러면 그 파일을 건너뛴다 (F-07 AC13).
 *
 * <p>API마다 그 파일의 선별 여부({@code fileSelected})를 붙이고, 선별 파일의 API를 먼저 담는다 (F-26b AC8).
 */
public final class ApiDetector {

    /** AU-1 AC27: 화면이 50개에서 끊지 않고 "더 보기"로 전부 보이게 넉넉히 둔다 (프롬프트는 글자 상한으로 따로 자른다). */
    public static final int MAX_APIS = 300;

    /** analysis_flows.endpoint(200자)에 {@code "{METHOD} {path}"}로 들어가도록 이보다 긴 경로는 뺀다 (F-07 5절). */
    static final int MAX_PATH_LENGTH = 190;

    private static final Pattern MAPPING =
            Pattern.compile("@(?:\\w+\\.)*(Get|Post|Put|Patch|Delete|Request)Mapping\\b");
    private static final Pattern TYPE_DECLARATION =
            Pattern.compile("\\b(?:class|interface|record|enum)\\s+\\w+");
    private static final Pattern STRING = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern HTTP_METHOD =
            Pattern.compile("\\b(GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS|TRACE)\\b");
    private static final Pattern ATTRIBUTE =
            Pattern.compile("^\\s*(\\w+)\\s*=(.*)$", Pattern.DOTALL);
    private static final Pattern SLASHES = Pattern.compile("/{2,}");

    private ApiDetector() {}

    public static List<ApiEndpoint> detect(List<AnalysisFile> files) {
        return scan(files).apis();
    }

    /**
     * 탐지 결과와 그 목록이 불완전한지.
     *
     * @param incomplete {@link #MAX_APIS}에서 잘렸거나, 경로를 알 수 없거나 너무 길어 건너뛴 매핑이 있다. 이때 목록에 없는 API가 요청을
     *     받을 수 있다 (F-21a 5.3절 5)
     * @param duplicates apis에 남긴 API와 method+path가 같지만 다른 파일에 있어 목록에서 뺀 매핑. params·headers 등 매핑 조건만
     *     다르면 Spring은 요청마다 다른 파일로 보내므로 구조 그래프는 이것도 후보로 본다 (#122)
     * @param unprefixed 접두를 정하지 못한 Express 라우터의 라우트 (#436, apis·duplicates에 접두 없이 들어 있다). 실제 URL과
     *     다를 수 있어 구조 그래프는 HTTP 간선 후보로 쓰지 않는다 ({@link #edgeCandidates})
     */
    public record Detection(
            List<ApiEndpoint> apis,
            boolean incomplete,
            List<ApiEndpoint> duplicates,
            List<ApiEndpoint> unprefixed) {

        /** apis 중 HTTP 간선 후보 (접두를 모르는 라우트를 뺀다, #436). */
        public List<ApiEndpoint> edgeCandidates() {
            return withoutUnprefixed(apis);
        }

        /** 저장된 목록에서 접두를 모르는 라우트(method·path·파일이 같은 것)를 뺀다 (#436). */
        public List<ApiEndpoint> withoutUnprefixed(List<ApiEndpoint> list) {
            if (unprefixed.isEmpty() || list == null) {
                return list;
            }
            Set<String> keys = new HashSet<>();
            unprefixed.forEach(api -> keys.add(key(api)));
            return list.stream().filter(api -> !keys.contains(key(api))).toList();
        }

        private static String key(ApiEndpoint api) {
            return api.method() + " " + api.path() + " " + api.fileId();
        }
    }

    public static Detection scan(List<AnalysisFile> files) {
        List<ApiEndpoint> found = new ArrayList<>();
        List<ApiEndpoint> unprefixed = new ArrayList<>();
        boolean[] skipped = {false};
        // WP-5 AC19·#436: Express·Next 라우트는 다른 파일의 app.use 접두를 찾으려고 JS 라우트 파일을 한 번에 본다
        List<AnalysisFile> jsFiles =
                files.stream()
                        .filter(f -> Layer.CONTROLLER.value().equals(f.getLayer()))
                        .filter(f -> !f.getPath().toLowerCase(Locale.ROOT).endsWith(".java"))
                        .filter(f -> JsApiRoutes.supports(f.getPath()))
                        .toList();
        List<List<JsApiRoutes.Found>> jsRoutes =
                JsApiRoutes.detectAll(
                        jsFiles.stream()
                                .map(f -> new JsApiRoutes.Source(f.getPath(), f.getContent()))
                                .toList());
        for (int i = 0; i < jsFiles.size(); i++) {
            AnalysisFile file = jsFiles.get(i);
            for (JsApiRoutes.Found route : jsRoutes.get(i)) {
                String full = normalize(route.route().path());
                if (full.length() > MAX_PATH_LENGTH) {
                    skipped[0] = true;
                    continue;
                }
                ApiEndpoint api =
                        new ApiEndpoint(
                                route.route().method(), full, file.getId(), file.isSelected());
                found.add(api);
                if (!route.prefixKnown()) {
                    unprefixed.add(api);
                }
            }
        }
        for (AnalysisFile file : files) {
            if (!Layer.CONTROLLER.value().equals(file.getLayer())) {
                continue;
            }
            if (file.getPath().toLowerCase(Locale.ROOT).endsWith(".java")) {
                detect(
                                file.getId(),
                                file.isSelected(),
                                JavaComments.strip(file.getContent()),
                                skipped)
                        .forEach(h -> found.add(h.api()));
            }
        }
        Map<String, ApiEndpoint> unique = new LinkedHashMap<>();
        Map<String, Map<Long, Boolean>> otherFiles = new LinkedHashMap<>();
        // F-26b AC8: 선별 파일의 API를 먼저 둔다. 같은 method+path는 선별 파일 것이 남고 선별 밖은 중복으로 간다
        found.stream()
                .sorted(
                        Comparator.comparing(ApiDetector::outsideSelection)
                                // AU-1 AC27: 관리자 API(/api/admin/**)는 뒤로
                                .thenComparing(ApiDetector::isAdmin)
                                // #436 리뷰: 같은 method+path면 접두를 아는 라우트가 남고 모르는 것이 중복으로 간다
                                .thenComparing(unprefixed::contains)
                                .thenComparing(ApiEndpoint::path)
                                .thenComparing(ApiEndpoint::method)
                                .thenComparing(
                                        ApiEndpoint::fileId,
                                        Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(
                        api -> {
                            String key = api.method() + " " + api.path();
                            ApiEndpoint kept = unique.putIfAbsent(key, api);
                            if (kept != null && !Objects.equals(kept.fileId(), api.fileId())) {
                                otherFiles
                                        .computeIfAbsent(key, k -> new LinkedHashMap<>())
                                        .putIfAbsent(api.fileId(), api.fileSelected());
                            }
                        });
        List<ApiEndpoint> apis = unique.values().stream().limit(MAX_APIS).toList();
        List<ApiEndpoint> duplicates = new ArrayList<>();
        for (ApiEndpoint api : apis) {
            otherFiles
                    .getOrDefault(api.method() + " " + api.path(), Map.of())
                    .forEach(
                            (fileId, selected) ->
                                    duplicates.add(
                                            new ApiEndpoint(
                                                    api.method(), api.path(), fileId, selected)));
        }
        return new Detection(
                apis, skipped[0] || unique.size() > MAX_APIS, duplicates, List.copyOf(unprefixed));
    }

    /** 관리자 API(/api/admin, /admin 아래)면 true (AU-1 AC27). */
    static boolean isAdmin(ApiEndpoint api) {
        String path = api.path();
        return path.startsWith("/api/admin/")
                || path.equals("/api/admin")
                || path.startsWith("/admin/")
                || path.equals("/admin");
    }

    /** 선별 밖 파일의 API면 true (정렬에서 선별 파일 API 뒤로 보낸다). */
    private static boolean outsideSelection(ApiEndpoint api) {
        return Boolean.FALSE.equals(api.fileSelected());
    }

    /**
     * Java 컨트롤러 원문에서 API마다 그 매핑을 단 메서드 이름 (AX-1 AC22 정적 요청 경로). 메서드 이름은 매핑 어노테이션 뒤 첫 {@code 이름(}이다
     * (다른 어노테이션 이름은 건너뛴다). 찾지 못하면 name이 null이다.
     */
    public static List<Handler> handlers(String content) {
        if (content == null) {
            return List.of();
        }
        return detect(null, true, JavaComments.strip(content), new boolean[1]);
    }

    /** API 하나와 그 매핑을 단 메서드 이름 (찾지 못하면 null). */
    public record Handler(ApiEndpoint api, String name) {}

    private static final Pattern HANDLER_NAME =
            Pattern.compile("(?<![@\\w$.])([A-Za-z_$][\\w$]*)\\s*\\(");

    /** skipped[0]은 건너뛴 매핑이 있으면 true가 된다. */
    private static List<Handler> detect(
            Long fileId, boolean selected, String code, boolean[] skipped) {
        // 문자열 안의 "class X"를 클래스 위치로 보지 않는다 (#121, WP-5 AC21)
        Matcher type = TYPE_DECLARATION.matcher(blankStrings(code));
        int typeStart = type.find() ? type.start() : 0;

        List<String> classPaths = List.of("");
        List<Handler> apis = new ArrayList<>();
        Map<String, String> constants = constants(code);
        Matcher m = MAPPING.matcher(code);
        while (m.find()) {
            String kind = m.group(1);
            String args = arguments(code, m.end());
            String name = m.start() < typeStart ? null : handlerName(code, m.end(), args);
            Mapping mapping = parse(args, constants);
            if (m.start() < typeStart) {
                if (kind.equals("Request") && mapping == null) {
                    // 클래스 경로가 상수 등이라 알 수 없으면 틀린 경로를 확정된 API처럼 남기지 않는다
                    skipped[0] = true;
                    return List.of();
                }
                if (kind.equals("Request") && !mapping.paths().isEmpty()) {
                    classPaths = mapping.paths();
                }
                continue;
            }
            if (mapping == null) {
                skipped[0] = true;
                continue;
            }
            List<String> methods =
                    kind.equals("Request")
                            ? (mapping.methods().isEmpty() ? List.of("ANY") : mapping.methods())
                            : List.of(kind.toUpperCase(Locale.ROOT));
            List<String> paths = mapping.paths().isEmpty() ? List.of("") : mapping.paths();
            for (String base : classPaths) {
                for (String path : paths) {
                    String full = normalize(base + "/" + path);
                    if (full.length() > MAX_PATH_LENGTH) {
                        skipped[0] = true;
                        continue;
                    }
                    for (String method : methods) {
                        apis.add(
                                new Handler(new ApiEndpoint(method, full, fileId, selected), name));
                    }
                }
            }
        }
        return apis;
    }

    /** 매핑 어노테이션(인자 포함) 뒤 첫 메서드 선언 이름. 문자열 안은 보지 않는다. */
    private static String handlerName(String code, int annotationEnd, String args) {
        int from = annotationEnd;
        String rest = code.substring(from);
        int open = rest.indexOf('(');
        if (!args.isEmpty() && open >= 0 && rest.substring(0, open).isBlank()) {
            from += open + 1 + args.length() + 1;
        }
        if (from > code.length()) {
            return null;
        }
        String tail = blankStrings(code.substring(from, Math.min(code.length(), from + 2000)));
        Matcher n = HANDLER_NAME.matcher(tail);
        while (n.find()) {
            String id = n.group(1);
            // @A("x") 같은 다른 어노테이션 인자 괄호 앞 이름은 lookbehind가 거른다. 키워드는 건너뛴다
            if (!id.equals("if") && !id.equals("for") && !id.equals("while")) {
                return id;
            }
        }
        return null;
    }

    /** 문자열·글자 리터럴 안을 공백으로 바꾼다 (길이 그대로). 텍스트 블록도 따옴표 쌍으로 지나간다. */
    static String blankStrings(String code) {
        char[] out = code.toCharArray();
        for (int i = 0; i < out.length; i++) {
            char quote = out[i];
            if (quote != '"' && quote != '\'') {
                continue;
            }
            int j = i + 1;
            while (j < out.length && out[j] != quote && out[j] != '\n') {
                if (out[j] == '\\') {
                    out[j++] = ' ';
                    if (j >= out.length) {
                        break;
                    }
                }
                out[j++] = ' ';
            }
            i = j;
        }
        return new String(out);
    }

    /** 어노테이션 바로 뒤 괄호 안 내용. 괄호가 없으면 빈 문자열. */
    private static String arguments(String code, int from) {
        int i = from;
        while (i < code.length() && Character.isWhitespace(code.charAt(i))) {
            i++;
        }
        if (i >= code.length() || code.charAt(i) != '(') {
            return "";
        }
        int depth = 0;
        boolean inString = false;
        for (int j = i; j < code.length(); j++) {
            char c = code.charAt(j);
            if (inString) {
                if (c == '\\') {
                    j++;
                } else if (c == '"') {
                    inString = false;
                }
            } else if (c == '"') {
                inString = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return code.substring(i + 1, j);
            }
        }
        return code.substring(i + 1);
    }

    /**
     * 경로·메서드 속성. 경로 속성 값이 문자열 리터럴이나 같은 파일의 문자열 상수, 그 둘을 {@code +}로 이은 식(또는 그 배열)이 아니면 경로를 알 수 없으므로
     * null (F-07 AC13, 상수는 UX-17 12-23).
     */
    private static Mapping parse(String args, Map<String, String> constants) {
        List<String> paths = new ArrayList<>();
        List<String> methods = new ArrayList<>();
        for (String segment : splitTopLevel(args)) {
            if (segment.isBlank()) {
                continue;
            }
            Matcher attr = ATTRIBUTE.matcher(segment);
            String name = attr.matches() ? attr.group(1) : "value";
            String value = attr.matches() ? attr.group(2) : segment;
            if (name.equals("value") || name.equals("path")) {
                List<String> literals = literals(value, constants);
                if (literals == null) {
                    return null;
                }
                paths.addAll(literals);
            } else if (name.equals("method")) {
                Matcher hm = HTTP_METHOD.matcher(value);
                while (hm.find()) {
                    methods.add(hm.group(1));
                }
            }
        }
        return new Mapping(paths, methods);
    }

    /** 괄호·중괄호·문자열 밖의 쉼표로 나눈다. */
    private static List<String> splitTopLevel(String args) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        boolean inString = false;
        int start = 0;
        for (int i = 0; i < args.length(); i++) {
            char c = args.charAt(i);
            if (inString) {
                if (c == '\\') {
                    i++;
                } else if (c == '"') {
                    inString = false;
                }
            } else if (c == '"') {
                inString = true;
            } else if (c == '{' || c == '(') {
                depth++;
            } else if (c == '}' || c == ')') {
                depth--;
            } else if (c == ',' && depth == 0) {
                parts.add(args.substring(start, i));
                start = i + 1;
            }
        }
        parts.add(args.substring(start));
        return parts;
    }

    private static final Pattern CONSTANT =
            Pattern.compile(
                    "\\bfinal\\s+String\\s+([A-Za-z_$][\\w$]*)\\s*=\\s*\"((?:[^\"\\\\]|\\\\.)*)\"\\s*;");

    /** 같은 파일의 {@code final String 이름 = "값";}. 같은 이름이 둘이면(안쪽 클래스 등) 어느 것인지 몰라 뺀다. */
    private static Map<String, String> constants(String code) {
        Map<String, String> found = new LinkedHashMap<>();
        Set<String> twice = new HashSet<>();
        Matcher m = CONSTANT.matcher(code);
        while (m.find()) {
            if (found.putIfAbsent(m.group(1), m.group(2)) != null) {
                twice.add(m.group(1));
            }
        }
        twice.forEach(found::remove);
        return found;
    }

    /** 문자열 리터럴·상수 이름을 {@code +}로 이은 값. 하나라도 모르면 null. */
    private static String text(String expr, Map<String, String> constants) {
        String rest = expr.strip();
        StringBuilder out = new StringBuilder();
        while (true) {
            Matcher s = STRING.matcher(rest);
            int end;
            if (s.lookingAt()) {
                // 소스의 "{id:\\\\d+}"는 실제로 {id:\\d+}다
                out.append(s.group(1).replace("\\\\", "\\"));
                end = s.end();
            } else {
                end = 0;
                while (end < rest.length() && Character.isJavaIdentifierPart(rest.charAt(end))) {
                    end++;
                }
                String value = constants.get(rest.substring(0, end));
                if (value == null) {
                    return null;
                }
                out.append(value.replace("\\\\", "\\"));
            }
            rest = rest.substring(end).strip();
            if (rest.isEmpty()) {
                return out.toString();
            }
            if (!rest.startsWith("+")) {
                return null;
            }
            rest = rest.substring(1).strip();
        }
    }

    /** 문자열 하나 또는 배열의 값. 알 수 없는 식이거나 빈 배열이면 null. */
    private static List<String> literals(String value, Map<String, String> constants) {
        String v = value.strip();
        List<String> parts =
                v.startsWith("{") && v.endsWith("}")
                        ? splitTopLevel(v.substring(1, v.length() - 1))
                        : List.of(v);
        List<String> result = new ArrayList<>();
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            String text = text(part, constants);
            if (text == null) {
                return null;
            }
            result.add(text);
        }
        return result.isEmpty() ? null : result;
    }

    /** 슬래시 하나로 시작하고, 연속 슬래시는 하나로, 끝 슬래시는 뗀다(루트는 "/"). */
    static String normalize(String path) {
        String p = SLASHES.matcher("/" + path).replaceAll("/");
        if (p.length() > 1 && p.endsWith("/")) {
            p = p.substring(0, p.length() - 1);
        }
        return p;
    }

    private record Mapping(List<String> paths, List<String> methods) {}
}
