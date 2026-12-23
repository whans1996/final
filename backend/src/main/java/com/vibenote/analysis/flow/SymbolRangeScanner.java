package com.vibenote.analysis.flow;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * FE {@code frontend/src/utils/symbolRange.js}(U-1a)의 규칙을 그대로 옮긴 symbol → 줄 범위 근사 (WP-5 AC1). 파서가
 * 아니라 주석·문자열(JS 계열은 정규식 리터럴도)을 같은 길이의 공백으로 지운 뒤 정규식과 괄호 짝으로 찾는다. 두 구현이 같은 입력에 같은 범위를 내는지는 공용
 * fixture ({@code src/test/resources/symbols/})로 본다. FE를 고치면 여기도 고친다.
 *
 * <p>Java는 {@link SymbolLocator}가 JavaParser로 먼저 찾고, 파싱에 실패할 때만 이 규칙을 쓴다.
 */
final class SymbolRangeScanner {

    private static final Pattern IDENT = Pattern.compile("[A-Za-z_$][\\w$]*");
    private static final Set<String> JS_EXT = Set.of("js", "mjs", "ts", "vue", "jsx", "tsx");

    /** JSX 요소를 지울 확장자 (#432). 그 밖의 JS 계열에서 {@code <}는 비교·제네릭이다. */
    private static final Set<String> JSX_EXT = Set.of("jsx", "tsx");

    private static final String XML_TAGS = "select|insert|update|delete|sql|resultMap";
    // Java에서 `키워드 create(`는 호출이다
    private static final Set<String> JAVA_CALL_WORDS =
            Set.of("new", "return", "throw", "else", "case", "yield", "await");
    private static final Pattern JAVA_THROWS =
            Pattern.compile("throws\\s+[\\w$.]+(?:\\s*,\\s*[\\w$.]+)*");
    private static final int JS_PREFIX_MAX = 200;
    private static final int REGEX_MAX = 200;
    private static final int RETURN_TYPE_MAX = 2000;
    private static final int RETURN_TYPE_DEPTH = 8;
    private static final Set<String> REGEX_AFTER_WORDS =
            Set.of(
                    "return",
                    "typeof",
                    "instanceof",
                    "in",
                    "new",
                    "delete",
                    "void",
                    "throw",
                    "case",
                    "do",
                    "else",
                    "yield");
    private static final Pattern JS_METHOD_PREFIX =
            Pattern.compile(
                    "[ \\t]*(?:(?:async|static|public|private|protected|readonly|override|get|set)["
                            + " \\t]+)*\\*?[ \\t]*");
    private static final Pattern JS_SINGLE_ARROW = Pattern.compile("[A-Za-z_$][\\w$]*\\s*=>");
    private static final Pattern SCRIPT_OPEN =
            Pattern.compile("<script\\b[^<>]{0,2000}>", Pattern.CASE_INSENSITIVE);
    private static final Pattern SCRIPT_CLOSE =
            Pattern.compile("</script\\s*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern XML_COMMENT = Pattern.compile("<!--[\\s\\S]*?(?:-->|\\z)");

    /** symbol을 나눈 것. owner는 끝에서 두 번째 이름 (없으면 null). */
    record Parts(String name, String owner, boolean single) {}

    private SymbolRangeScanner() {}

    /** FE {@code findSymbolRange}와 같다. 80줄 자르기는 {@link SymbolLocator}가 한다. */
    static SymbolRange find(String content, Parts parts, String ext) {
        if (ext.equals("xml")) {
            return findXml(content, parts.name());
        }
        if (ext.equals("java") || JS_EXT.contains(ext)) {
            return new Scan(content, ext).findCode(parts);
        }
        return null;
    }

    /** 선언 목록에서 뺄 이름: 제어문·연산자 키워드 (메서드 축약 모양 {@code if (x) {}}을 선언으로 보지 않게). */
    private static final Set<String> NOT_DECL_NAMES =
            Set.of(
                    "if",
                    "for",
                    "while",
                    "switch",
                    "catch",
                    "with",
                    "do",
                    "else",
                    "try",
                    "finally",
                    "return",
                    "throw",
                    "new",
                    "typeof",
                    "void",
                    "delete",
                    "await",
                    "yield",
                    "function",
                    "class",
                    "synchronized",
                    "super",
                    "this",
                    "import",
                    "export",
                    "case",
                    "default",
                    "in",
                    "of",
                    "instanceof");

    /**
     * JS 계열·Java 파일의 함수·메서드 선언 목록 (WP-5 AC16). 그 밖의 확장자는 빈 목록이다. .jsx·.tsx는 JSX 요소를 지운 뒤 JS·TS 규칙으로
     * 찾는다 (Codex #438 P1, #432: 흐름 단계 줄 범위도 FE와 같은 fixture로 검증해 지원한다).
     */
    static List<FileSymbol> list(String content, String ext, int max) {
        if (ext.equals("java") || JS_EXT.contains(ext)) {
            return new Scan(content, ext).list(max);
        }
        return List.of();
    }

    static boolean supports(String ext) {
        return ext.equals("xml") || ext.equals("java") || JS_EXT.contains(ext);
    }

    static Parts split(String symbol) {
        String trimmed = symbol.strip().replaceFirst("(?s)\\(.*\\)\\s*$", "");
        List<String> parts = new ArrayList<>();
        for (String p : trimmed.split("::|#|\\.")) {
            if (!p.isEmpty()) {
                parts.add(p);
            }
        }
        if (parts.isEmpty()) {
            return null;
        }
        String name = parts.getLast();
        if (!IDENT.matcher(name).matches()) {
            return null;
        }
        String owner =
                parts.size() >= 2 && IDENT.matcher(parts.get(parts.size() - 2)).matches()
                        ? parts.get(parts.size() - 2)
                        : null;
        return new Parts(name, owner, parts.size() == 1);
    }

    static String extension(String path) {
        String base = path.substring(Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\')) + 1);
        int dot = base.lastIndexOf('.');
        return dot < 0 ? "" : base.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    // ---------- 글자 판별 (JS 정규식 \w·\s와 같게) ----------

    static boolean isWordChar(char c) {
        return (c >= 'a' && c <= 'z')
                || (c >= 'A' && c <= 'Z')
                || (c >= '0' && c <= '9')
                || c == '_'
                || c == '$';
    }

    static boolean isSpace(char c) {
        return c == ' '
                || c == '\t'
                || c == '\n'
                || c == '\r'
                || c == '\u000b'
                || c == '\f'
                || c == '\u00a0'
                || c == '\ufeff'
                || c == '\u2028'
                || c == '\u2029'
                || Character.getType(c) == Character.SPACE_SEPARATOR;
    }

    /** 범위 밖이면 0 (JS의 undefined처럼 어떤 비교에도 맞지 않는다). */
    private static char at(CharSequence s, int i) {
        return i >= 0 && i < s.length() ? s.charAt(i) : '\0';
    }

    private static void blank(char[] chars, int from, int to) {
        for (int k = Math.max(0, from); k < to && k < chars.length; k++) {
            if (chars[k] != '\n' && chars[k] != '\r') {
                chars[k] = ' ';
            }
        }
    }

    // ---------- 지우기 (주석·문자열 → 공백) ----------

    static String maskCode(String src, boolean jsRegex) {
        return maskCode(src, jsRegex, false);
    }

    /**
     * 주석·문자열(JS 계열은 정규식 리터럴도)을 공백으로 지운다. {@code jsx}면 식이 올 자리의 {@code <태그}부터 짝이 맞는 닫는 태그까지 JSX 요소를
     * 통째로 지운다 (#432, FE {@code maskCode}와 같다): JSX 글의 {@code '}(Don't)·{@code {'}'}}가 문자열·블록 판정을
     * 흔들지 않게. 한 번 읽지 못하면 그 파일은 예전처럼 둔다.
     */
    static String maskCode(String src, boolean jsRegex, boolean jsx) {
        char[] out = src.toCharArray();
        int n = src.length();
        boolean jsxOk = jsx;
        int i = 0;
        boolean regexOk = true;
        int noRegexBefore = -1;
        boolean afterDot = false;
        while (i < n) {
            char c = src.charAt(i);
            char d = at(src, i + 1);
            if (c == '/' && d == '/') {
                int j = src.indexOf('\n', i);
                int stop = j < 0 ? n : j;
                blank(out, i, stop);
                i = stop;
            } else if (c == '/' && d == '*') {
                int j = src.indexOf("*/", i + 2);
                int stop = j < 0 ? n : j + 2;
                blank(out, i, stop);
                i = stop;
            } else if (src.startsWith("\"\"\"", i)) {
                int j = src.indexOf("\"\"\"", i + 3);
                int stop = j < 0 ? n : j + 3;
                blank(out, i, stop);
                i = stop;
            } else if (c == '"' || c == '\'' || c == '`') {
                int j = i + 1;
                while (j < n) {
                    char e = src.charAt(j);
                    if (e == '\\') {
                        j += 2;
                    } else if (e == c) {
                        j++;
                        break;
                    } else if (e == '\n' && c != '`') {
                        break;
                    } else {
                        j++;
                    }
                }
                blank(out, i, j);
                i = j;
                regexOk = false;
            } else if (!jsRegex) {
                i++;
            } else if (isWordChar(c)) {
                int j = i;
                while (j < n && isWordChar(src.charAt(j))) {
                    j++;
                }
                String word = src.substring(i, j);
                // `o.in`·`o.delete`처럼 `.` 뒤 이름은 키워드가 아니라 속성이다
                regexOk = !afterDot && REGEX_AFTER_WORDS.contains(word);
                afterDot = false;
                i = j;
            } else if (c == '<' && regexOk && jsxOk && isJsxStart(d)) {
                int j = jsxEnd(src, i);
                if (j == NOT_JSX) {
                    i++;
                } else if (j < 0) {
                    jsxOk = false;
                    i++;
                } else {
                    blank(out, i, j);
                    i = j;
                    regexOk = false;
                }
            } else if (c == '/' && regexOk && i >= noRegexBefore) {
                int j = regexEnd(src, i);
                if (j < 0) {
                    noRegexBefore = -j;
                    i++;
                } else {
                    blank(out, i, j);
                    i = j;
                    regexOk = false;
                }
            } else {
                if (c != ' ' && c != '\t' && c != '\n' && c != '\r') {
                    regexOk = !(c == ')' || c == ']' || c == '.');
                    afterDot = c == '.';
                }
                i++;
            }
        }
        return new String(out);
    }

    // ---------- JSX (#432, FE symbolRange.js와 같은 규칙) ----------

    /** 제네릭이라 JSX가 아님 (읽기 실패 -1과 달리 그 파일의 JSX 지우기를 끄지 않는다). */
    private static final int NOT_JSX = -2;

    /** 중첩 상한. 넘으면 읽지 못한 것으로 보고 그 파일은 JSX 지우기를 끈다 (깊은 입력에서 스택이 넘치지 않게, 리뷰). */
    private static final int MAX_JSX_DEPTH = 200;

    private static final Pattern JSX_TAG = Pattern.compile("[A-Za-z_$][\\w$.:-]*");

    /** 식 안에서 JSX가 올 수 있는 앞 글자 (그 밖이면 {@code <}는 비교). */
    private static final String JSX_BEFORE = "({[,?:&|=>!";

    private static boolean isJsxStart(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || c == '>';
    }

    /** {@code <}에서 시작한 JSX 요소의 끝(닫는 {@code >} 다음). 제네릭이면 {@link #NOT_JSX}, 읽지 못하면 -1. */
    static int jsxEnd(String src, int i) {
        return jsxEnd(src, i, 0);
    }

    private static int jsxEnd(String src, int i, int depth) {
        if (depth > MAX_JSX_DEPTH) {
            return -1;
        }
        int n = src.length();
        int j = i + 1;
        if (at(src, j) == '>') {
            return jsxChildren(src, j + 1, depth);
        }
        Matcher tag = JSX_TAG.matcher(src).region(Math.min(j, n), n);
        if (!tag.lookingAt()) {
            return -1;
        }
        j = tag.end();
        // TSX 제네릭 화살표 `<T,>`·`<T extends U>`는 JSX가 아니다
        int k = skipSpace(src, j);
        if (at(src, k) == ',' || (src.startsWith("extends", k) && !isWordChar(at(src, k + 7)))) {
            return NOT_JSX;
        }
        // 타입 제네릭 `<T = X>`(이름 뒤 바로 `=`는 JSX 속성이 아니다)·`<T>(…)`(한 글자 대문자 타입 인자 뒤 매개변수)
        if (at(src, k) == '=') {
            return NOT_JSX;
        }
        if (at(src, k) == '>'
                && tag.group().length() == 1
                && Character.isUpperCase(tag.group().charAt(0))
                && at(src, skipSpace(src, k + 1)) == '(') {
            return NOT_JSX;
        }
        while (j < n) {
            char c = src.charAt(j);
            if (c == '/' && at(src, j + 1) == '>') {
                return j + 2;
            }
            if (c == '>') {
                return jsxChildren(src, j + 1, depth);
            }
            if (c == '"' || c == '\'') {
                int e = src.indexOf(c, j + 1);
                if (e < 0) {
                    return -1;
                }
                j = e + 1;
            } else if (c == '{') {
                j = jsxExprEnd(src, j, depth);
                if (j < 0) {
                    return -1;
                }
            } else if (c == '<') {
                return -1;
            } else {
                j++;
            }
        }
        return -1;
    }

    /** 여는 태그 뒤 자식들: 글은 건너뛰고 {@code {식}}·자식 요소를 읽은 뒤 닫는 태그 다음 오프셋. */
    private static int jsxChildren(String src, int j, int depth) {
        int n = src.length();
        while (j < n) {
            char c = src.charAt(j);
            if (c == '{') {
                j = jsxExprEnd(src, j, depth);
                if (j < 0) {
                    return -1;
                }
            } else if (c == '<') {
                if (at(src, j + 1) == '/') {
                    int e = src.indexOf('>', j + 2);
                    return e < 0 ? -1 : e + 1;
                }
                j = jsxEnd(src, j, depth + 1);
                if (j < 0) {
                    return -1;
                }
            } else {
                j++;
            }
        }
        return -1;
    }

    /** {@code {}에서 짝이 맞는 {@code }} 다음 오프셋. 문자열·주석을 건너뛰고 안의 JSX 요소도 읽는다. */
    private static int jsxExprEnd(String src, int j, int nest) {
        int n = src.length();
        int depth = 0;
        char prev = '{';
        for (int k = j; k < n; k++) {
            char c = src.charAt(k);
            if (c == '"' || c == '\'' || c == '`') {
                int e = k + 1;
                while (e < n && src.charAt(e) != c) {
                    e += src.charAt(e) == '\\' ? 2 : 1;
                }
                if (e >= n) {
                    return -1;
                }
                k = e;
                prev = c;
                continue;
            }
            if (c == '/' && at(src, k + 1) == '/') {
                int e = src.indexOf('\n', k);
                if (e < 0) {
                    return -1;
                }
                k = e;
                continue;
            }
            if (c == '/' && at(src, k + 1) == '*') {
                int e = src.indexOf("*/", k + 2);
                if (e < 0) {
                    return -1;
                }
                k = e + 1;
                continue;
            }
            if (c == '<'
                    && isJsxStart(at(src, k + 1))
                    && (JSX_BEFORE.indexOf(prev) >= 0
                            || prevToken(src, k).word().equals("return"))) {
                int e = jsxEnd(src, k, nest + 1);
                if (e < 0) {
                    return -1;
                }
                k = e - 1;
                prev = ')';
                continue;
            }
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return k + 1;
            }
            // FE `/\s/`와 같은 공백 판정 (리뷰 권장 3)
            if (!isSpace(c)) {
                prev = c;
            }
        }
        return -1;
    }

    /** 정규식 리터럴의 끝(플래그 다음). 줄이 끝나거나 REGEX_MAX를 넘으면 멈춘 자리를 음수로. */
    private static int regexEnd(String src, int i) {
        boolean inClass = false;
        int stop = Math.min(src.length(), i + REGEX_MAX);
        for (int j = i + 1; j < stop; j++) {
            char e = src.charAt(j);
            if (e == '\n' || e == '\r') {
                return -j;
            }
            if (e == '\\') {
                j++;
            } else if (inClass) {
                inClass = e != ']';
            } else if (e == '[') {
                inClass = true;
            } else if (e == '/') {
                j++;
                while (j < stop && Character.isLetter(src.charAt(j)) && src.charAt(j) < 128) {
                    j++;
                }
                return j;
            }
        }
        return -stop;
    }

    /** .vue는 {@code <script>} 블록 안만 남긴다. */
    static String onlyScript(String src) {
        char[] out = src.toCharArray();
        Matcher open = SCRIPT_OPEN.matcher(src);
        Matcher close = SCRIPT_CLOSE.matcher(src);
        int kept = 0;
        int from = 0;
        while (from <= src.length() && open.find(from)) {
            int bodyStart = open.end();
            blank(out, kept, bodyStart);
            if (!close.find(bodyStart)) {
                return new String(out);
            }
            kept = close.start();
            from = close.end();
        }
        blank(out, kept, src.length());
        return new String(out);
    }

    // ---------- 위치 계산 ----------

    /** 오프셋 → 줄 번호(1부터)와 n번째 줄 끝(다음 줄 시작) 오프셋. */
    static final class Lines {
        private final int[] starts;
        private final int length;

        Lines(String text) {
            List<Integer> list = new ArrayList<>();
            list.add(0);
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == '\n') {
                    list.add(i + 1);
                }
            }
            starts = list.stream().mapToInt(Integer::intValue).toArray();
            length = text.length();
        }

        int lineOf(int offset) {
            int lo = 0;
            int hi = starts.length - 1;
            while (lo < hi) {
                int mid = (lo + hi + 1) >> 1;
                if (starts[mid] <= offset) {
                    lo = mid;
                } else {
                    hi = mid - 1;
                }
            }
            return lo + 1;
        }

        int endOf(int n) {
            return n < starts.length ? starts[n] : length;
        }

        /** 선언 줄과 다음 3줄 (매개변수·본문 {@code {}를 찾는 범위). */
        int nearEnd(int idx) {
            return endOf(lineOf(idx) + 3);
        }
    }

    static int matchPair(String text, int open, char openChar, char closeChar, int limit) {
        int depth = 0;
        for (int i = open; i < limit && i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == openChar) {
                depth++;
            } else if (c == closeChar && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    static int skipSpace(String text, int i) {
        while (i < text.length() && isSpace(text.charAt(i))) {
            i++;
        }
        return i;
    }

    /** 앞 토큰. {@code has}가 false면 앞에 아무것도 없다. */
    record Prev(boolean has, char ch, int at, String word) {}

    static Prev prevToken(String text, int idx) {
        int i = idx - 1;
        int floor = Math.max(-1, idx - 1000);
        while (i > floor && isSpace(text.charAt(i))) {
            i--;
        }
        if (i < 0) {
            return new Prev(false, '\0', -1, "");
        }
        int j = i;
        while (j >= 0 && isWordChar(text.charAt(j))) {
            j--;
        }
        return new Prev(true, text.charAt(i), i, text.substring(j + 1, i + 1));
    }

    // ---------- Java·JS ----------

    /** 파일 하나를 훑는 상태 (FE의 typeScan). */
    private static final class Scan {
        private final String src;
        private final String masked;
        private final Lines lines;
        private final boolean isJava;
        private int failedBefore = -1;

        Scan(String content, String ext) {
            this.src = ext.equals("vue") ? onlyScript(content) : content;
            this.isJava = ext.equals("java");
            this.masked = maskCode(src, !isJava, JSX_EXT.contains(ext));
            this.lines = new Lines(masked);
        }

        SymbolRange findCode(Parts parts) {
            if (parts.single()) {
                SymbolRange type = typeLine(parts.name());
                return type != null ? type : findDecl(parts.name(), 0, masked.length());
            }
            int from = 0;
            int to = masked.length();
            int ownerAt = parts.owner() == null ? -1 : findType(parts.owner());
            if (ownerAt >= 0) {
                from = ownerAt;
                int open = masked.indexOf('{', ownerAt);
                int close = open < 0 ? -1 : matchPair(masked, open, '{', '}', masked.length());
                if (close >= 0) {
                    to = close;
                }
            }
            SymbolRange decl = findDecl(parts.name(), from, to);
            return decl != null ? decl : typeLine(parts.name());
        }

        /**
         * 파일의 함수·메서드 선언을 앞에서부터 max개까지 (WP-5 AC16). 이름마다 {@link #findDecl}과 같은 판정(javaBody·jsBody)을
         * 쓰고 제어문 키워드는 뺀다.
         */
        List<FileSymbol> list(int max) {
            List<FileSymbol> found = new ArrayList<>();
            Set<String> types = new java.util.HashSet<>();
            if (isJava) {
                Matcher t =
                        Pattern.compile("(?<![\\w$.])(?:class|enum|record)\\s+([A-Za-z_$][\\w$]*)")
                                .matcher(masked);
                while (t.find()) {
                    types.add(t.group(1));
                }
            }
            Matcher m = IDENT.matcher(masked);
            int pos = 0;
            while (found.size() < max && m.find(pos)) {
                pos = m.end();
                String name = m.group();
                int idx = m.start();
                if ((idx > 0
                                && (isWordChar(masked.charAt(idx - 1))
                                        || masked.charAt(idx - 1) == '.'))
                        || NOT_DECL_NAMES.contains(name)) {
                    continue;
                }
                Integer bodyOpen = isJava ? javaBody(idx, name) : jsBody(idx, name);
                if (bodyOpen == null) {
                    continue;
                }
                int start = lines.lineOf(idx);
                int close =
                        bodyOpen < 0 ? -1 : matchPair(masked, bodyOpen, '{', '}', masked.length());
                found.add(
                        new FileSymbol(
                                name,
                                kind(idx, name, types),
                                start,
                                close < 0 ? start : lines.lineOf(close)));
            }
            return found;
        }

        private FileSymbol.Kind kind(int idx, String name, Set<String> types) {
            if (isJava) {
                return types.contains(name) ? FileSymbol.Kind.CONSTRUCTOR : FileSymbol.Kind.METHOD;
            }
            if (name.equals("constructor")) {
                return FileSymbol.Kind.CONSTRUCTOR;
            }
            Prev prev = prevToken(masked, idx);
            boolean shorthand = at(masked, skipSpace(masked, idx + name.length())) == '(';
            boolean function = prev.word().equals("function") || prev.ch() == '*';
            return shorthand && !function ? FileSymbol.Kind.METHOD : FileSymbol.Kind.FUNCTION;
        }

        private SymbolRange typeLine(String name) {
            int at = findType(name);
            return at < 0 ? null : new SymbolRange(lines.lineOf(at), lines.lineOf(at));
        }

        private int findType(String name) {
            Matcher m =
                    Pattern.compile(
                                    "(?<![\\w$.])(?:@interface|class|interface|enum|record)\\s+"
                                            + Pattern.quote(name)
                                            + "(?![\\w$])")
                            .matcher(masked);
            return m.find() ? m.start() : -1;
        }

        private SymbolRange findDecl(String name, int from, int to) {
            Matcher m =
                    Pattern.compile("(?<![\\w$])" + Pattern.quote(name) + "(?![\\w$])")
                            .matcher(masked);
            int pos = from;
            while (pos <= masked.length() && m.find(pos) && m.start() < to) {
                pos = m.end();
                Integer bodyOpen = isJava ? javaBody(m.start(), name) : jsBody(m.start(), name);
                if (bodyOpen == null) {
                    continue;
                }
                int start = lines.lineOf(m.start());
                int close =
                        bodyOpen < 0 ? -1 : matchPair(masked, bodyOpen, '{', '}', masked.length());
                return new SymbolRange(start, close < 0 ? start : lines.lineOf(close));
            }
            return null;
        }

        /** 선언이면 본문 {@code {} 위치, 선언이 아니면 null. */
        private Integer javaBody(int idx, String name) {
            int paren = skipSpace(masked, idx + name.length());
            if (at(masked, paren) != '(') {
                return null;
            }
            Prev prev = prevToken(masked, idx);
            if (prev.has()) {
                if (isWordChar(prev.ch())) {
                    if (JAVA_CALL_WORDS.contains(prev.word())) {
                        return null;
                    }
                } else if (prev.ch() == '>') {
                    if (at(masked, prev.at() - 1) == '-') {
                        return null; // 람다 `->`
                    }
                } else if ("{};]".indexOf(prev.ch()) < 0) {
                    return null;
                }
            }
            int limit = lines.nearEnd(idx);
            int close = matchPair(masked, paren, '(', ')', limit);
            if (close < 0) {
                return null;
            }
            int i = skipSpace(masked, close + 1);
            Matcher t = JAVA_THROWS.matcher(masked);
            t.region(i, Math.min(masked.length(), i + 500));
            if (t.lookingAt()) {
                i = skipSpace(masked, t.end());
            }
            return i < limit && at(masked, i) == '{' ? i : null;
        }

        private Integer jsBody(int idx, String name) {
            int after = skipSpace(masked, idx + name.length());
            Prev prev = prevToken(masked, idx);

            // function create( · async function* create(
            if (prev.word().equals("function") || (prev.ch() == '*' && functionStar(idx))) {
                return at(masked, after) == '(' ? afterParams(after) : null;
            }

            // 메서드 축약 create(…) {
            if (at(masked, after) == '(') {
                int lineStart = idx == 0 ? 0 : masked.lastIndexOf('\n', idx - 1) + 1;
                if (idx - lineStart > JS_PREFIX_MAX) {
                    return null;
                }
                if (!JS_METHOD_PREFIX.matcher(masked.substring(lineStart, idx)).matches()) {
                    return null;
                }
                int close = matchPair(masked, after, '(', ')', lines.nearEnd(idx));
                if (close < 0) {
                    return null;
                }
                int next = skipSpace(masked, close + 1);
                if (at(masked, next) != '{' && at(masked, next) != ':') {
                    return null;
                }
                return bodyFrom(next, lines.lineOf(idx) + 3, false);
            }

            // create = (…) => · create = async (…) => · create: function (…) · create: (…) =>
            char op = at(masked, after);
            boolean isAssign =
                    op == '=' && at(masked, after + 1) != '=' && at(masked, after + 1) != '>';
            if (!isAssign && op != ':') {
                return null;
            }
            if (op == ':' && prev.ch() == '?') {
                return null;
            }
            int i = skipSpace(masked, after + 1);
            if (masked.startsWith("async", i) && !isWordChar(at(masked, i + 5))) {
                i = skipSpace(masked, i + 5);
            }
            // create = <T,>(…) => · create = <T extends U>(…) => (TS 제네릭 화살표, #432)
            if (at(masked, i) == '<') {
                int close = matchPair(masked, i, '<', '>', lines.nearEnd(idx));
                if (close < 0) {
                    return null;
                }
                i = skipSpace(masked, close + 1);
            }
            if (masked.startsWith("function", i) && !isWordChar(at(masked, i + 8))) {
                int paren = masked.indexOf('(', i);
                return paren < 0 ? null : afterParams(paren);
            }
            if (at(masked, i) == '(') {
                int close = matchPair(masked, i, '(', ')', lines.nearEnd(idx));
                if (close < 0) {
                    return null;
                }
                int arrow = skipSpace(masked, close + 1);
                if (!masked.startsWith("=>", arrow) && at(masked, arrow) != ':') {
                    return null;
                }
                return bodyFrom(arrow, lines.lineOf(idx) + 3, true);
            }
            // create = x => {
            Matcher single = JS_SINGLE_ARROW.matcher(masked);
            single.region(i, Math.min(masked.length(), i + 200));
            return single.lookingAt()
                    ? bodyFrom(single.end() - 2, lines.lineOf(idx) + 3, false)
                    : null;
        }

        /** 이름 앞이 {@code function\s*\*\s*}로 끝나는가 (FE 정규식 {@code /function\s*\*\s*$/}). */
        private boolean functionStar(int idx) {
            int i = idx - 1;
            while (i >= 0 && isSpace(masked.charAt(i))) {
                i--;
            }
            if (i < 0 || masked.charAt(i) != '*') {
                return false;
            }
            i--;
            while (i >= 0 && isSpace(masked.charAt(i))) {
                i--;
            }
            return i >= 7 && masked.startsWith("function", i - 7);
        }

        private Integer afterParams(int paren) {
            int close = matchPair(masked, paren, '(', ')', lines.nearEnd(paren));
            return close < 0 ? null : bodyFrom(close + 1, lines.lineOf(paren) + 3, false);
        }

        /** 매개변수 뒤 본문 {@code {}. 화살표 뒤가 {@code {}가 아니면(식 본문) -1. */
        private Integer bodyFrom(int from, int lastLine, boolean arrow) {
            int limit = lines.endOf(lastLine);
            int i = skipSpace(masked, from);
            if (at(masked, i) == ':') {
                i = skipReturnType(i + 1, Math.min(masked.length(), i + RETURN_TYPE_MAX), arrow);
                if (i < 0) {
                    return null;
                }
                limit = Math.max(limit, i + 1);
            }
            for (; i < limit && i < masked.length(); i++) {
                if (masked.startsWith("=>", i)) {
                    int next = skipSpace(masked, i + 2);
                    return at(masked, next) == '{' ? next : -1;
                }
                if (masked.charAt(i) == '{') {
                    return i;
                }
                if (masked.charAt(i) == ';') {
                    return null;
                }
            }
            return null;
        }

        private int skipReturnType(int from, int limit, boolean arrow) {
            if (from < failedBefore) {
                return -1;
            }
            int found = scanReturnType(from, limit, arrow);
            if (found < 0) {
                failedBefore = Math.max(failedBefore, -found);
            }
            return found < 0 ? -1 : found;
        }

        private int scanReturnType(int i, int limit, boolean arrow) {
            int depth = 0;
            boolean needType = true;
            for (; i < limit; i++) {
                char c = masked.charAt(i);
                if (masked.startsWith("=>", i)) {
                    if (depth == 0) {
                        if (arrow) {
                            return i;
                        }
                        needType = true;
                    }
                    i++;
                } else if (c == '{' && depth == 0 && !needType) {
                    return i;
                } else if ("<({[".indexOf(c) >= 0) {
                    if (++depth > RETURN_TYPE_DEPTH) {
                        return -i;
                    }
                } else if (">)}]".indexOf(c) >= 0) {
                    if (--depth < 0) {
                        return -i;
                    }
                    if (depth == 0) {
                        needType = false;
                    }
                } else if (depth == 0) {
                    if (c == ';') {
                        return -i;
                    }
                    if (c == '|' || c == '&') {
                        needType = true;
                    } else if (!isSpace(c) || "'\"`".indexOf(at(src, i)) >= 0) {
                        needType = false;
                    }
                }
            }
            return -limit;
        }
    }

    // ---------- MyBatis XML ----------

    static SymbolRange findXml(String content, String name) {
        Matcher comments = XML_COMMENT.matcher(content);
        StringBuilder sb = new StringBuilder(content.length());
        int last = 0;
        while (comments.find()) {
            sb.append(content, last, comments.start());
            sb.append(comments.group().replaceAll("[^\\r\\n]", " "));
            last = comments.end();
        }
        sb.append(content, last, content.length());
        String masked = sb.toString();
        Lines lines = new Lines(masked);
        Matcher m =
                Pattern.compile(
                                "<("
                                        + XML_TAGS
                                        + ")\\b[^<>]{0,2000}?\\bid\\s*=\\s*([\"'])"
                                        + Pattern.quote(name)
                                        + "\\2")
                        .matcher(masked);
        if (!m.find()) {
            return null;
        }
        int start = lines.lineOf(m.start());
        int openEnd = masked.indexOf('>', m.end());
        if (openEnd < 0) {
            return new SymbolRange(start, start);
        }
        if (at(masked, openEnd - 1) == '/') {
            return new SymbolRange(start, lines.lineOf(openEnd));
        }
        Matcher close = Pattern.compile("</" + m.group(1) + "\\s*>").matcher(masked);
        return new SymbolRange(start, close.find(openEnd) ? lines.lineOf(close.start()) : start);
    }
}
