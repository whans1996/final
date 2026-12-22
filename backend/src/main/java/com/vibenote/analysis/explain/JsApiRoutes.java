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
 * 파일의 {@code app.use('/p', router)} 접두를 합치고, #436부터 {@link #detectAll}은 다른 파일이 {@code
 * require}·{@code import}한 라우터에 붙인 {@code app.use('/p', todos)} 접두도 합친다), Next pages {@code
 * pages/api/**}, Next app {@code app/**}/route.ts}의 export한 method 함수.
 *
 * <p>틀린 API를 만들지 않는 쪽으로 좁게 본다: Express는 그 파일이 {@code express}를 불러오고 {@code express()}·{@code
 * Router()}로 만든 이름의 호출만, 경로는 {@code /}로 시작하는 문자열 리터럴만(템플릿 {@code ${}} 제외) 본다. 주석과 문자열 안은 보지 않는다.
 */
public final class JsApiRoutes {

    /** 찾은 라우트 하나. path는 정규화 전({@code :id}는 {@code {id}}로 바꾼 뒤). */
    public record Route(String method, String path) {}

    /** {@link #detectAll} 입력 파일 하나. */
    public record Source(String path, String content) {}

    /**
     * {@link #detectAll}이 찾은 라우트 (#436).
     *
     * @param prefixKnown 접두를 정했다. Express {@code Router()}가 같은 파일·다른 파일 어디에도 한 곳에만 붙지 않았으면(안 붙었거나
     *     여러 곳) false이고 경로는 접두 없이 둔다. 구조 그래프는 이 라우트를 HTTP 간선 후보로 쓰지 않는다
     */
    public record Found(Route route, boolean prefixKnown) {}

    // 붙일 라우터를 불러온 이름: const todos = require('./routes/todos') · import todos from './routes/todos'
    private static final Pattern REQUIRE_BINDING =
            Pattern.compile(
                    "\\b(?:const|let|var)\\s+([A-Za-z_$][\\w$]*)\\s*=\\s*require\\s*\\(\\s*(['\"])(\\.{1,2}/[^'\"]*)\\2\\s*\\)");
    private static final Pattern IMPORT_BINDING =
            Pattern.compile(
                    "\\bimport\\s+([A-Za-z_$][\\w$]*)\\s+from\\s*(['\"])(\\.{1,2}/[^'\"]*)\\2");
    private static final Pattern INLINE_REQUIRE =
            Pattern.compile("require\\s*\\(\\s*(['\"])(\\.{1,2}/[^'\"]*)\\1\\s*\\)");
    private static final List<String> RESOLVE_SUFFIXES =
            List.of(
                    "",
                    ".js",
                    ".ts",
                    ".mjs",
                    ".cjs",
                    ".jsx",
                    ".tsx",
                    "/index.js",
                    "/index.ts",
                    "/index.mjs",
                    "/index.cjs");
    private static final int MOUNT_DEPTH = 4;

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
    // 2번 그룹이 있으면 Router()다 (접두를 다른 파일에서 받을 수 있다, #436)
    private static final Pattern EXPRESS_RECEIVER =
            Pattern.compile(
                    "\\b(?:const|let|var)\\s+([A-Za-z_$][\\w$]*)\\s*=\\s*(?:express\\s*\\(\\s*\\)|((?:express\\s*\\.\\s*)?Router)\\s*\\()");
    private static final Pattern EXPRESS_CALL =
            Pattern.compile(
                    "(?<![\\w$.])([A-Za-z_$][\\w$]*)\\s*\\.\\s*(get|post|put|patch|delete|all|use)\\s*\\(\\s*(['\"`])");
    private static final Pattern IDENT = Pattern.compile("[A-Za-z_$][\\w$]*");
    // 경로 없이 붙이기: app.use(router) · app.use(require('./x')) (리뷰: 접두 ""로 정해진다)
    private static final Pattern EXPRESS_USE_BARE =
            Pattern.compile("(?<![\\w$.])([A-Za-z_$][\\w$]*)\\s*\\.\\s*use\\s*\\(\\s*");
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
        if (content == null) {
            return false;
        }
        Express e = parse(content);
        // 라우터를 다른 파일에서 불러와 붙이기만 하는 진입 파일(app.js)도 라우트 파일이다 (#436)
        return e != null && (!e.calls().isEmpty() || !e.external().isEmpty());
    }

    /** Next.js App Router의 {@code route.ts}인지 (AS-1 AC6). export한 함수 이름이 곧 HTTP method다. */
    public static boolean isNextAppRoute(String path) {
        return NEXT_APP_ROUTE.matcher(path).matches();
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
            Express e = parse(content);
            if (e != null) {
                e.calls().forEach(call -> routes.add(e.route(call, "")));
            }
        }
        return List.copyOf(routes);
    }

    /**
     * 파일 여럿의 라우트 (#436). 파일마다 {@link #detect}와 같고, Express {@code Router()}로 만든 라우터가 같은 파일에서 붙지
     * 않았으면 다른 파일의 {@code x.use('/p', 이름)}에서 접두를 찾는다. 이름은 그 파일이 상대 경로로 {@code require}·{@code
     * import}한 것(또는 {@code use('/p', require('./x'))})이고, 경로는 입력 파일 중 확장자·{@code index}를 붙여 맞는 것이다.
     * 한 파일에 붙지 않은 라우터가 하나이고 붙인 곳의 접두가 하나로 정해질 때만 붙인다 (붙인 쪽이 다시 다른 파일에 붙은 라우터면 이어 붙인다).
     *
     * @return 입력과 같은 순서의 파일별 라우트
     */
    public static List<List<Found>> detectAll(List<Source> sources) {
        List<Express> parsed = new ArrayList<>();
        Map<String, Integer> byPath = new HashMap<>();
        for (int i = 0; i < sources.size(); i++) {
            Source source = sources.get(i);
            boolean express =
                    supports(source.path())
                            && source.content() != null
                            && !NEXT_PAGES_API.matcher(source.path()).matches()
                            && !NEXT_APP_ROUTE.matcher(source.path()).matches();
            parsed.add(express ? parse(source.content()) : null);
            byPath.putIfAbsent(source.path(), i);
        }
        // 다른 파일에서 붙인 곳: 대상 파일 → (붙인 파일, 붙인 이름, 경로)
        Map<Integer, List<int[]>> mountedBy = new HashMap<>();
        List<List<ExternalMount>> externals = new ArrayList<>();
        for (int i = 0; i < sources.size(); i++) {
            Express e = parsed.get(i);
            List<ExternalMount> list = e == null ? List.of() : e.external();
            externals.add(list);
            for (int k = 0; k < list.size(); k++) {
                Integer target = resolve(sources.get(i).path(), list.get(k).specifier(), byPath);
                if (target != null && target != i && parsed.get(target) != null) {
                    mountedBy.computeIfAbsent(target, t -> new ArrayList<>()).add(new int[] {i, k});
                }
            }
        }
        Map<Integer, String> memo = new HashMap<>();
        List<List<Found>> out = new ArrayList<>();
        for (int i = 0; i < sources.size(); i++) {
            Express e = parsed.get(i);
            if (e == null) {
                out.add(
                        detect(sources.get(i).path(), sources.get(i).content()).stream()
                                .map(route -> new Found(route, true))
                                .toList());
                continue;
            }
            Set<Found> found = new LinkedHashSet<>();
            for (Call call : e.calls()) {
                Chain chain = e.chain(call.receiver());
                String outer = "";
                boolean known = chain.known();
                if (known && e.routers().contains(chain.root())) {
                    String external = externalPrefix(i, parsed, externals, mountedBy, memo, 0);
                    known = external != null;
                    outer = known ? external : "";
                }
                found.add(new Found(e.route(call, outer), known));
            }
            out.add(List.copyOf(found));
        }
        return out;
    }

    /** 파일 i의 붙지 않은 라우터가 다른 파일에서 받는 접두. 정하지 못하면 null. */
    private static String externalPrefix(
            int i,
            List<Express> parsed,
            List<List<ExternalMount>> externals,
            Map<Integer, List<int[]>> mountedBy,
            Map<Integer, String> memo,
            int depth) {
        if (memo.containsKey(i)) {
            return memo.get(i);
        }
        Express target = parsed.get(i);
        List<int[]> mounts = mountedBy.getOrDefault(i, List.of());
        String result = null;
        if (depth <= MOUNT_DEPTH && target.unmountedRouters() == 1 && !mounts.isEmpty()) {
            Set<String> prefixes = new LinkedHashSet<>();
            for (int[] m : mounts) {
                Express by = parsed.get(m[0]);
                ExternalMount mount = externals.get(m[0]).get(m[1]);
                Chain chain = by.chain(mount.by());
                String outer = null;
                if (chain.known()) {
                    outer =
                            by.routers().contains(chain.root())
                                    ? externalPrefix(
                                            m[0], parsed, externals, mountedBy, memo, depth + 1)
                                    : "";
                }
                prefixes.add(outer == null ? null : outer + chain.prefix() + mount.path());
            }
            if (prefixes.size() == 1 && !prefixes.contains(null)) {
                result = prefixes.iterator().next();
            }
        }
        memo.put(i, result);
        return result;
    }

    /** 상대 경로 import를 입력 파일 경로로. 없으면 null. */
    private static Integer resolve(String from, String specifier, Map<String, Integer> byPath) {
        int slash = from.lastIndexOf('/');
        List<String> parts =
                new ArrayList<>(
                        slash < 0 ? List.of() : List.of(from.substring(0, slash).split("/")));
        for (String segment : specifier.split("/")) {
            if (segment.isEmpty() || segment.equals(".")) {
                continue;
            }
            if (segment.equals("..")) {
                if (parts.isEmpty()) {
                    return null;
                }
                parts.removeLast();
            } else {
                parts.add(segment);
            }
        }
        String base = String.join("/", parts);
        for (String suffix : RESOLVE_SUFFIXES) {
            Integer index = byPath.get(base + suffix);
            if (index != null) {
                return index;
            }
        }
        return null;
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

    private record Call(String receiver, String verb, String path) {}

    /** 다른 파일에서 불러온 라우터를 이 파일의 {@code by}에 {@code path}로 붙임 (#436). */
    private record ExternalMount(String by, String path, String specifier) {}

    /** 같은 파일 안 접두 사슬: 맨 바깥 이름(root)과 합친 접두. 여러 곳에 붙었거나 너무 깊으면 known=false. */
    private record Chain(String root, String prefix, boolean known) {}

    /** 붙인 쪽과 접두. */
    private record Mount(String by, String path) {}

    /** Express 파일 하나를 읽은 결과. */
    private record Express(
            Set<String> routers,
            List<Call> calls,
            Map<String, Set<Mount>> mounts,
            List<ExternalMount> external) {

        Route route(Call call, String outer) {
            String method =
                    call.verb().equals("all") ? "ANY" : call.verb().toUpperCase(Locale.ROOT);
            String path = outer + chain(call.receiver()).prefix() + call.path();
            return new Route(method, EXPRESS_PARAM.matcher(path).replaceAll("{$1}"));
        }

        Chain chain(String receiver) {
            String prefix = "";
            String current = receiver;
            for (int depth = 0; ; depth++) {
                Set<Mount> found = mounts.get(current);
                if (found == null) {
                    return new Chain(current, prefix, true);
                }
                if (found.size() != 1 || depth > MOUNT_DEPTH) {
                    return new Chain(current, prefix, false);
                }
                Mount mount = found.iterator().next();
                prefix = mount.path() + prefix;
                current = mount.by();
            }
        }

        /** 같은 파일에서 붙지 않은 Router() 수 (다른 파일의 접두를 받을 후보). */
        long unmountedRouters() {
            return routers.stream().filter(r -> !mounts.containsKey(r)).count();
        }
    }

    /** express를 불러오지 않았거나 express()·Router()로 만든 이름이 없으면 null. */
    private static Express parse(String content) {
        String code = strip(content, false);
        if (!EXPRESS_IMPORT.matcher(code).find()) {
            return null;
        }
        String masked = strip(content, true);
        Set<String> receivers = new HashSet<>();
        Set<String> routers = new HashSet<>();
        Matcher r = EXPRESS_RECEIVER.matcher(masked);
        while (r.find()) {
            receivers.add(r.group(1));
            if (r.group(2) != null) {
                routers.add(r.group(1));
            }
        }
        if (receivers.isEmpty()) {
            return null;
        }
        Map<String, String> imported = new HashMap<>();
        for (Pattern binding : List.of(REQUIRE_BINDING, IMPORT_BINDING)) {
            Matcher b = binding.matcher(code);
            while (b.find()) {
                // 문자열 안의 예제가 아니라 코드다 (masked에서도 시작 글자가 그대로)
                if (masked.charAt(b.start()) == code.charAt(b.start())) {
                    imported.putIfAbsent(b.group(1), b.group(3));
                }
            }
        }
        List<Call> calls = new ArrayList<>();
        Map<String, Set<Mount>> mounts = new HashMap<>();
        List<ExternalMount> external = new ArrayList<>();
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
                    int arg = skipSpace(masked, i + 1);
                    Matcher id = IDENT.matcher(masked);
                    id.region(arg, masked.length());
                    Matcher inline = INLINE_REQUIRE.matcher(code).region(arg, code.length());
                    if (inline.lookingAt()) {
                        int after = skipSpace(masked, inline.end());
                        if (after < masked.length() && ",)".indexOf(masked.charAt(after)) >= 0) {
                            external.add(new ExternalMount(receiver, path, inline.group(2)));
                        }
                    } else if (id.lookingAt()) {
                        int after = skipSpace(masked, id.end());
                        if (after < masked.length() && ",)".indexOf(masked.charAt(after)) >= 0) {
                            mounts.computeIfAbsent(id.group(), k -> new LinkedHashSet<>())
                                    .add(new Mount(receiver, path));
                            String specifier = imported.get(id.group());
                            if (specifier != null && !receivers.contains(id.group())) {
                                external.add(new ExternalMount(receiver, path, specifier));
                            }
                        }
                    }
                }
                continue;
            }
            calls.add(new Call(receiver, verb, path));
        }
        Matcher bare = EXPRESS_USE_BARE.matcher(masked);
        while (bare.find()) {
            String receiver = bare.group(1);
            int arg = bare.end();
            if (!receivers.contains(receiver)) {
                continue;
            }
            Matcher inline = INLINE_REQUIRE.matcher(code).region(arg, code.length());
            Matcher id = IDENT.matcher(masked).region(arg, masked.length());
            if (inline.lookingAt()) {
                if (closesArgs(masked, inline.end())) {
                    external.add(new ExternalMount(receiver, "", inline.group(2)));
                }
            } else if (id.lookingAt()
                    && !id.group().equals("require")
                    && closesArgs(masked, id.end())) {
                mounts.computeIfAbsent(id.group(), k -> new LinkedHashSet<>())
                        .add(new Mount(receiver, ""));
                String specifier = imported.get(id.group());
                if (specifier != null && !receivers.contains(id.group())) {
                    external.add(new ExternalMount(receiver, "", specifier));
                }
            }
        }
        return new Express(routers, calls, mounts, external);
    }

    /** i 뒤(공백 건너뜀)가 인자 끝 {@code ,}·{@code )}인가. */
    private static boolean closesArgs(String masked, int i) {
        int after = skipSpace(masked, i);
        return after < masked.length() && ",)".indexOf(masked.charAt(after)) >= 0;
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
