package com.vibenote.analysis.explain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * JS·TS 서버 라우트를 규칙으로 찾는다 (WP-5 AC19). Express {@code app.get('/x', …)}·{@code router.post(…)}(같은
 * 파일의 {@code app.use('/p', router)} 접두는 그 파일 안에서만 합친다), Next pages {@code pages/api/**}, Next app
 * {@code app/**}/route.ts}의 export한 method 함수.
 *
 * <p>틀린 API를 만들지 않는 쪽으로 좁게 본다: Express는 그 파일이 {@code express}를 불러오고 {@code express()}·{@code
 * Router()}로 만든 이름의 호출만, 경로는 {@code /}로 시작하는 문자열 리터럴만(템플릿 {@code ${}} 제외) 본다. 주석과 문자열 안은 보지 않는다.
 */
public final class JsApiRoutes {

    /** 찾은 라우트 하나. path는 정규화 전({@code :id}는 {@code {id}}로 바꾼 뒤). */
    public record Route(String method, String path) {}

    private static final Pattern JS_FILE =
            Pattern.compile(".+\\.(?:js|mjs|cjs|ts|tsx|jsx)", Pattern.CASE_INSENSITIVE);
    // pages/api/ 아래 파일만 API 라우트다 (pages/api.js는 /api 페이지). 타입 선언(.d.ts)은 코드가 아니다
    private static final Pattern NEXT_PAGES_API =
            Pattern.compile("(?:^|.*/)pages/(?!.*\\.d\\.ts$)(api/.+)\\.(?:js|mjs|ts|tsx|jsx)");
    // 라우터 루트는 맨 앞 src/app/, 없으면 맨 앞 app/ (Codex #438: 그 뒤의 app 폴더는 URL 조각이다. 앞쪽 접두는 가장 짧게)
    private static final Pattern NEXT_SRC_APP_ROUTE =
            Pattern.compile("(?:^|.*?/)src/app/((?:.+/)?)route\\.(?:js|mjs|ts)");
    private static final Pattern NEXT_APP_ROUTE =
            Pattern.compile("(?:^|.*?/)app/((?:.+/)?)route\\.(?:js|mjs|ts)");
    private static final String METHODS = "GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS";
    private static final Pattern NEXT_EXPORT =
            Pattern.compile(
                    "\\bexport\\s+(?:(?:async\\s+)?function\\s*\\*?\\s*|(?:const|let|var)\\s+)("
                            + METHODS
                            + ")(?![\\w$])");
    private static final Pattern REQ_METHOD_LEFT =
            Pattern.compile(
                    "(?<![\\w$.])(?:req|request)\\s*\\.\\s*method\\s*===?\\s*['\"]("
                            + METHODS
                            + ")['\"]");
    private static final Pattern REQ_METHOD_RIGHT =
            Pattern.compile(
                    "['\"]("
                            + METHODS
                            + ")['\"]\\s*===?\\s*(?:req|request)\\s*\\.\\s*method(?![\\w$])");
    private static final Pattern SWITCH_METHOD =
            Pattern.compile("\\bswitch\\s*\\(\\s*(?:req|request)\\s*\\.\\s*method\\s*\\)");
    private static final Pattern CASE_METHOD =
            Pattern.compile("\\bcase\\s*['\"](" + METHODS + ")['\"]\\s*:");

    private static final Pattern EXPRESS_IMPORT =
            Pattern.compile(
                    "require\\s*\\(\\s*['\"]express['\"]\\s*\\)|\\bfrom\\s*['\"]express['\"]");
    private static final Pattern EXPRESS_RECEIVER =
            Pattern.compile(
                    "\\b(?:const|let|var)\\s+([A-Za-z_$][\\w$]*)\\s*=\\s*(?:express\\s*\\(\\s*\\)|(?:express\\s*\\.\\s*)?Router\\s*\\()");
    private static final Pattern EXPRESS_CALL =
            Pattern.compile(
                    "(?<![\\w$.])([A-Za-z_$][\\w$]*)\\s*\\.\\s*(get|post|put|patch|delete|all|use)\\s*\\(\\s*(['\"`])");
    private static final Pattern IDENT = Pattern.compile("[A-Za-z_$][\\w$]*");
    private static final Pattern EXPRESS_PARAM =
            Pattern.compile(":([A-Za-z_$][\\w$]*)(?:\\([^)/]*\\))?\\??");
    private static final Pattern NEXT_PARAM = Pattern.compile("\\[([^\\].]+)\\]");

    /**
     * catch-all {@code [...slug]}·선택 catch-all {@code [[...slug]]}: 여러 세그먼트(0개 이상)라 {@code
     * {*slug}}로 둔다.
     */
    private static final Pattern NEXT_CATCH_ALL =
            Pattern.compile("\\[\\[?\\.\\.\\.([^\\]]+)\\]\\]?");

    private JsApiRoutes() {}

    /** 라우트를 볼 수 있는 JS·TS 파일인가. */
    public static boolean supports(String path) {
        return path != null && JS_FILE.matcher(path).matches();
    }

    /** controller로 볼 파일: Next API 경로이거나 Express 라우트가 하나라도 있다 (content가 null이면 경로만 본다). */
    public static boolean isRouteFile(String path, String content) {
        if (!supports(path)) {
            return false;
        }
        if (NEXT_PAGES_API.matcher(path).matches() || NEXT_APP_ROUTE.matcher(path).matches()) {
            return true;
        }
        return content != null && !express(content).isEmpty();
    }

    /** 파일의 라우트 (찾은 순서, 중복 제거). */
    public static List<Route> detect(String path, String content) {
        if (!supports(path) || content == null) {
            return List.of();
        }
        Set<Route> routes = new LinkedHashSet<>();
        Matcher pages = NEXT_PAGES_API.matcher(path);
        Matcher app = NEXT_SRC_APP_ROUTE.matcher(path);
        if (!app.matches()) {
            app = NEXT_APP_ROUTE.matcher(path);
        }
        if (pages.matches()) {
            routes.addAll(
                    nextPages(
                            nextPath(pages.group(1), true),
                            strip(content, false),
                            strip(content, true)));
        } else if (app.matches()) {
            String masked = strip(content, true);
            Matcher m = NEXT_EXPORT.matcher(masked);
            while (m.find()) {
                routes.add(new Route(m.group(1), nextPath(app.group(1), false)));
            }
        } else {
            routes.addAll(express(content));
        }
        return List.copyOf(routes);
    }

    /**
     * Next pages API의 method 분기. 비교하는 method 문자열은 code(문자열 보존)에서 읽고, {@code req.method}·비교
     * 연산자·{@code case}는 masked(문자열을 지운 원문, 위치 같음)에서도 그대로인 코드일 때만 센다 (문자열에 적힌 예제는 분기가 아니다, Codex
     * #438).
     */
    private static List<Route> nextPages(String path, String code, String masked) {
        Set<String> methods = new LinkedHashSet<>();
        Matcher left = REQ_METHOD_LEFT.matcher(code);
        while (left.find()) {
            if (inCode(code, masked, left.start(), left.start(1) - 1)) {
                methods.add(left.group(1));
            }
        }
        Matcher right = REQ_METHOD_RIGHT.matcher(code);
        while (right.find()) {
            if (inCode(code, masked, right.end(1) + 1, right.end())) {
                methods.add(right.group(1));
            }
        }
        Matcher sw = SWITCH_METHOD.matcher(masked);
        while (sw.find()) {
            methods.addAll(switchCases(code, masked, sw.end()));
        }
        if (methods.isEmpty()) {
            methods.add("GET");
        }
        return methods.stream().map(method -> new Route(method, path)).toList();
    }

    /**
     * {@code switch (req.method)} 바로 뒤 본문의 직속 {@code case 'X':}만 (Codex #438: 같은 파일의 다른 switch·안쪽
     * switch의 case는 method가 아니다). 괄호 깊이는 문자열·주석을 지운 masked로 센다.
     */
    private static List<String> switchCases(String code, String masked, int afterParen) {
        int open = afterParen;
        while (open < masked.length() && Character.isWhitespace(masked.charAt(open))) {
            open++;
        }
        if (open >= masked.length() || masked.charAt(open) != '{') {
            return List.of();
        }
        List<String> methods = new ArrayList<>();
        int depth = 0;
        for (int i = open; i < masked.length(); i++) {
            char c = masked.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                if (--depth == 0) {
                    break;
                }
            } else if (depth == 1
                    && c == 'c'
                    && (i == 0 || !isIdentPart(masked.charAt(i - 1)))
                    && masked.startsWith("case", i)) {
                Matcher m = CASE_METHOD.matcher(code).region(i, code.length());
                if (m.lookingAt()) {
                    methods.add(m.group(1));
                }
            }
        }
        return methods;
    }

    private static boolean isIdentPart(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '$';
    }

    /** code의 [from, to) 구간이 문자열 밖 코드다 (문자열을 지운 masked와 같다). 여는 따옴표는 masked에도 남는다. */
    private static boolean inCode(String code, String masked, int from, int to) {
        return from >= 0
                && to <= code.length()
                && code.regionMatches(from, masked, from, to - from);
    }

    /**
     * {@code api/todos/[id]} → {@code /api/todos/{id}}. route group {@code (x)}는 뺀다. 끝 {@code
     * index}는 pages의 {@code index.ts} 파일일 때만 뺀다 (app 라우터의 {@code index} 폴더는 URL 조각 {@code /index}다,
     * Codex #438).
     */
    private static String nextPath(String dir, boolean pages) {
        List<String> segments = new ArrayList<>();
        for (String segment : dir.split("/")) {
            if (segment.isEmpty() || (segment.startsWith("(") && segment.endsWith(")"))) {
                continue;
            }
            // catch-all은 여러 세그먼트를 받는다 (ApiPathMatcher {*name}, Codex #438)
            String converted = NEXT_CATCH_ALL.matcher(segment).replaceAll("{*$1}");
            segments.add(NEXT_PARAM.matcher(converted).replaceAll("{$1}"));
        }
        if (pages && !segments.isEmpty() && segments.getLast().equals("index")) {
            segments.removeLast();
        }
        return "/" + String.join("/", segments);
    }

    private static List<Route> express(String content) {
        String code = strip(content, false);
        if (!EXPRESS_IMPORT.matcher(code).find()) {
            return List.of();
        }
        String masked = strip(content, true);
        Set<String> receivers = new HashSet<>();
        Matcher r = EXPRESS_RECEIVER.matcher(masked);
        while (r.find()) {
            receivers.add(r.group(1));
        }
        if (receivers.isEmpty()) {
            return List.of();
        }
        record Call(String receiver, String verb, String path) {}
        List<Call> calls = new ArrayList<>();
        Map<String, Set<Mount>> mounts = new HashMap<>();
        Matcher m = EXPRESS_CALL.matcher(masked);
        while (m.find()) {
            String receiver = m.group(1);
            if (!receivers.contains(receiver)) {
                continue;
            }
            int open = m.end() - 1;
            int close = masked.indexOf(m.group(3), open + 1);
            if (close < 0) {
                continue;
            }
            String path = code.substring(open + 1, close);
            if (!path.startsWith("/") || path.contains("${")) {
                continue;
            }
            String verb = m.group(2);
            if (verb.equals("use")) {
                int i = skipSpace(masked, close + 1);
                if (i < masked.length() && masked.charAt(i) == ',') {
                    Matcher id = IDENT.matcher(masked);
                    id.region(skipSpace(masked, i + 1), masked.length());
                    if (id.lookingAt()) {
                        int after = skipSpace(masked, id.end());
                        if (after < masked.length() && ",)".indexOf(masked.charAt(after)) >= 0) {
                            mounts.computeIfAbsent(id.group(), k -> new LinkedHashSet<>())
                                    .add(new Mount(receiver, path));
                        }
                    }
                }
                continue;
            }
            calls.add(new Call(receiver, verb, path));
        }
        List<Route> routes = new ArrayList<>();
        for (Call call : calls) {
            String method =
                    call.verb().equals("all") ? "ANY" : call.verb().toUpperCase(Locale.ROOT);
            String path = prefix(call.receiver(), mounts, 0) + call.path();
            routes.add(new Route(method, EXPRESS_PARAM.matcher(path).replaceAll("{$1}")));
        }
        return routes;
    }

    /** 붙인 쪽과 접두. */
    private record Mount(String by, String path) {}

    /** 이 이름이 같은 파일에서 한 곳에만 붙었으면 붙인 쪽의 접두 + 그 접두, 아니면(안 붙었거나 여러 곳) 빈 문자열. 순환·깊은 중첩은 접두 없이 둔다. */
    private static String prefix(String receiver, Map<String, Set<Mount>> mounts, int depth) {
        Set<Mount> found = mounts.get(receiver);
        if (found == null || found.size() != 1 || depth > 4) {
            return "";
        }
        Mount mount = found.iterator().next();
        return prefix(mount.by(), mounts, depth + 1) + mount.path();
    }

    private static int skipSpace(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
        return i;
    }

    /**
     * 주석을 공백으로 바꾼 원문 (길이·줄 위치 그대로). {@code maskStrings}면 문자열·템플릿 리터럴 안도 공백으로 바꾸고 따옴표만 남긴다. 정규식 리터럴은
     * 따로 보지 않는다 (라우트 파일에서 드물고, 틀려도 라우트를 덜 찾을 뿐이다).
     */
    static String strip(String src, boolean maskStrings) {
        char[] out = src.toCharArray();
        int i = 0;
        int n = src.length();
        while (i < n) {
            char c = src.charAt(i);
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
                while (i < n && src.charAt(i) != '\n') {
                    out[i++] = ' ';
                }
            } else if (c == '/' && i + 1 < n && src.charAt(i + 1) == '*') {
                int end = src.indexOf("*/", i + 2);
                end = end < 0 ? n : end + 2;
                for (; i < end; i++) {
                    if (out[i] != '\n') {
                        out[i] = ' ';
                    }
                }
            } else if (c == '\'' || c == '"' || c == '`') {
                i++;
                while (i < n && src.charAt(i) != c) {
                    if (src.charAt(i) == '\\' && i + 1 < n) {
                        if (maskStrings) {
                            out[i] = ' ';
                        }
                        i++;
                    } else if (c != '`' && src.charAt(i) == '\n') {
                        break;
                    }
                    if (maskStrings && out[i] != '\n') {
                        out[i] = ' ';
                    }
                    i++;
                }
                i++;
            } else {
                i++;
            }
        }
        return new String(out);
    }
}
