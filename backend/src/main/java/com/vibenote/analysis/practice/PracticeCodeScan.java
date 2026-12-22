package com.vibenote.analysis.practice;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TextBlockLiteralExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;
import com.github.javaparser.ast.stmt.AssertStmt;
import com.github.javaparser.ast.stmt.ThrowStmt;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * 한 줄만 봐서는 알 수 없는 점검 규칙 (AS-1 AC3): MyBatis {@code ${}}, {@code @Transactional} 자기 호출, 확인 없는 테스트.
 * 모두 걸린 줄 번호(1부터)를 돌려준다. 잘못 짚지 않는 쪽을 고른다: 구문 오류가 있거나 다른 파일의 도우미가 확인하는지 알 수 없으면 건너뛴다.
 */
final class PracticeCodeScan {

    /** 이보다 큰 파일은 보지 않는다 (글자 수). 올린 코드로 계산량을 불리지 못하게 막는 첫 울타리다. */
    static final int MAX_CHARS = 200_000;

    /** {@code <mapper namespace=…>}만. 설정 파일의 {@code <mappers>}는 매퍼가 아니다. */
    private static final Pattern XML_MAPPER = Pattern.compile("<mapper\\s[^>]{0,500}?namespace");

    private static final Pattern XML_PROPERTY =
            Pattern.compile(
                    "<property\\s[^>]{0,300}?name\\s{0,5}=\\s{0,5}[\"']([^\"']{1,100})[\"']");
    private static final Pattern RAW_PARAM =
            Pattern.compile("\\$\\{\\s{0,20}([^${}\\s]{1,200})\\s{0,20}\\}");
    private static final Set<String> SQL_ANNOTATIONS =
            Set.of("Select", "Insert", "Update", "Delete");

    private static final Pattern NEW_TRANSACTION =
            Pattern.compile("REQUIRES_NEW|NOT_SUPPORTED|NESTED|NEVER");

    private static final Set<String> TEST_ANNOTATIONS =
            Set.of("Test", "ParameterizedTest", "RepeatedTest");

    /** 확인하는 호출로 보는 이름 (assertThat·andExpect·verify·should…). */
    private static final Pattern CHECK_NAME =
            Pattern.compile(
                    "(?i)assert|verify|expect|should|check|ensure|until|equal|^fail$|^then");

    /** 확인이 아닌 흔한 준비 메서드. 여기 없는 이름을 가져다 부르면 확인하는 도우미일 수 있어 잡지 않는다. */
    private static final Set<String> SETUP_NAMES =
            Set.of(
                    "given",
                    "when",
                    "mock",
                    "spy",
                    "any",
                    "anyLong",
                    "anyInt",
                    "anyString",
                    "anyBoolean",
                    "anyList",
                    "eq",
                    "doReturn",
                    "doThrow",
                    "doNothing",
                    "doAnswer",
                    "get",
                    "post",
                    "put",
                    "patch",
                    "delete");

    private static final Pattern JS_TEST = Pattern.compile("(?<![\\w$.])(?:it|test)\\s{0,5}\\(");
    private static final Pattern JS_CALL =
            Pattern.compile("(?<![\\w$.])([A-Za-z_$][\\w$]*)\\s{0,5}\\(");
    private static final Pattern JS_CHECK =
            Pattern.compile(
                    "(?i)expect|assert|verify|should|check|ensure|equal|(?:get|find)(?:All)?By|(?<![\\w$.])(?:cy|t)\\s{0,5}\\.");
    private static final Pattern NAMED = Pattern.compile("\\s*[\"'`]");
    private static final Pattern JS_LOCAL_FUNCTION =
            Pattern.compile(
                    "(?:function\\s+([A-Za-z_$][\\w$]*)\\s*\\(|(?:const|let|var)\\s+([A-Za-z_$][\\w$]*)\\s*=\\s*(?:async\\s*)?(?:\\(|function|[A-Za-z_$][\\w$]*\\s*=>))");

    private PracticeCodeScan() {}

    // ── MyBatis ${} ──

    /** 매퍼 XML 문장의 {@code ${}}. 주석과 같은 파일의 {@code <property name>}으로 채우는 고정 값은 뺀다. */
    static List<Integer> rawParamsInXml(String content) {
        if (tooLong(content) || !content.contains("${") || !XML_MAPPER.matcher(content).find()) {
            return List.of();
        }
        String code = blankXmlComments(content);
        Set<String> fixed = new HashSet<>();
        Matcher p = XML_PROPERTY.matcher(code);
        while (p.find()) {
            fixed.add(p.group(1));
        }
        LineIndex index = new LineIndex(code);
        Set<Integer> lines = new TreeSet<>();
        Matcher m = RAW_PARAM.matcher(code);
        while (m.find()) {
            if (!fixed.contains(m.group(1))) {
                lines.add(index.lineAt(m.start()));
            }
        }
        return List.copyOf(lines);
    }

    /** {@code @Select} 등 애너테이션 SQL 문자열의 {@code ${}}. */
    static List<Integer> rawParamsInJava(String content) {
        if (!content.contains("${") || !content.contains("ibatis")) {
            return List.of();
        }
        CompilationUnit cu = parse(content).orElse(null);
        if (cu == null) {
            return List.of();
        }
        Set<Integer> lines = new TreeSet<>();
        for (AnnotationExpr a : cu.findAll(AnnotationExpr.class)) {
            if (!SQL_ANNOTATIONS.contains(a.getName().getIdentifier())) {
                continue;
            }
            for (StringLiteralExpr text : a.findAll(StringLiteralExpr.class)) {
                if (RAW_PARAM.matcher(text.getValue()).find()) {
                    lines.add(line(text));
                }
            }
            for (TextBlockLiteralExpr text : a.findAll(TextBlockLiteralExpr.class)) {
                LineIndex index = new LineIndex(text.getValue());
                Matcher m = RAW_PARAM.matcher(text.getValue());
                while (m.find()) {
                    lines.add(line(text) + index.lineAt(m.start())); // 여는 따옴표 셋 다음 줄부터 본문이다
                }
            }
        }
        return List.copyOf(lines);
    }

    // ── @Transactional 자기 호출 ──

    /**
     * 같은 클래스에서 {@code save()}·{@code this.save()}로 부른 {@code @Transactional} 메서드 호출 줄. 부르는 쪽이 이미
     * 트랜잭션 안이면(메서드·클래스의 {@code @Transactional}) 새 트랜잭션을 기대한 경우({@code REQUIRES_NEW} 등)만 잡는다.
     * private 메서드는 누가 트랜잭션 안에서 부르는지 여기서 알 수 없어 건너뛴다.
     */
    static List<Integer> transactionalSelfCalls(String content) {
        if (!content.contains("@Transactional")) {
            return List.of();
        }
        CompilationUnit cu = parse(content).orElse(null);
        if (cu == null) {
            return List.of();
        }
        Set<Integer> lines = new TreeSet<>();
        for (ClassOrInterfaceDeclaration type : cu.findAll(ClassOrInterfaceDeclaration.class)) {
            boolean typeJoined = transactional(type).isPresent();
            Map<String, Target> targets = new HashMap<>();
            for (MethodDeclaration m : type.getMethods()) {
                String own = transactional(m).map(Object::toString).orElse(null);
                targets.computeIfAbsent(
                                key(m.getNameAsString(), m.getParameters().size()),
                                k -> new Target())
                        .add(own);
            }
            for (MethodDeclaration caller : type.getMethods()) {
                if (caller.isPrivate()) {
                    continue;
                }
                String own = transactional(caller).map(Object::toString).orElse("");
                boolean joined = typeJoined || !own.isEmpty();
                for (MethodCallExpr call : caller.findAll(MethodCallExpr.class)) {
                    Target target =
                            targets.get(key(call.getNameAsString(), call.getArguments().size()));
                    if (target != null
                            && target.losesTransaction(joined, own)
                            && onSelf(call)
                            && directlyIn(call, caller)) {
                        lines.add(line(call));
                    }
                }
            }
        }
        return List.copyOf(lines);
    }

    private static String key(String name, int parameters) {
        return name + "/" + parameters;
    }

    /** 이름과 매개변수 수가 같은 메서드들. 모두 {@code @Transactional}일 때만 잡는다 (어느 것을 부르는지 헷갈리면 잡지 않는다). */
    private static final class Target {
        private boolean allTransactional = true;
        private boolean allNew = true;
        private final Set<String> annotations = new HashSet<>();

        void add(String annotation) {
            if (annotation == null) {
                allTransactional = false;
                return;
            }
            annotations.add(annotation);
            allNew &= NEW_TRANSACTION.matcher(annotation).find();
        }

        /** 부르는 쪽이 트랜잭션 안이면 합류하지 않는 설정만. 부르는 쪽도 같은 설정이면 이미 바라던 대로다. */
        boolean losesTransaction(boolean joined, String callerAnnotation) {
            return allTransactional
                    && (!joined || (allNew && !annotations.contains(callerAnnotation)));
        }
    }

    private static Optional<AnnotationExpr> transactional(NodeWithAnnotations<?> node) {
        return node.getAnnotationByName("Transactional");
    }

    private static boolean onSelf(MethodCallExpr call) {
        Optional<Expression> scope = call.getScope();
        return scope.isEmpty() || scope.get() instanceof ThisExpr;
    }

    /**
     * 익명 클래스·지역 클래스 안의 호출은 다른 객체의 메서드일 수 있고, {@code transactionTemplate.execute(…)} 안은 이미 트랜잭션이라
     * 뺀다.
     */
    private static boolean directlyIn(Node node, MethodDeclaration method) {
        for (Node n = node.getParentNode().orElse(null);
                n != null;
                n = n.getParentNode().orElse(null)) {
            if (n == method) {
                return true;
            }
            if (n instanceof MethodCallExpr c
                    && c != node
                    && c.getNameAsString().startsWith("execute")) {
                return false;
            }
            if (n instanceof ClassOrInterfaceDeclaration
                    || (n instanceof ObjectCreationExpr o
                            && o.getAnonymousClassBody().isPresent())) {
                return false;
            }
        }
        return false;
    }

    // ── 확인 없는 테스트 ──

    /** 결과를 확인하는 호출이 하나도 없는 JUnit 테스트의 메서드 이름 줄. */
    static List<Integer> javaTestsWithoutCheck(String content) {
        if (!content.contains("Test")) {
            return List.of();
        }
        CompilationUnit cu = parse(content).orElse(null);
        if (cu == null) {
            return List.of();
        }
        List<MethodDeclaration> methods = cu.findAll(MethodDeclaration.class);
        Set<String> local = new HashSet<>();
        methods.forEach(m -> local.add(m.getNameAsString()));
        // 확인하는 메서드에서 거꾸로 퍼뜨린다: 메서드마다 한 번만 본다
        Map<String, Set<String>> callers = new HashMap<>();
        Set<String> checking = new HashSet<>();
        Map<MethodDeclaration, Set<String>> unchecked = new IdentityHashMap<>();
        for (MethodDeclaration m : methods) {
            Set<String> calls = new HashSet<>();
            if (checksItself(m, local, calls)) {
                checking.add(m.getNameAsString());
            } else {
                unchecked.put(m, calls);
                calls.forEach(
                        c ->
                                callers.computeIfAbsent(c, k -> new HashSet<>())
                                        .add(m.getNameAsString()));
            }
        }
        Deque<String> queue = new ArrayDeque<>(checking);
        while (!queue.isEmpty()) {
            for (String caller : callers.getOrDefault(queue.pop(), Set.of())) {
                if (checking.add(caller)) {
                    queue.push(caller);
                }
            }
        }
        Set<Integer> lines = new TreeSet<>();
        unchecked.forEach(
                (m, calls) -> {
                    if (isPlainTest(m) && calls.stream().noneMatch(checking::contains)) {
                        lines.add(m.getName().getBegin().map(b -> b.line).orElse(1));
                    }
                });
        return List.copyOf(lines);
    }

    /** 이 메서드 몸통에 확인이 있거나, 확인하는지 알 수 없는 도우미를 부르는가. 같은 파일의 도우미 이름은 {@code calls}에 담는다. */
    private static boolean checksItself(MethodDeclaration m, Set<String> local, Set<String> calls) {
        if (!m.findAll(AssertStmt.class).isEmpty() || !m.findAll(ThrowStmt.class).isEmpty()) {
            return true;
        }
        for (MethodCallExpr call : m.findAll(MethodCallExpr.class)) {
            String name = call.getNameAsString();
            if (CHECK_NAME.matcher(name).find()) {
                return true;
            }
            if (!onSelf(call)) {
                continue;
            }
            if (local.contains(name)) {
                calls.add(name);
            } else if (!SETUP_NAMES.contains(name)) {
                return true; // 상속하거나 가져온 도우미: 확인하는지 알 수 없다
            }
        }
        return false;
    }

    private static boolean isPlainTest(MethodDeclaration m) {
        // 스프링이 만들어 주는 contextLoads는 뜨는지 보는 것이 확인이다
        return m.getAnnotations().stream()
                        .anyMatch(a -> TEST_ANNOTATIONS.contains(a.getName().getIdentifier()))
                && m.getAnnotations().stream()
                        .noneMatch(
                                a ->
                                        a.getName().getIdentifier().startsWith("Disabled")
                                                || a.getName().getIdentifier().equals("Ignore")
                                                || a.toString().contains("expected"))
                && !m.getNameAsString().equals("contextLoads")
                && m.getBody().isPresent();
    }

    /**
     * {@code it('…')}·{@code test('…')} 가운데 확인이 없는 것의 시작 줄. {@code skip}·{@code todo}·{@code each}는
     * 뺀다.
     */
    static List<Integer> jsTestsWithoutCheck(String content) {
        if (tooLong(content)) {
            return List.of();
        }
        String code = maskJs(content);
        List<int[]> tests = new ArrayList<>();
        StringBuilder outside = new StringBuilder();
        Matcher m = JS_TEST.matcher(code);
        int from = 0;
        while (m.find(from)) {
            // 첫 인자가 이름 문자열일 때만: test라는 변수·함수를 부르는 코드를 빼려고
            if (!NAMED.matcher(content).region(m.end(), content.length()).lookingAt()) {
                outside.append(code, from, m.end());
                from = m.end();
                continue;
            }
            int end = closing(code, m.end() - 1);
            if (end < 0) {
                return List.of(); // 괄호 짝이 맞지 않는 코드
            }
            outside.append(code, from, m.start()).append('\n');
            tests.add(new int[] {m.start(), end});
            from = end;
        }
        outside.append(code, from, code.length());
        Set<String> helpers = new HashSet<>();
        if (JS_CHECK.matcher(outside).find()) {
            Matcher f = JS_LOCAL_FUNCTION.matcher(outside);
            while (f.find()) {
                helpers.add(f.group(1) != null ? f.group(1) : f.group(2));
            }
        }
        LineIndex index = new LineIndex(code);
        Set<Integer> lines = new TreeSet<>();
        for (int[] t : tests) {
            String body = code.substring(t[0], t[1]);
            if (!JS_CHECK.matcher(body).find() && !callsAny(body, helpers)) {
                lines.add(index.lineAt(t[0]));
            }
        }
        return List.copyOf(lines);
    }

    private static boolean callsAny(String body, Set<String> helpers) {
        if (helpers.isEmpty()) {
            return false;
        }
        Matcher call = JS_CALL.matcher(body);
        while (call.find()) {
            if (helpers.contains(call.group(1))) {
                return true;
            }
        }
        return false;
    }

    /** 여는 괄호 위치 → 짝이 맞는 닫는 괄호 다음 위치. 짝이 없으면 -1. */
    private static int closing(String code, int open) {
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return i + 1;
            }
        }
        return -1;
    }

    /** 문자열·주석·정규식 내용을 같은 길이의 빈칸으로 바꾼다 (줄바꿈은 남긴다). */
    static String maskJs(String s) {
        StringBuilder out = new StringBuilder(s);
        char previous = '(';
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            int end = -1;
            if (s.startsWith("//", i)) {
                end = s.indexOf('\n', i);
                end = end < 0 ? s.length() : end;
            } else if (s.startsWith("/*", i)) {
                end = s.indexOf("*/", i + 2);
                end = end < 0 ? s.length() : end + 2;
            } else if (c == '"' || c == '\'' || c == '`') {
                end = quoted(s, i, c);
                previous = c;
            } else if (c == '/' && "(,=:[!&|?{};>".indexOf(previous) >= 0) {
                end = quoted(s, i, '/');
                previous = c;
            }
            if (end < 0) {
                if (!Character.isWhitespace(c)) {
                    previous = c;
                }
                i++;
                continue;
            }
            for (int j = i; j < end; j++) {
                if (s.charAt(j) != '\n') {
                    out.setCharAt(j, ' ');
                }
            }
            i = end;
        }
        return out.toString();
    }

    private static int quoted(String s, int start, char quote) {
        for (int j = start + 1; j < s.length(); j++) {
            char c = s.charAt(j);
            if (c == '\\') {
                j++;
            } else if (c == quote) {
                return j + 1;
            } else if (c == '\n' && quote != '`') {
                return j; // 닫지 않은 문자열·나눗셈: 그 줄에서 멈춘다
            }
        }
        return s.length();
    }

    // ── 공통 ──

    private static Optional<CompilationUnit> parse(String content) {
        if (tooLong(content)) {
            return Optional.empty();
        }
        ParserConfiguration config =
                new ParserConfiguration()
                        .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)
                        .setAttributeComments(false);
        try {
            ParseResult<CompilationUnit> result = new JavaParser(config).parse(content);
            return result.isSuccessful() ? result.getResult() : Optional.empty();
        } catch (RuntimeException | StackOverflowError e) {
            return Optional.empty();
        }
    }

    private static int line(Node node) {
        return node.getBegin().map(b -> b.line).orElse(1);
    }

    private static boolean tooLong(String content) {
        return content.length() > MAX_CHARS;
    }

    /** 주석을 같은 길이의 빈칸으로 (줄바꿈은 남긴다). 닫지 않은 주석은 끝까지. */
    private static String blankXmlComments(String xml) {
        int start = xml.indexOf("<!--");
        if (start < 0) {
            return xml;
        }
        StringBuilder out = new StringBuilder(xml);
        while (start >= 0) {
            int close = xml.indexOf("-->", start + 4);
            int end = close < 0 ? xml.length() : close + 3;
            for (int i = start; i < end; i++) {
                if (xml.charAt(i) != '\n') {
                    out.setCharAt(i, ' ');
                }
            }
            start = close < 0 ? -1 : xml.indexOf("<!--", end);
        }
        return out.toString();
    }

    /** 글자 위치 → 줄 번호(1부터). 줄 시작 위치를 한 번만 센다. */
    private static final class LineIndex {
        private final int[] starts;

        LineIndex(String text) {
            starts =
                    IntStream.concat(
                                    IntStream.of(0),
                                    IntStream.range(0, text.length())
                                            .filter(i -> text.charAt(i) == '\n')
                                            .map(i -> i + 1))
                            .toArray();
        }

        int lineAt(int index) {
            int at = Arrays.binarySearch(starts, index);
            return at >= 0 ? at + 1 : -at - 1;
        }
    }
}
