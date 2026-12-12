package com.vibenote.analysis.structure.js;

import com.vibenote.analysis.structure.WorkBudget;
import com.vibenote.analysis.structure.js.JsToken.Kind;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * TS 토큰에서 타입 표기를 지워 JS와 같은 모양으로 만든다 (F-26b AC5, spec 5.2절). 그 뒤 선언·HTTP 판정은 JS와 같은 코드를 쓴다.
 *
 * <p>문법 전체를 해석하지 않고 확실한 자리만 지운다: 타입만 있는 문({@code interface}·{@code type X =}·{@code enum}·{@code
 * declare}), 선언자·매개변수·반환 타입 표기, 호출·{@code new} 직전의 타입 인자, {@code as}·{@code satisfies}, 식 뒤
 * non-null {@code !}, 클래스의 TS 전용 수식어·{@code implements}·필드 타입, 데코레이터, 식 자리의 {@code <T>} 단언·제네릭 화살표.
 * 삼항·객체 리터럴·{@code case}·라벨의 {@code :}는 이 자리들에 해당하지 않아 그대로 남는다. 판단이 서지 않으면 남기므로 뒤 판정이 실패해 그 호출은
 * URL_UNKNOWN이 될 수 있지만(빠지는 쪽) 틀린 간선은 만들지 않는다. import·export 목록은 {@link JsModuleReader}가 {@code
 * type} 수식어를 직접 읽으므로 건드리지 않는다. 템플릿 {@code ${}} 안도 같은 규칙으로 지운다.
 */
final class TsTypeEraser {

    /** 클래스 멤버·매개변수 앞의 TS 전용 수식어. {@code static}·{@code async}·{@code get}·{@code set}은 JS라 남긴다. */
    private static final Set<String> TS_MODIFIERS =
            Set.of("public", "private", "protected", "readonly", "abstract", "override", "declare");

    /** 클래스 멤버 이름 앞에 올 수 있는 JS 수식어. */
    private static final Set<String> JS_MODIFIERS = Set.of("static", "async", "get", "set");

    /** {@code declare} 뒤에 오면 선언 문 전체가 타입이다. */
    private static final Set<String> VARIABLE_KEYWORDS = Set.of("const", "let", "var");

    private static final Set<String> DECLARABLE =
            Set.of(
                    "const",
                    "let",
                    "var",
                    "function",
                    "class",
                    "module",
                    "namespace",
                    "global",
                    "enum",
                    "type",
                    "interface",
                    "abstract",
                    "async");

    /** 이 낱말 뒤는 식 자리다 (값이 끝난 자리가 아니다). */
    private static final Set<String> EXPRESSION_WORDS =
            Set.of(
                    "return",
                    "typeof",
                    "instanceof",
                    "in",
                    "of",
                    "new",
                    "delete",
                    "void",
                    "throw",
                    "case",
                    "do",
                    "else",
                    "yield",
                    "await",
                    "extends",
                    "export",
                    "default",
                    "async");

    /** 블록 첫머리에서 {@code 낱말(…) {}} 모양이어도 메서드가 아닌 문 키워드 ({@code { if (a ? b : c) {}}의 ?를 지우지 않게). */
    private static final Set<String> NOT_METHOD_NAMES =
            Set.of(
                    "if",
                    "for",
                    "while",
                    "switch",
                    "with",
                    "catch",
                    "function",
                    "return",
                    "typeof",
                    "new",
                    "delete",
                    "void",
                    "throw",
                    "case",
                    "do",
                    "else",
                    "yield",
                    "await",
                    "in",
                    "of",
                    "instanceof",
                    "super",
                    "import",
                    "export",
                    "class",
                    "const",
                    "let",
                    "var",
                    "default");

    /** 문장을 시작하지 않는 낱말(앞 줄을 잇는다). */
    private static final Set<String> CONTINUING_WORDS = EXPRESSION_WORDS;

    /** 타입 앞에 붙는 연산자 낱말. */
    private static final Set<String> TYPE_PREFIXES =
            Set.of("keyof", "typeof", "readonly", "unique", "infer", "asserts", "new", "abstract");

    /** {@code (…): R =>}에서 여는 괄호 앞에 올 수 있는 토큰. 삼항의 {@code ? (a) : b}와 호출 {@code f(a) : b}를 뺀다. */
    private static final Set<String> ARROW_BEFORE =
            Set.of(
                    "=", "(", ",", ":", "=>", "[", "{", "||", "&&", "??", "return", "async",
                    "yield", "await", "export", "default");

    /** 꺾쇠 안(중괄호 밖)에 올 수 있는 타입 토큰 (구두점). 이 밖의 연산자({@code &&}·{@code ;}·{@code +} 등)가 나오면 비교로 본다. */
    private static final Set<String> ANGLE_PUNCT =
            Set.of(
                    ",", ".", "|", "&", "=>", "?", ":", "=", "-", "...", "[", "]", "(", ")", "{",
                    "}", "<", ">", ">>", ">>>");

    /** 꺾쇠 한 쌍이 넘지 않을 토큰 수 (비교식을 길게 훑지 않게). */
    private static final int MAX_ANGLE_TOKENS = 256;

    /** interface·implements 머리에서 본문 {@code {}를 찾는 최대 토큰 수. */
    private static final int MAX_HEAD_TOKENS = 256;

    private final List<JsToken> t;
    private final WorkBudget budget;
    private final int[] match;
    private final int[] enclosing;
    private final boolean[] drop;
    private final boolean[] protectedRange;

    /** 다른 토큰으로 바꿔 내보낼 자리 (enum → {@code let 이름 ;}). null이면 원래 토큰. */
    private final JsToken[] replaced;

    private final Set<Integer> classBodies = new HashSet<>();
    private int lastKept = -1;

    private TsTypeEraser(List<JsToken> tokens, WorkBudget budget) {
        this.t = tokens;
        this.budget = budget;
        this.match = new int[tokens.size()];
        this.enclosing = new int[tokens.size()];
        this.drop = new boolean[tokens.size()];
        this.protectedRange = new boolean[tokens.size()];
        this.replaced = new JsToken[tokens.size()];
        pair();
    }

    /** 타입 표기를 지운 새 목록. 남은 토큰은 원래 줄·위치를 그대로 가진다. */
    static List<JsToken> erase(List<JsToken> tokens, WorkBudget budget) {
        return new TsTypeEraser(tokens, budget).run();
    }

    private List<JsToken> run() {
        protectImportsAndExports();
        int i = 0;
        while (i < t.size()) {
            budget.spend();
            if (drop[i] || protectedRange[i]) {
                if (!drop[i]) {
                    lastKept = i;
                }
                i++;
                continue;
            }
            int next = visit(i);
            if (next > i) {
                dropRange(i, next);
                i = next;
            } else {
                lastKept = i;
                i++;
            }
        }
        List<JsToken> out = new ArrayList<>();
        for (int k = 0; k < t.size(); k++) {
            if (drop[k]) {
                continue;
            }
            JsToken token = replaced[k] != null ? replaced[k] : t.get(k);
            if (token.kind() == Kind.TEMPLATE && !token.parts().isEmpty()) {
                List<List<JsToken>> parts = new ArrayList<>();
                for (List<JsToken> part : token.parts()) {
                    parts.add(List.copyOf(erase(part, budget)));
                }
                token =
                        new JsToken(
                                token.kind(),
                                token.text(),
                                token.value(),
                                token.line(),
                                token.start(),
                                token.end(),
                                token.quasis(),
                                List.copyOf(parts),
                                token.endLine());
            }
            out.add(token);
        }
        return out;
    }

    /**
     * 토큰 i에서 지울 것을 찾는다. i부터 지울 구간의 끝(제외)을 돌려주거나, i를 남기면 i 이하를 돌려준다(i 뒤의 구간은 {@link #dropRange}로 직접
     * 지운다).
     */
    private int visit(int i) {
        JsToken tk = t.get(i);
        if (tk.is("@")) {
            return decoratorEnd(i);
        }
        if ((tk.is("[") || tk.is("#") || tk.is("*")) && inClassBody(i) && memberStart(i)) {
            int end = classMember(i);
            return end > i ? end : i;
        }
        if (tk.kind() == Kind.IDENT && !JsTokens.isMemberName(t, i)) {
            if (statementStart(i)) {
                int end = typeStatementEnd(i);
                if (end > i) {
                    return end;
                }
                if (tk.is("export") && JsTokens.is(t, i + 1, "abstract")) {
                    dropRange(i + 1, i + 2);
                    return i;
                }
                if (tk.is("abstract") && JsTokens.is(t, i + 1, "class")) {
                    return i + 1;
                }
            }
            if (inClassBody(i) && memberStart(i)) {
                int end = classMember(i);
                if (end > i) {
                    return end;
                }
            }
            switch (tk.text()) {
                case "class" -> classHeader(i);
                case "function" -> functionHeader(i);
                case "catch" -> {
                    if (JsTokens.is(t, i + 1, "(") && match[i + 1] > i + 1) {
                        params(i + 1);
                    }
                }
                case "const", "let", "var" -> declaratorType(i);
                case "as", "satisfies" -> {
                    if (valueEnd(lastKept, true)) {
                        int end = typeEnd(i + 1);
                        if (end > i + 1) {
                            return end;
                        }
                    }
                }
                default -> objectMethod(i);
            }
            return i;
        }
        // 문자열·숫자 이름 객체 메서드 { 'get'(url: string) {…} } (Codex P1, PR #301)
        if (tk.kind() == Kind.STRING || tk.kind() == Kind.NUMBER) {
            objectMethod(i);
            return i;
        }
        if (tk.is("(") && match[i] > i) {
            arrowParams(i);
            return i;
        }
        if (tk.is("!")) {
            return nonNull(i) ? i + 1 : i;
        }
        if (tk.is("<")) {
            return typeArguments(i);
        }
        return i;
    }

    // ---- 문 단위 ----

    /**
     * {@code interface}·{@code type X =}·{@code enum}·{@code declare}(앞에 {@code export}가 붙어도) 문 전체의
     * 끝. 아니면 i.
     */
    private int typeStatementEnd(int i) {
        int k = JsTokens.is(t, i, "export") ? i + 1 : i;
        // export default interface X {…} (Codex P1, PR #301). default 뒤에 올 수 있는 타입 문은 interface뿐이다
        if (k > i && JsTokens.is(t, k, "default") && JsTokens.is(t, k + 1, "interface")) {
            k++;
        }
        JsToken head = k < t.size() ? t.get(k) : null;
        if (head == null || head.kind() != Kind.IDENT) {
            return i;
        }
        boolean nameNext = JsTokens.kind(t, k + 1) == Kind.IDENT;
        switch (head.text()) {
            case "interface" -> {
                if (nameNext) {
                    int body = headBody(k + 2);
                    if (body > 0 && match[body] > body) {
                        return match[body] + 1;
                    }
                }
            }
            case "type" -> {
                if (nameNext && (JsTokens.is(t, k + 2, "=") || JsTokens.is(t, k + 2, "<"))) {
                    int eq = k + 2;
                    if (t.get(eq).is("<")) {
                        int close = angleEnd(eq);
                        if (close < 0) {
                            return i;
                        }
                        eq = close + 1;
                    }
                    if (!JsTokens.is(t, eq, "=")) {
                        return i;
                    }
                    int end = typeEnd(eq + 1);
                    return JsTokens.is(t, end, ";") ? end + 1 : end;
                }
            }
            case "enum" -> {
                return enumBinding(i, k, k + 1);
            }
            case "const" -> {
                if (JsTokens.is(t, k + 1, "enum")) {
                    return enumBinding(i, k, k + 2);
                }
            }
            case "declare" -> {
                if (nameNext && t.get(k + 1).is("function")) {
                    int end = declareFunctionEnd(k + 2);
                    if (end > 0) {
                        return end;
                    }
                }
                if (nameNext && VARIABLE_KEYWORDS.contains(t.get(k + 1).text())) {
                    int end = declareVariableEnd(k + 2);
                    if (end > 0) {
                        return end;
                    }
                }
                if (nameNext && DECLARABLE.contains(t.get(k + 1).text())) {
                    return statementEnd(k + 1);
                }
            }
            default -> {}
        }
        return i;
    }

    /**
     * {@code [export] [const] enum 이름 {…}}을 {@code [export] let 이름 ;}으로 바꾼다. 값은 읽지 않지만(URL이면 모름) 같은
     * 이름의 바깥 선언을 가리는 바인딩은 남긴다 (Codex P1, PR #301). 바꾼 뒤에는 i를 돌려줘 앞 토큰을 남긴다.
     */
    private int enumBinding(int i, int head, int name) {
        int keyword = name - 1;
        if (replaced[keyword] != null
                || JsTokens.kind(t, name) != Kind.IDENT
                || !JsTokens.is(t, name + 1, "{")
                || match[name + 1] <= name + 1) {
            return i;
        }
        int close = match[name + 1];
        dropRange(head, keyword);
        replaced[keyword] = synthetic(t.get(keyword), Kind.IDENT, "let");
        dropRange(name + 1, close);
        replaced[close] = synthetic(t.get(close), Kind.PUNCT, ";");
        return i;
    }

    /** 원래 토큰의 줄·위치를 가진 다른 토큰. */
    private static JsToken synthetic(JsToken at, Kind kind, String text) {
        return new JsToken(kind, text, text, at.line(), at.start(), at.end(), List.of(), List.of());
    }

    /**
     * interface·{@code implements} 머리 뒤의 본문 {@code {}. 제네릭 머리·extends·implements 타입 인자의 꺾쇠 쌍({@code <T extends { id: string }>})은 건너뛴다
     * (Codex P1, PR #301). {@code ;}를 만나거나 {@link #MAX_HEAD_TOKENS}개 안에 없으면 -1.
     */
    private int headBody(int j) {
        int limit = Math.min(t.size(), j + MAX_HEAD_TOKENS);
        while (j < limit) {
            budget.spend();
            JsToken tk = t.get(j);
            if (tk.is("{")) {
                return j;
            }
            if (tk.is(";")) {
                return -1;
            }
            if (tk.is("<")) {
                int close = angleEnd(j);
                if (close < 0) {
                    return -1;
                }
                j = close + 1;
            } else if ((tk.is("(") || tk.is("[")) && match[j] > j) {
                j = match[j] + 1;
            } else {
                j++;
            }
        }
        return -1;
    }

    /**
     * {@code declare function 이름<T>(…): 반환 타입[;]}의 끝. 세미콜론이 없어도 반환 타입에서 끝나므로 다음 줄의 실행 코드를 지우지 않는다
     * (Codex P1, PR #301). 모양이 다르면 -1.
     */
    private int declareFunctionEnd(int j) {
        if (JsTokens.kind(t, j) != Kind.IDENT) {
            return -1;
        }
        j++;
        if (JsTokens.is(t, j, "<")) {
            int close = angleEnd(j);
            if (close < 0) {
                return -1;
            }
            j = close + 1;
        }
        if (!JsTokens.is(t, j, "(") || match[j] <= j) {
            return -1;
        }
        j = match[j] + 1;
        if (JsTokens.is(t, j, ":")) {
            int end = typeEnd(j + 1);
            if (end <= j + 1) {
                return -1;
            }
            j = end;
        }
        return JsTokens.is(t, j, ";") ? j + 1 : j;
    }

    /**
     * {@code declare const|let|var a: T, b: U[;]}의 끝. 세미콜론이 없어도 마지막 타입에서 끝나므로 다음 줄의 실행 코드를 지우지 않는다
     * (Codex P1, PR #301). 모양이 다르면 -1.
     */
    private int declareVariableEnd(int j) {
        while (true) {
            if (JsTokens.kind(t, j) != Kind.IDENT) {
                return -1;
            }
            j++;
            if (JsTokens.is(t, j, ":")) {
                int end = typeEnd(j + 1);
                if (end <= j + 1) {
                    return -1;
                }
                j = end;
            }
            if (!JsTokens.is(t, j, ",")) {
                return JsTokens.is(t, j, ";") ? j + 1 : j;
            }
            j++;
        }
    }

    /** {@code declare …} 문의 끝: 깊이 0의 {@code ;}(포함) 또는 앞 줄을 잇지 않는 다음 줄 토큰. */
    private int statementEnd(int j) {
        while (j < t.size()) {
            budget.spend();
            JsToken tk = t.get(j);
            if (tk.is(";")) {
                return j + 1;
            }
            if ((tk.is("{") || tk.is("(") || tk.is("[")) && match[j] > j) {
                j = match[j] + 1;
                continue;
            }
            if (j > 0 && newStatementLine(j)) {
                return j;
            }
            j++;
        }
        return j;
    }

    // ---- 클래스 ----

    /** {@code class X<T> extends B<T> implements I, J {}}: 타입 인자와 implements를 지우고 본문 중괄호를 기억한다. */
    private void classHeader(int i) {
        int j = i + 1;
        if (JsTokens.kind(t, j) == Kind.IDENT && !JsTokens.is(t, j, "extends")) {
            j++;
        }
        j = dropAngleAt(j);
        if (JsTokens.is(t, j, "extends")) {
            j++;
            while (j < t.size() && (t.get(j).kind() == Kind.IDENT || t.get(j).is("."))) {
                if (t.get(j).is("implements")) {
                    break;
                }
                j++;
            }
            j = dropAngleAt(j);
            if (JsTokens.is(t, j, "(") && match[j] > j) {
                j = match[j] + 1;
            }
        }
        if (JsTokens.is(t, j, "implements")) {
            int body = headBody(j + 1);
            if (body < 0) {
                return;
            }
            dropRange(j, body);
            j = body;
        }
        if (JsTokens.is(t, j, "{") && match[j] > j) {
            classBodies.add(j);
        }
    }

    /**
     * 클래스 멤버 시작에서 TS 수식어·{@code ?}·{@code !}·필드 타입·메서드 매개변수·반환 타입을 지운다. 인덱스 시그니처({@code [k:
     * string]: T})는 통째로 지운다. 지울 구간이 i에서 시작하면 그 끝을 돌려준다.
     */
    private int classMember(int i) {
        int j = i;
        while (JsTokens.kind(t, j) == Kind.IDENT
                && (TS_MODIFIERS.contains(t.get(j).text())
                        || JS_MODIFIERS.contains(t.get(j).text()))
                && memberNameStart(j + 1)) {
            if (TS_MODIFIERS.contains(t.get(j).text())) {
                drop[j] = true;
            }
            j++;
        }
        if (JsTokens.is(t, j, "*")) {
            j++;
        }
        if (JsTokens.is(t, j, "[")
                && match[j] > j
                && JsTokens.kind(t, j + 1) == Kind.IDENT
                && JsTokens.is(t, j + 2, ":")) {
            int end = JsTokens.is(t, match[j] + 1, ":") ? typeEnd(match[j] + 2) : match[j] + 1;
            dropRange(j, JsTokens.is(t, end, ";") ? end + 1 : end);
            return firstKept(i);
        }
        int after = memberNameEnd(j);
        if (after < 0) {
            return firstKept(i);
        }
        if (JsTokens.is(t, after, "?") || JsTokens.is(t, after, "!")) {
            drop[after] = true;
            after++;
        }
        after = dropAngleAt(after);
        if (JsTokens.is(t, after, "(") && match[after] > after) {
            params(after);
            returnType(match[after] + 1, false);
        } else if (JsTokens.is(t, after, ":")) {
            dropRange(after, typeEnd(after + 1));
        }
        return firstKept(i);
    }

    /** 멤버 이름(식별자·문자열·숫자·{@code #이름}·{@code [식]}) 다음 위치. 이름이 아니면 -1. */
    private int memberNameEnd(int j) {
        if (j >= t.size()) {
            return -1;
        }
        JsToken tk = t.get(j);
        if (tk.is("#") && JsTokens.kind(t, j + 1) == Kind.IDENT) {
            return j + 2;
        }
        if (tk.is("[") && match[j] > j) {
            return match[j] + 1;
        }
        if (tk.kind() == Kind.IDENT || tk.kind() == Kind.STRING || tk.kind() == Kind.NUMBER) {
            return j + 1;
        }
        return -1;
    }

    /** j가 멤버 이름을 시작할 수 있는지 (수식어 뒤). {@code private = 1}의 private은 이름이다. */
    private boolean memberNameStart(int j) {
        if (j >= t.size()) {
            return false;
        }
        JsToken tk = t.get(j);
        return tk.kind() == Kind.IDENT
                || tk.kind() == Kind.STRING
                || tk.kind() == Kind.NUMBER
                || tk.is("[")
                || tk.is("#")
                || tk.is("*");
    }

    private boolean inClassBody(int i) {
        return enclosing[i] >= 0 && classBodies.contains(enclosing[i]);
    }

    /** 클래스 본문에서 멤버가 시작하는 자리: 앞이 본문 {@code {}·{@code ;}·{@code }}이거나 앞 토큰이 이전 줄이고 식을 잇지 않는다. */
    private boolean memberStart(int i) {
        if (lastKept < 0) {
            return false;
        }
        JsToken prev = t.get(lastKept);
        if (lastKept == enclosing[i] || prev.is(";") || prev.is("}")) {
            return true;
        }
        return prev.endLine() < t.get(i).line() && !continues(prev);
    }

    // ---- 함수·매개변수 ----

    /** {@code function f<T>(a: T): R {}}. */
    private void functionHeader(int i) {
        int j = i + 1;
        if (JsTokens.is(t, j, "*")) {
            j++;
        }
        if (JsTokens.kind(t, j) == Kind.IDENT) {
            j++;
        }
        j = dropAngleAt(j);
        if (JsTokens.is(t, j, "(") && match[j] > j) {
            params(j);
            returnType(match[j] + 1, false);
        }
    }

    /** {@code (…) =>}과 {@code (…): R =>}의 매개변수. 반환 타입은 화살표 앞일 때만 지운다. */
    private void arrowParams(int open) {
        int close = match[open];
        if (JsTokens.is(t, close + 1, "=>")) {
            params(open);
            return;
        }
        if (JsTokens.is(t, close + 1, ":") && arrowMayStartAfter(lastKept)) {
            int end = typeEnd(close + 2);
            if (end > close + 2 && JsTokens.is(t, end, "=>")) {
                params(open);
                dropRange(close + 1, end);
            }
        }
    }

    /** 객체 리터럴 메서드 {@code { get(url: string): R { … } }}. 앞이 {@code {}·{@code ,}·수식어인 이름 다음 괄호. */
    private void objectMethod(int i) {
        int j = i;
        int prev = lastKept;
        while (JsTokens.kind(t, j) == Kind.IDENT
                && JS_MODIFIERS.contains(t.get(j).text())
                && JsTokens.kind(t, j + 1) == Kind.IDENT) {
            j++;
        }
        if (prev < 0 || !(t.get(prev).is("{") || t.get(prev).is(","))) {
            return;
        }
        if (NOT_METHOD_NAMES.contains(t.get(j).text())) {
            return;
        }
        int open = j + 1;
        // 제네릭 메서드 get<T>(…) (Codex P1, PR #301): 타입 매개변수를 지우고 그 뒤 괄호를 매개변수로 본다
        if (JsTokens.is(t, open, "<")) {
            int angle = angleEnd(open);
            if (angle < 0 || !JsTokens.is(t, angle + 1, "(")) {
                return;
            }
            dropRange(open, angle + 1);
            open = angle + 1;
        }
        if (!JsTokens.is(t, open, "(")) {
            return;
        }
        int close = match[open];
        if (close < 0) {
            return;
        }
        if (JsTokens.is(t, close + 1, "{")) {
            params(open);
        } else if (JsTokens.is(t, close + 1, ":")) {
            int end = typeEnd(close + 2);
            if (JsTokens.is(t, end, "{")) {
                params(open);
                dropRange(close + 1, end);
            }
        }
    }

    /** 반환 타입 {@code ): R}을 지운다. 화살표가 아닌 함수·메서드는 본문 {@code {}·{@code ;}·줄 끝에서 멈춘다. */
    private void returnType(int colon, boolean arrow) {
        if (!JsTokens.is(t, colon, ":")) {
            return;
        }
        int end = typeEnd(colon + 1);
        if (end > colon + 1 && (!arrow || JsTokens.is(t, end, "=>"))) {
            dropRange(colon, end);
        }
    }

    /**
     * 괄호 안 매개변수마다 TS 수식어·{@code this} 매개변수·{@code ?}·{@code : 타입}을 지운다. 기본값({@code = 식})은 남긴다. 모양을
     * 모르면 그 매개변수는 건드리지 않고 다음 쉼표로 간다.
     */
    private void params(int open) {
        int close = match[open];
        int j = open + 1;
        while (j < close) {
            budget.spend();
            int start = j;
            while (JsTokens.kind(t, j) == Kind.IDENT
                    && TS_MODIFIERS.contains(t.get(j).text())
                    && j + 1 < close
                    && (t.get(j + 1).kind() == Kind.IDENT
                            || t.get(j + 1).is("{")
                            || t.get(j + 1).is("["))) {
                drop[j] = true;
                j++;
            }
            if (t.get(j).is("this") && JsTokens.is(t, j + 1, ":")) {
                int end = nextParam(j, close);
                dropRange(start, end < close ? end + 1 : end);
                j = end < close ? end + 1 : close;
                continue;
            }
            if (t.get(j).is("...")) {
                j++;
            }
            if (j < close && t.get(j).kind() == Kind.IDENT) {
                j++;
            } else if (j < close && (t.get(j).is("{") || t.get(j).is("[")) && match[j] > j) {
                j = match[j] + 1;
            } else {
                j = nextParam(j, close) + 1;
                continue;
            }
            // 선택 매개변수의 ?는 뒤가 : , ) = 일 때만 (삼항 a ? b : c의 ?는 남긴다)
            if (JsTokens.is(t, j, "?")
                    && (JsTokens.is(t, j + 1, ":")
                            || JsTokens.is(t, j + 1, ",")
                            || j + 1 == close
                            || JsTokens.is(t, j + 1, "="))) {
                drop[j] = true;
                j++;
            }
            if (JsTokens.is(t, j, ":")) {
                int end = typeEnd(j + 1);
                if (end > j + 1) {
                    dropRange(j, Math.min(end, close));
                    j = end;
                }
            }
            j = nextParam(j, close) + 1;
        }
    }

    /** j부터 깊이 0의 다음 {@code ,} 위치 (없으면 close). */
    private int nextParam(int j, int close) {
        while (j < close) {
            budget.spend();
            JsToken tk = t.get(j);
            if (tk.is(",")) {
                return j;
            }
            if ((tk.is("(") || tk.is("[") || tk.is("{")) && match[j] > j) {
                j = match[j] + 1;
            } else {
                j++;
            }
        }
        return close;
    }

    /**
     * {@code const|let|var 이름: T}·{@code 이름!: T}·{@code {…}: T}의 타입. 쉼표로 이어진 후속 선언자({@code a: A =
     * 1, b: B = 2})도 같은 문 안이면 지운다 (Codex P1, PR #301).
     */
    private void declaratorType(int i) {
        int j = i;
        while (j >= 0) {
            j = declarator(j + 1);
            j = j < 0 ? -1 : nextDeclarator(j);
        }
    }

    /** j에서 선언자 하나의 이름과 타입 표기를 읽고 타입을 지운다. 끝난 위치, 이름이 아니면 -1. */
    private int declarator(int j) {
        if (JsTokens.kind(t, j) == Kind.IDENT) {
            j++;
        } else if ((JsTokens.is(t, j, "{") || JsTokens.is(t, j, "[")) && match[j] > j) {
            j = match[j] + 1;
        } else {
            return -1;
        }
        if (JsTokens.is(t, j, "!") && JsTokens.is(t, j + 1, ":")) {
            drop[j] = true;
            j++;
        }
        if (JsTokens.is(t, j, ":")) {
            int end = typeEnd(j + 1);
            dropRange(j, end);
            j = Math.max(end, j + 1);
        }
        return j;
    }

    /**
     * j 이후 같은 선언 문 안의 깊이 0 {@code ,} (다음 선언자 앞). {@code ;}·닫는 괄호·다음 줄의 새 문장·파일 끝이면 -1. 괄호 안은 건너뛰므로
     * 초기값의 호출·객체·화살표 본문 속 쉼표는 보지 않는다.
     */
    private int nextDeclarator(int j) {
        int start = j;
        while (j < t.size()) {
            budget.spend();
            JsToken tk = t.get(j);
            if (tk.is(",")) {
                return j;
            }
            if (tk.is(";") || tk.is(")") || tk.is("]") || tk.is("}")) {
                return -1;
            }
            if (j > start && j > 0 && newStatementLine(j)) {
                return -1;
            }
            if ((tk.is("(") || tk.is("[") || tk.is("{")) && match[j] > j) {
                j = match[j] + 1;
            } else {
                j++;
            }
        }
        return -1;
    }

    // ---- 식 ----

    /** 식 뒤 non-null {@code !}: 앞이 같은 줄의 값이고 뒤가 멤버·호출·닫는 괄호·구분자·줄 끝이다. */
    private boolean nonNull(int i) {
        if (!valueEnd(lastKept, false) || t.get(lastKept).endLine() != t.get(i).line()) {
            return false;
        }
        if (i + 1 >= t.size() || t.get(i + 1).line() != t.get(i).line()) {
            return true;
        }
        JsToken next = t.get(i + 1);
        return next.is(".")
                || next.is("?.")
                || next.is("(")
                || next.is("[")
                || next.is(")")
                || next.is("]")
                || next.is("}")
                || next.is(",")
                || next.is(";")
                || next.is("=");
    }

    /**
     * {@code <}에서 시작하는 타입 인자·단언: 이름 뒤에서 {@code (}가 이어지면 호출·{@code new}의 타입 인자({@code get<T>(…)}), 식
     * 자리면 {@code <T>x} 단언이나 제네릭 화살표 {@code <T,>(x) =>}다. 아니면(비교) i.
     */
    private int typeArguments(int i) {
        int close = angleEnd(i);
        if (close < 0) {
            return i;
        }
        JsToken prev = lastKept < 0 ? null : t.get(lastKept);
        boolean afterName =
                prev != null
                        && prev.kind() == Kind.IDENT
                        && !EXPRESSION_WORDS.contains(prev.text());
        if (afterName) {
            return JsTokens.is(t, close + 1, "(") || JsTokens.kind(t, close + 1) == Kind.TEMPLATE
                    ? close + 1
                    : i;
        }
        return expressionPosition(prev) ? close + 1 : i;
    }

    /** prev 뒤가 식 자리인지 (값이 끝난 자리가 아님). */
    private static boolean expressionPosition(JsToken prev) {
        if (prev == null) {
            return true;
        }
        return switch (prev.kind()) {
            case PUNCT -> !(prev.is(")") || prev.is("]") || prev.is("}"));
            case IDENT -> EXPRESSION_WORDS.contains(prev.text());
            default -> false;
        };
    }

    /** k가 값으로 끝나는 토큰인지. withBrace면 {@code }}(객체 리터럴 끝)도 값으로 본다. */
    private boolean valueEnd(int k, boolean withBrace) {
        if (k < 0) {
            return false;
        }
        JsToken tk = t.get(k);
        return switch (tk.kind()) {
            case IDENT -> !EXPRESSION_WORDS.contains(tk.text());
            case STRING, NUMBER, TEMPLATE, REGEX -> true;
            case PUNCT -> tk.is(")") || tk.is("]") || (withBrace && tk.is("}"));
        };
    }

    private boolean arrowMayStartAfter(int k) {
        return k < 0 || ARROW_BEFORE.contains(t.get(k).text());
    }

    /** {@code @이름(.이름)*(…)?} 데코레이터의 끝. */
    private int decoratorEnd(int i) {
        int j = i + 1;
        if (JsTokens.kind(t, j) != Kind.IDENT) {
            return i;
        }
        j++;
        while (JsTokens.is(t, j, ".") && JsTokens.kind(t, j + 1) == Kind.IDENT) {
            j += 2;
        }
        if (JsTokens.is(t, j, "(") && match[j] > j) {
            j = match[j] + 1;
        }
        return j;
    }

    // ---- 타입 훑기 ----

    /**
     * i에서 시작하는 타입 하나의 끝(제외). 합집합·교집합, 제네릭 인자, 배열·인덱스 접근, 튜플·객체 타입, 함수 타입, {@code keyof} 같은 앞 낱말,
     * 조건부 타입, {@code x is T}를 읽는다. 타입이 아니면 i.
     */
    private int typeEnd(int i) {
        int j = i;
        if (JsTokens.is(t, j, "|") || JsTokens.is(t, j, "&")) {
            j++;
        }
        while (j < t.size()) {
            budget.spend();
            int operand = typeOperandEnd(j);
            if (operand <= j) {
                // 피연산자 없이 끝났거나 | & 뒤가 비었으면 타입이 아니다
                return i;
            }
            j = operand;
            while (true) {
                if (JsTokens.is(t, j, "[") && match[j] > j && sameLine(j)) {
                    j = match[j] + 1;
                } else if (JsTokens.is(t, j, ".") && JsTokens.kind(t, j + 1) == Kind.IDENT) {
                    j += 2;
                    // 한정 이름 뒤 타입 인자 (A.B<T>, import('./x').Api<T>)
                    if (JsTokens.is(t, j, "<")) {
                        int close = angleEnd(j);
                        if (close > 0) {
                            j = close + 1;
                        }
                    }
                } else {
                    break;
                }
            }
            if (JsTokens.is(t, j, "|") || JsTokens.is(t, j, "&") || JsTokens.is(t, j, "is")) {
                j++;
                continue;
            }
            if (JsTokens.is(t, j, "extends")) {
                return conditionalEnd(j);
            }
            return j;
        }
        return j;
    }

    /** 조건부 타입 {@code A extends B ? C : D}의 끝. 모양이 맞지 않으면 extends 앞(j)에서 끝난다. */
    private int conditionalEnd(int j) {
        int test = typeEnd(j + 1);
        if (test <= j + 1 || !JsTokens.is(t, test, "?")) {
            return j;
        }
        int yes = typeEnd(test + 1);
        if (yes <= test + 1 || !JsTokens.is(t, yes, ":")) {
            return j;
        }
        int no = typeEnd(yes + 1);
        return no > yes + 1 ? no : j;
    }

    /** 타입 피연산자 하나의 끝. 아니면 j. */
    private int typeOperandEnd(int j) {
        while (JsTokens.kind(t, j) == Kind.IDENT
                && TYPE_PREFIXES.contains(t.get(j).text())
                && j + 1 < t.size()
                && !t.get(j + 1).is(",")
                && !t.get(j + 1).is(")")
                && !t.get(j + 1).is(">")
                && !t.get(j + 1).is("=")
                && !t.get(j + 1).is(";")) {
            j++;
        }
        if (j >= t.size()) {
            return j;
        }
        JsToken tk = t.get(j);
        // import 타입 import('./x').Url<T> (Codex P1, PR #301): 괄호 뒤 한정 이름·타입 인자는 typeEnd가 잇는다
        if (tk.is("import") && JsTokens.is(t, j + 1, "(") && match[j + 1] > j + 1) {
            return match[j + 1] + 1;
        }
        if (tk.is("(") && match[j] > j) {
            int after = match[j] + 1;
            return JsTokens.is(t, after, "=>") ? typeEnd(after + 1) : after;
        }
        if (tk.is("<")) {
            int close = angleEnd(j);
            if (close > 0 && JsTokens.is(t, close + 1, "(")) {
                return typeOperandEnd(close + 1);
            }
            return j;
        }
        if ((tk.is("[") || tk.is("{")) && match[j] > j) {
            return match[j] + 1;
        }
        if (tk.is("-") && JsTokens.kind(t, j + 1) == Kind.NUMBER) {
            return j + 2;
        }
        if (tk.kind() == Kind.IDENT
                || tk.kind() == Kind.STRING
                || tk.kind() == Kind.NUMBER
                || tk.kind() == Kind.TEMPLATE) {
            j++;
            if (JsTokens.is(t, j, "<")) {
                int close = angleEnd(j);
                if (close > 0) {
                    return close + 1;
                }
            }
            return j;
        }
        return j;
    }

    /**
     * i의 {@code <}와 짝인 {@code >}의 위치. {@code >>}·{@code >>>}는 여러 개를 닫는다. 안에 타입에 없는 연산자가 있거나 너무 길거나
     * 닫히지 않으면 -1 (비교식).
     */
    private int angleEnd(int i) {
        int depth = 0;
        int limit = Math.min(t.size(), i + MAX_ANGLE_TOKENS);
        for (int j = i; j < limit; j++) {
            budget.spend();
            JsToken tk = t.get(j);
            if (tk.kind() == Kind.PUNCT) {
                if ((tk.is("{") || tk.is("(") || tk.is("[")) && match[j] > j) {
                    if (tk.is("{")) {
                        j = match[j];
                        continue;
                    }
                } else if (!ANGLE_PUNCT.contains(tk.text())) {
                    return -1;
                }
                switch (tk.text()) {
                    case "<" -> depth++;
                    case ">" -> depth--;
                    case ">>" -> depth -= 2;
                    case ">>>" -> depth -= 3;
                    default -> {}
                }
                if (depth <= 0) {
                    return j;
                }
            } else if (tk.kind() == Kind.REGEX) {
                return -1;
            }
        }
        return -1;
    }

    /** j가 {@code <}면 짝까지 지우고 그 다음 위치, 아니면 j. */
    private int dropAngleAt(int j) {
        if (!JsTokens.is(t, j, "<")) {
            return j;
        }
        int close = angleEnd(j);
        if (close < 0) {
            return j;
        }
        dropRange(j, close + 1);
        return close + 1;
    }

    // ---- 문장 경계 ----

    /** i가 문장 시작인지: 앞(남긴) 토큰이 없거나 {@code ;}·{@code {}·{@code }}, 또는 이전 줄이고 식을 잇지 않는다. */
    private boolean statementStart(int i) {
        if (lastKept < 0) {
            return true;
        }
        JsToken prev = t.get(lastKept);
        if (prev.is(";") || prev.is("{") || prev.is("}")) {
            return true;
        }
        return prev.endLine() < t.get(i).line() && !continues(prev);
    }

    /** j가 앞 토큰과 다른 줄에서 새 문장을 시작하는지 (앞 토큰이 식을 잇지 않고 j도 이어 붙는 토큰이 아님). */
    private boolean newStatementLine(int j) {
        JsToken prev = t.get(j - 1);
        JsToken tk = t.get(j);
        return prev.endLine() < tk.line()
                && !continues(prev)
                && !(tk.kind() == Kind.PUNCT && !tk.is("(") && !tk.is("[") && !tk.is("{"));
    }

    private boolean sameLine(int j) {
        return j > 0 && t.get(j - 1).endLine() == t.get(j).line();
    }

    /** 이 토큰 뒤에서 식이 다음 줄로 이어지는지. */
    private static boolean continues(JsToken prev) {
        if (prev.kind() == Kind.PUNCT) {
            return !(prev.is(")") || prev.is("]") || prev.is("}"));
        }
        return prev.kind() == Kind.IDENT && CONTINUING_WORDS.contains(prev.text());
    }

    // ---- 준비 ----

    /** import·export 목록 문은 {@link JsModuleReader}가 읽으므로 지우지 않는다. */
    private void protectImportsAndExports() {
        for (int i = 0; i < t.size(); i++) {
            budget.spend();
            JsToken tk = t.get(i);
            if (tk.kind() != Kind.IDENT || JsTokens.isMemberName(t, i)) {
                continue;
            }
            int end = -1;
            if (tk.is("import") && !JsTokens.is(t, i + 1, "(") && !JsTokens.is(t, i + 1, ".")) {
                end = importEnd(i + 1);
            } else if (tk.is("export")) {
                int k = JsTokens.is(t, i + 1, "type") ? i + 2 : i + 1;
                if (JsTokens.is(t, k, "{") && match[k] > k) {
                    end = match[k] + 1;
                } else if (JsTokens.is(t, k, "*")) {
                    end = k + 1;
                }
                if (end > 0 && JsTokens.is(t, end, "from")) {
                    end += 2;
                } else if (end > 0
                        && JsTokens.is(t, end, "as")
                        && JsTokens.is(t, end + 2, "from")) {
                    end += 4;
                }
            }
            if (end > i) {
                Arrays.fill(protectedRange, i, Math.min(end, t.size()), true);
                i = end - 1;
            }
        }
    }

    /** {@code import …from 'm'}·{@code import 'm'}의 끝(제외). */
    private int importEnd(int j) {
        while (j < t.size()) {
            JsToken tk = t.get(j);
            if (tk.kind() == Kind.STRING) {
                return j + 1;
            }
            if (tk.is(";") || tk.is("import") || tk.is("export")) {
                return j;
            }
            j++;
        }
        return j;
    }

    /** 괄호 짝과 각 토큰을 감싼 가장 안쪽 {@code {}를 구한다. 짝이 없으면 -1. */
    private void pair() {
        Arrays.fill(match, -1);
        Deque<Integer> open = new ArrayDeque<>();
        Deque<Integer> braces = new ArrayDeque<>();
        for (int i = 0; i < t.size(); i++) {
            budget.spend();
            JsToken tk = t.get(i);
            enclosing[i] = braces.isEmpty() ? -1 : braces.peek();
            if (tk.kind() != Kind.PUNCT) {
                continue;
            }
            switch (tk.text()) {
                case "(", "[", "{" -> {
                    open.push(i);
                    if (tk.is("{")) {
                        braces.push(i);
                    }
                }
                case ")", "]", "}" -> {
                    String want = tk.is(")") ? "(" : tk.is("]") ? "[" : "{";
                    if (!open.isEmpty() && t.get(open.peek()).is(want)) {
                        int o = open.pop();
                        match[o] = i;
                        match[i] = o;
                        if (tk.is("}") && !braces.isEmpty() && braces.peek() == o) {
                            braces.pop();
                        }
                    }
                }
                default -> {}
            }
        }
    }

    private void dropRange(int from, int to) {
        for (int k = Math.max(0, from); k < Math.min(to, t.size()); k++) {
            drop[k] = true;
        }
    }

    /** i부터 지우지 않은 첫 위치를 돌려주되, i가 남았으면 i (visit 규칙: i 이하면 i를 남긴다). */
    private int firstKept(int i) {
        if (!drop[i]) {
            return i;
        }
        int k = i;
        while (k < t.size() && drop[k]) {
            k++;
        }
        return k;
    }
}
