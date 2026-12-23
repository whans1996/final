package com.vibenote.analysis.practice;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TextBlockLiteralExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;
import com.github.javaparser.ast.stmt.AssertStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ThrowStmt;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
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

    /** 조각({@code <sql>})·포함({@code <include>})·포함할 때 넘기는 값({@code <property>}) 태그. */
    private static final Pattern XML_FRAGMENT_TAG =
            Pattern.compile("<(/?)(sql|include|property)(?=[\\s/>])([^>]{0,1000})>");

    private static final Pattern XML_NAME =
            Pattern.compile("\\s(?:id|refid|name)\\s{0,5}=\\s{0,5}[\"']([^\"']{1,300})[\"']");

    /** 이만큼 거슬러 올라가도 넘긴 값인지 모르면 잡지 않는다. */
    private static final int MAX_INCLUDE_WALK = 50;

    private static final Pattern RAW_PARAM =
            Pattern.compile("\\$\\{\\s{0,20}([^${}\\s]{1,200})\\s{0,20}\\}");
    private static final Set<String> SQL_ANNOTATIONS =
            Set.of("Select", "Insert", "Update", "Delete");

    private static final Pattern NEW_TRANSACTION =
            Pattern.compile("REQUIRES_NEW|NOT_SUPPORTED|NESTED|NEVER");

    /** 트랜잭션 없이 돌게 하는 설정 (#623). {@code SUPPORTS}는 부르는 쪽에 따라 달라 넣지 않는다. */
    private static final Pattern NO_TRANSACTION = Pattern.compile("NOT_SUPPORTED|NEVER");

    /** 트랜잭션이 없으면 없이 도는 설정: 트랜잭션 밖에서 불려도 잃는 것이 없다. */
    private static final Pattern WORKS_WITHOUT = Pattern.compile("NOT_SUPPORTED|NEVER|SUPPORTS");

    /** 콜백을 트랜잭션 안에서 부르는 것의 타입·변수·메서드 이름 (TransactionTemplate·txRunner). */
    private static final Pattern OPENS_TRANSACTION = Pattern.compile("[Tt]ransaction|^tx|Tx");

    /** 콜백을 다른 스레드에서 부르는 것의 타입·변수 이름. */
    private static final Pattern RUNS_ELSEWHERE = Pattern.compile("(?i)execut|pool|schedul");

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
                    "delete",
                    "print",
                    "log");

    private static final Pattern JS_TEST = Pattern.compile("(?<![\\w$.])(?:it|test)\\s{0,5}\\(");
    private static final Pattern JS_NAME = Pattern.compile("(?<![\\w$.])[A-Za-z_$][\\w$]*");

    /** 단순한 값 (문자열은 {@link #maskJs}가 빈칸으로 바꿔 두 칸 이상의 빈칸이다). */
    private static final String JS_PRIMITIVE =
            "(?:[ \\t]{0,5}(?:-?\\d|(?:true|false|null|undefined)(?![\\w$]))|[ \\t]{2,300}+(?=[\\n"
                    + ";,})]|$))";

    /**
     * 확인으로 보는 이름. {@code const expected = 3}·{@code { expected: 3 }}처럼 단순한 값을 정하기만 한 자리는 확인이 아니다
     * (#622). 함수·식을 담거나 그 값을 쓰는 자리는 비교일 수 있어 확인으로 본다.
     */
    private static final Pattern JS_CHECK =
            Pattern.compile(
                    "(?i)(?<![\\w$])(?!(?<=(?:const|let|var)\\s{1,5})[\\w$]{1,200}+(?:\\s{0,5}:[\\w\\[\\]<>|"
                        + " ]{1,60}+)?\\s{0,5}=(?:"
                            + JS_PRIMITIVE
                            + "|[ \\t]{0,5}[\\[{]))"
                            + "(?!(?<![?]\\s{0,5})[\\w$]{1,200}+\\s{0,5}:"
                            + JS_PRIMITIVE
                            + ")[\\w$]{0,200}?"
                            + "(?:expect|assert|verify|should|check|ensure|equal|(?:get|find)(?:All)?By)"
                            + "|(?<![\\w$.])(?:cy|t)\\s{0,5}\\.|(?<![\\w$.])throw\\s");

    private static final Pattern NAMED = Pattern.compile("\\s*[\"'`]");
    private static final Pattern JS_LOCAL_FUNCTION =
            Pattern.compile(
                    "(?:function\\s+([A-Za-z_$][\\w$]*)\\s*\\(|(?:const|let|var)\\s+([A-Za-z_$][\\w$]*)\\s*=\\s*(?:async\\s*)?(?:\\(|function|[A-Za-z_$][\\w$]*\\s*=>))");

    /** 테스트가 끝난 뒤 도는 훅. 앞 훅은 결과를 확인하지 못하지만 확인 개수를 정할 수 있다. */
    private static final Pattern JS_AFTER_HOOK =
            Pattern.compile("(?<![\\w$])after(?:Each|All)?\\s{0,5}\\(");

    private static final Pattern JS_BEFORE_HOOK =
            Pattern.compile("(?<![\\w$])before(?:Each|All)?\\s{0,5}\\(");
    private static final Pattern JS_ASSERTION_COUNT =
            Pattern.compile("expect\\s{0,5}\\.\\s{0,5}(?:hasAssertions|assertions)\\s{0,5}\\(");
    private static final Set<String> AFTER_ANNOTATIONS =
            Set.of("AfterEach", "AfterAll", "After", "AfterClass");

    /** 다른 파일에서 가져온 이름과 그 경로. 패키지에서 가져온 것은 {@link #OWN_PATH}로 뺀다. */
    private static final Pattern JS_IMPORT =
            Pattern.compile(
                    "(?<![\\w$.])(?:import\\s([^'\"`;()]{1,500}?)\\sfrom\\s{0,20}|(?:const|let|var)\\s([^'\"`;()=]{1,500})=\\s{0,20}(?:await\\s{1,20})?(?:require|import)\\s{0,5}\\(\\s{0,20})['\"]([^'\"\\n"
                        + "]{1,300})['\"]");

    private static final Pattern OWN_PATH = Pattern.compile("^(?:[./~#]|@/|src/)");
    private static final Pattern TEST_HELPER_PATH =
            Pattern.compile("(?i)test|spec|helper|support|fixture|assert|matcher");

    /** {@code a as b}·{@code a: b}의 앞 이름 (이 파일에서 쓰는 이름은 뒤쪽이다). */
    private static final Pattern JS_RENAMED = Pattern.compile("[\\w$*]{1,200}(?:\\s+as\\s|\\s*:)");

    private static final Pattern NOTHING = Pattern.compile("(?!)");

    /** 결과를 넘겨도 확인이 아닌 흔한 정적 호출. */
    private static final Set<String> SETUP_CLASSES =
            Set.of("Thread", "System", "Mockito", "MockitoAnnotations", "Files", "Collections");

    /** 화살표 함수의 식 하나를 이보다 길게 읽지 않는다. */
    private static final int MAX_JS_EXPRESSION = 2_000;

    private PracticeCodeScan() {}

    // ── MyBatis ${} ──

    /**
     * 매퍼 XML 문장의 {@code ${}}. 주석과, 그 SQL 조각을 부르는 {@code <include>}가 {@code <property>}로 넘긴 값은 뺀다.
     */
    static List<Integer> rawParamsInXml(String content) {
        if (tooLong(content) || !content.contains("${") || !XML_MAPPER.matcher(content).find()) {
            return List.of();
        }
        String code = blankXmlComments(content);
        Fragments fragments = new Fragments(code);
        LineIndex index = new LineIndex(code);
        Set<Integer> lines = new TreeSet<>();
        Matcher m = RAW_PARAM.matcher(code);
        while (m.find()) {
            if (!fragments.passes(m.group(1), m.start())) {
                lines.add(index.lineAt(m.start()));
            }
        }
        return List.copyOf(lines);
    }

    /** 같은 파일의 SQL 조각과, 조각을 부르며 넘긴 값. 넘긴 값은 그 조각과 조각이 다시 부른 조각에서만 듣는다. */
    private static final class Fragments {
        /** {시작 위치 → (끝 위치, 조각 이름)}. */
        private final TreeMap<Integer, Region> regions = new TreeMap<>();

        /** 조각 이름 → 부르며 넘긴 값 이름. */
        private final Map<String, Set<String>> passed = new HashMap<>();

        /** 조각 이름 → 이 조각을 부르는 조각. */
        private final Map<String, Set<String>> includedBy = new HashMap<>();

        /** 이 파일에서 부르는 조각 이름. */
        private final Set<String> included = new HashSet<>();

        private record Region(int end, String id) {}

        Fragments(String code) {
            Matcher m = XML_FRAGMENT_TAG.matcher(code);
            int sqlStart = -1;
            String sql = null;
            String include = null;
            while (m.find()) {
                boolean close = !m.group(1).isEmpty();
                String name = close ? null : name(m.group(3));
                switch (m.group(2)) {
                    case "sql" -> {
                        if (close && sql != null) {
                            regions.put(sqlStart, new Region(m.start(), sql));
                        }
                        sql = name;
                        sqlStart = m.end();
                    }
                    case "include" -> {
                        include = m.group(3).endsWith("/") ? null : name;
                        if (name != null) {
                            included.add(name);
                        }
                        if (name != null && sql != null) {
                            includedBy.computeIfAbsent(name, k -> new HashSet<>()).add(sql);
                        }
                    }
                    default -> {
                        if (include != null && name != null) {
                            passed.computeIfAbsent(include, k -> new HashSet<>()).add(name);
                        }
                    }
                }
            }
        }

        /** {@code id}·{@code refid}·{@code name} 값. {@code refid}의 네임스페이스는 뗀다. */
        private static String name(String attributes) {
            Matcher m = XML_NAME.matcher(attributes);
            return m.find() ? m.group(1).substring(m.group(1).lastIndexOf('.') + 1) : null;
        }

        /** 이 자리의 {@code ${name}}이 부르는 쪽에서 넘긴 값인가. 이 파일에서 아무도 부르지 않는 조각은 다른 매퍼가 넘길 수 있어 그렇다고 본다. */
        boolean passes(String name, int at) {
            Map.Entry<Integer, Region> in = regions.floorEntry(at);
            if (in == null || at >= in.getValue().end()) {
                return false;
            }
            Set<String> seen = new HashSet<>(Set.of(in.getValue().id()));
            Deque<String> todo = new ArrayDeque<>(seen);
            while (!todo.isEmpty()) {
                String id = todo.pop();
                if (!included.contains(id) || passed.getOrDefault(id, Set.of()).contains(name)) {
                    return true;
                }
                for (String by : includedBy.getOrDefault(id, Set.of())) {
                    if (seen.size() >= MAX_INCLUDE_WALK) {
                        return true;
                    }
                    if (seen.add(by)) {
                        todo.push(by);
                    }
                }
            }
            return false;
        }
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
        Map<String, String> types = declaredTypes(cu);
        Set<Integer> lines = new TreeSet<>();
        for (ClassOrInterfaceDeclaration type : cu.findAll(ClassOrInterfaceDeclaration.class)) {
            String typeOwn = transactional(type).map(Object::toString).orElse("");
            Map<String, Target> targets = new HashMap<>();
            for (MethodDeclaration m : type.getMethods()) {
                String own = transactional(m).map(Object::toString).orElse(null);
                targets.computeIfAbsent(
                                key(m.getNameAsString(), m.getParameters().size()),
                                k -> new Target())
                        .add(own);
                // 메서드 참조는 매개변수 수를 알 수 없어 이름이 같은 것을 모두 본다
                targets.computeIfAbsent(m.getNameAsString(), k -> new Target()).add(own);
            }
            for (MethodDeclaration caller : type.getMethods()) {
                if (caller.isPrivate()) {
                    continue;
                }
                // 메서드 설정이 클래스 설정을 덮어쓴다
                String own = transactional(caller).map(Object::toString).orElse(typeOwn);
                boolean joined = !own.isEmpty() && !NO_TRANSACTION.matcher(own).find();
                for (MethodCallExpr call : caller.findAll(MethodCallExpr.class)) {
                    Target target =
                            targets.get(key(call.getNameAsString(), call.getArguments().size()));
                    if (target != null
                            && onSelf(call)
                            && target.losesTransaction(place(call, caller, types), joined, own)) {
                        lines.add(line(call));
                    }
                }
                for (MethodReferenceExpr reference : caller.findAll(MethodReferenceExpr.class)) {
                    Target target = targets.get(reference.getIdentifier());
                    if (target != null
                            && reference.getScope() instanceof ThisExpr
                            && target.losesTransaction(
                                    place(reference, caller, types), joined, own)) {
                        lines.add(line(reference));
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
        private boolean allWithout = true;
        private final Set<String> annotations = new HashSet<>();

        void add(String annotation) {
            if (annotation == null) {
                allTransactional = false;
                return;
            }
            annotations.add(annotation);
            allNew &= NEW_TRANSACTION.matcher(annotation).find();
            allWithout &= WORKS_WITHOUT.matcher(annotation).find();
        }

        /**
         * 부르는 쪽이 트랜잭션 안이면 합류하지 않는 설정만. 부르는 쪽도 같은 설정이면 이미 바라던 대로다. 트랜잭션 없이 돌기를 바란 메서드는 부르는 쪽에 트랜잭션이
         * 없으면 잃는 것이 없다 (#623).
         */
        boolean losesTransaction(Place place, boolean joined, String callerAnnotation) {
            if (!allTransactional || place == Place.UNKNOWN) {
                return false;
            }
            if (place == Place.ELSEWHERE || !joined) {
                return !allWithout;
            }
            return allNew && !annotations.contains(callerAnnotation);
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
     * 익명 클래스·지역 클래스 안의 호출은 다른 객체의 메서드일 수 있고, {@code transactionTemplate.execute(…)}에 넘긴 람다 안은 이미
     * 트랜잭션이라 뺀다. 일반 실행기({@code executor.execute(…)})에 넘긴 람다는 다른 스레드에서 돌아 트랜잭션이 없다.
     */
    private static Place place(Node node, MethodDeclaration method, Map<String, String> types) {
        boolean inLambda = node instanceof MethodReferenceExpr;
        for (Node n = node.getParentNode().orElse(null);
                n != null;
                n = n.getParentNode().orElse(null)) {
            if (n == method) {
                return Place.HERE;
            }
            if (n instanceof LambdaExpr) {
                inLambda = true;
            } else if (inLambda && n instanceof MethodCallExpr c) {
                inLambda = false;
                String receiver = receiver(c, types);
                if (OPENS_TRANSACTION.matcher(receiver).find()) {
                    return Place.UNKNOWN;
                }
                if (!onSelf(c) && RUNS_ELSEWHERE.matcher(receiver).find()) {
                    return Place.ELSEWHERE;
                }
                if (receiver.isEmpty() && c.getNameAsString().startsWith("execute")) {
                    return Place.UNKNOWN; // 무엇인지 알 수 없는 것의 execute: 트랜잭션 템플릿일 수 있다
                }
            }
            if (n instanceof ClassOrInterfaceDeclaration
                    || (n instanceof ObjectCreationExpr o
                            && o.getAnonymousClassBody().isPresent())) {
                return Place.UNKNOWN;
            }
        }
        return Place.UNKNOWN;
    }

    /** 자기 호출이 도는 자리. */
    private enum Place {
        /** 부르는 메서드와 같은 흐름. */
        HERE,
        /** 다른 스레드: 부르는 쪽 트랜잭션이 이어지지 않는다. */
        ELSEWHERE,
        /** 다른 객체이거나 새로 연 트랜잭션 안이라 잡지 않는 자리. */
        UNKNOWN
    }

    /** 이 파일에 선언된 필드·매개변수·변수의 이름 → 타입. {@code var}는 타입을 알 수 없어 뺀다. */
    private static Map<String, String> declaredTypes(CompilationUnit cu) {
        Map<String, String> types = new HashMap<>();
        cu.findAll(VariableDeclarator.class)
                .forEach(
                        v -> types.merge(v.getNameAsString(), v.getTypeAsString(), String::concat));
        cu.findAll(Parameter.class)
                .forEach(
                        p -> types.merge(p.getNameAsString(), p.getTypeAsString(), String::concat));
        types.values().removeIf(type -> type.isEmpty() || type.equals("var"));
        return types;
    }

    /** 콜백을 받는 쪽: 변수면 선언한 타입, 모르면 이름에서 짐작되는 것, 이 객체면 메서드 이름. 그래도 모르면 빈 문자열. */
    private static String receiver(MethodCallExpr call, Map<String, String> types) {
        if (onSelf(call)) {
            return call.getNameAsString() + "()";
        }
        Expression scope = call.getScope().orElseThrow();
        String name = "";
        if (scope instanceof NameExpr n) {
            name = n.getNameAsString();
        } else if (scope instanceof FieldAccessExpr f) {
            name = f.getNameAsString();
        } else if (scope instanceof MethodCallExpr m) {
            name = m.getNameAsString();
        } else if (scope instanceof ObjectCreationExpr o) {
            return o.getTypeAsString();
        }
        String type = types.get(name);
        if (type != null) {
            return type;
        }
        return OPENS_TRANSACTION.matcher(name).find() || RUNS_ELSEWHERE.matcher(name).find()
                ? name
                : "";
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
        spread(checking, callers);
        Set<Node> covered = classesCheckedAfterwards(methods, local);
        Set<Integer> lines = new TreeSet<>();
        unchecked.forEach(
                (m, calls) -> {
                    if (isPlainTest(m)
                            && calls.stream().noneMatch(checking::contains)
                            && !within(m, covered)) {
                        lines.add(m.getName().getBegin().map(b -> b.line).orElse(1));
                    }
                });
        return List.copyOf(lines);
    }

    /**
     * {@code @AfterEach} 같은 메서드가 직접 또는 같은 파일의 도우미로 확인하는 클래스. 정리만 하는 메서드가 많아, 확인하는지 알 수 없는 도우미는 세지
     * 않는다.
     */
    private static Set<Node> classesCheckedAfterwards(
            List<MethodDeclaration> methods, Set<String> local) {
        Set<Node> classes = Collections.newSetFromMap(new IdentityHashMap<>());
        if (methods.stream().noneMatch(PracticeCodeScan::isAfterHook)) {
            return classes;
        }
        Map<String, Set<String>> callers = new HashMap<>();
        Set<String> checking = new HashSet<>();
        for (MethodDeclaration m : methods) {
            String name = m.getNameAsString();
            if (!m.findAll(AssertStmt.class).isEmpty()) {
                checking.add(name);
            }
            for (MethodCallExpr call : m.findAll(MethodCallExpr.class)) {
                String called = call.getNameAsString();
                if (onSelf(call) && local.contains(called)) {
                    callers.computeIfAbsent(called, k -> new HashSet<>()).add(name);
                } else if (CHECK_NAME.matcher(called).find()) {
                    checking.add(name);
                }
            }
        }
        spread(checking, callers);
        for (MethodDeclaration m : methods) {
            if (isAfterHook(m) && checking.contains(m.getNameAsString())) {
                m.getParentNode().ifPresent(classes::add);
            }
        }
        return classes;
    }

    private static boolean isAfterHook(MethodDeclaration m) {
        return m.getAnnotations().stream()
                .anyMatch(a -> AFTER_ANNOTATIONS.contains(a.getName().getIdentifier()));
    }

    private static boolean within(Node node, Set<Node> classes) {
        if (classes.isEmpty()) {
            return false;
        }
        for (Node n = node; n != null; n = n.getParentNode().orElse(null)) {
            if (classes.contains(n)) {
                return true;
            }
        }
        return false;
    }

    /** 확인하는 이름에서 부르는 쪽으로 퍼뜨린다. */
    private static void spread(Set<String> checking, Map<String, Set<String>> callers) {
        Deque<String> todo = new ArrayDeque<>(checking);
        while (!todo.isEmpty()) {
            for (String caller : callers.getOrDefault(todo.pop(), Set.of())) {
                if (checking.add(caller)) {
                    todo.push(caller);
                }
            }
        }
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
                if (handsResultToOtherClass(call)) {
                    return true;
                }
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

    /** {@code Results.three(calc.add(1, 2));}처럼 돌려받는 값 없이 다른 클래스에 값을 넘긴다: 그 안에서 확인할 수 있다. */
    private static boolean handsResultToOtherClass(MethodCallExpr call) {
        return !call.getArguments().isEmpty()
                && call.getParentNode().filter(ExpressionStmt.class::isInstance).isPresent()
                && call.getScope()
                        .filter(NameExpr.class::isInstance)
                        .map(scope -> ((NameExpr) scope).getNameAsString())
                        .filter(name -> Character.isUpperCase(name.charAt(0)))
                        .filter(name -> !SETUP_CLASSES.contains(name))
                        .isPresent();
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
        String shared = outside.toString();
        Set<String> imported = new HashSet<>();
        Set<String> fromHelperFiles = new HashSet<>();
        collectImports(content, code, imported, fromHelperFiles);
        Set<String> helpers = jsReaching(shared, JS_CHECK, fromHelperFiles);
        // 가져온 것을 (이어서라도) 쓰는 이름. 하나뿐이면 시험 대상이고, 둘부터는 하나가 확인하는 도우미일 수 있다
        Set<String> outsideNames = jsReaching(shared, NOTHING, imported);
        Set<String> maybeChecking = new HashSet<>(helpers);
        maybeChecking.addAll(outsideNames);
        int[] covered = new int[code.length() + 1];
        coverByHooks(code, JS_AFTER_HOOK, JS_CHECK, maybeChecking, covered);
        coverByHooks(code, JS_BEFORE_HOOK, JS_ASSERTION_COUNT, Set.of(), covered);
        Arrays.parallelPrefix(covered, Integer::sum);
        LineIndex index = new LineIndex(code);
        Set<Integer> lines = new TreeSet<>();
        for (int[] t : tests) {
            String body = code.substring(t[0], t[1]);
            if (covered[t[0]] == 0
                    && !JS_CHECK.matcher(body).find()
                    && !names(body, helpers, 1)
                    && !names(body, outsideNames, 2)) {
                lines.add(index.lineAt(t[0]));
            }
        }
        return List.copyOf(lines);
    }

    /** 확인하는 훅이 걸린 범위(훅을 감싼 가장 안쪽 중괄호, 없으면 파일 전체)를 {@code covered}에 시작 +1·끝 -1로 적는다. */
    private static void coverByHooks(
            String code, Pattern hook, Pattern check, Set<String> helpers, int[] covered) {
        Matcher m = hook.matcher(code);
        if (!m.find()) {
            return;
        }
        int[] close = closings(code);
        Deque<Integer> braces = new ArrayDeque<>();
        int at = 0;
        int from = 0;
        while (m.find(from)) {
            int end = close[m.end() - 1];
            String body = code.substring(m.end(), end < 0 ? code.length() : end);
            boolean checks = check.matcher(body).find() || names(body, helpers, 1);
            for (; at < m.start(); at++) {
                if (code.charAt(at) == '{' && close[at] >= 0) {
                    braces.push(at);
                }
                while (!braces.isEmpty() && close[braces.peek()] <= at) {
                    braces.pop();
                }
            }
            if (checks) {
                covered[end < 0 || braces.isEmpty() ? 0 : braces.peek()]++;
                covered[end < 0 || braces.isEmpty() ? code.length() : close[braces.peek()]]--;
            }
            if (end < 0) {
                return;
            }
            from = end;
        }
    }

    /** {@code body}가 {@code wanted}의 이름을 서로 다른 것으로 {@code atLeast}개 이상 쓰는가. */
    private static boolean names(String body, Set<String> wanted, int atLeast) {
        if (wanted.size() < atLeast) {
            return false;
        }
        Set<String> seen = new HashSet<>();
        Matcher name = JS_NAME.matcher(body);
        while (name.find()) {
            if (wanted.contains(name.group()) && seen.add(name.group()) && seen.size() >= atLeast) {
                return true;
            }
        }
        return false;
    }

    /** 이 프로젝트의 다른 파일에서 가져온 이름. {@code code}는 주석과 문자열을 지운 같은 길이의 코드다. */
    private static void collectImports(
            String content, String code, Set<String> imported, Set<String> fromHelperFiles) {
        Matcher m = JS_IMPORT.matcher(content);
        while (m.find()) {
            if (code.charAt(m.start()) != content.charAt(m.start())
                    || !OWN_PATH.matcher(m.group(3)).find()) {
                continue;
            }
            String clause = m.group(1) != null ? m.group(1) : m.group(2);
            Matcher name = JS_NAME.matcher(JS_RENAMED.matcher(clause).replaceAll(" "));
            while (name.find()) {
                imported.add(name.group());
                if (TEST_HELPER_PATH.matcher(m.group(3)).find()) {
                    fromHelperFiles.add(name.group());
                }
            }
        }
    }

    /**
     * {@code seeds}와, 테스트 밖 함수 가운데 {@code wanted}에 이르는 것의 이름: 본문에 {@code wanted}가 있거나, 그런 함수나
     * {@code seeds}를 부르거나 넘긴다. 이름이 같은 함수는 하나로 보고, 끝을 알 수 없는 함수는 이른다고 본다 (잘못 짚지 않으려고).
     */
    private static Set<String> jsReaching(String code, Pattern wanted, Set<String> seeds) {
        Matcher check = wanted.matcher(code);
        boolean hasCheck = check.find();
        if (!hasCheck && seeds.isEmpty()) {
            return Set.of();
        }
        Set<String> checking = new HashSet<>(seeds);
        List<JsFunction> functions = new ArrayList<>();
        int[] close = closings(code);
        Matcher f = JS_LOCAL_FUNCTION.matcher(code);
        while (f.find()) {
            String name = f.group(1) != null ? f.group(1) : f.group(2);
            int end = jsFunctionEnd(code, f.end(), close);
            if (end < 0) {
                checking.add(name);
            } else {
                functions.add(new JsFunction(name, f.start(), end));
            }
        }
        Set<String> known = new HashSet<>();
        functions.forEach(x -> known.add(x.name()));
        known.addAll(checking);

        // 앞에서부터 훑으며 지금 자리를 감싼 가장 안쪽 함수에 확인과 이름을 붙인다
        Map<String, Set<String>> usedBy = new HashMap<>();
        Deque<JsFunction> open = new ArrayDeque<>();
        int next = 0;
        Matcher name = JS_NAME.matcher(code);
        boolean hasName = name.find();
        while (hasCheck || hasName) {
            boolean checkFirst = hasCheck && (!hasName || check.start() <= name.start());
            int at = checkFirst ? check.start() : name.start();
            while (next < functions.size() && functions.get(next).start() <= at) {
                JsFunction inner = functions.get(next++);
                closeBefore(open, inner.start());
                if (!open.isEmpty()) {
                    use(usedBy, inner.name(), open.peek().name());
                }
                open.push(inner);
            }
            closeBefore(open, at);
            if (checkFirst) {
                if (!open.isEmpty()) {
                    checking.add(open.peek().name());
                }
                hasCheck = check.find();
            } else {
                if (!open.isEmpty() && known.contains(name.group())) {
                    use(usedBy, name.group(), open.peek().name());
                }
                hasName = name.find();
            }
        }
        spread(checking, usedBy);
        return checking;
    }

    private record JsFunction(String name, int start, int end) {}

    private static void closeBefore(Deque<JsFunction> open, int at) {
        while (!open.isEmpty() && open.peek().end() <= at) {
            open.pop();
        }
    }

    private static void use(Map<String, Set<String>> usedBy, String used, String by) {
        usedBy.computeIfAbsent(used, k -> new HashSet<>()).add(by);
    }

    /** {@link #JS_LOCAL_FUNCTION}이 끝난 자리부터 본 함수의 끝. 알 수 없으면 -1. */
    private static int jsFunctionEnd(String code, int after, int[] close) {
        int at = after;
        if (code.charAt(after - 1) != '>') {
            int open = code.charAt(after - 1) == '(' ? after - 1 : within(code, "(", after);
            if (open < 0 || close[open] < 0) {
                return -1;
            }
            at = close[open] + 1;
            int arrow = within(code, "=>", at);
            int brace = within(code, "{", at);
            if (arrow < 0 || (brace >= 0 && brace < arrow)) {
                return brace < 0 || close[brace] < 0 ? -1 : close[brace] + 1;
            }
            at = arrow + 2;
        }
        while (at < code.length() && Character.isWhitespace(code.charAt(at))) {
            at++;
        }
        if (at < code.length() && code.charAt(at) == '{') {
            return close[at] < 0 ? -1 : close[at] + 1;
        }
        // 식 하나: 괄호는 건너뛰고 ;·,·닫는 괄호나 이어지지 않는 줄바꿈에서 끝난다
        int limit = at + MAX_JS_EXPRESSION;
        for (int i = at; i < code.length(); i++) {
            char c = code.charAt(i);
            if (i > limit) {
                return -1;
            }
            if (c == '(' || c == '[' || c == '{') {
                if (close[i] < 0) {
                    return -1;
                }
                limit += close[i] - i;
                i = close[i];
            } else if (c == ';' || c == ',' || c == ')' || c == ']' || c == '}') {
                return i;
            } else if (c == '\n' && !continues(code, i)) {
                return i;
            }
        }
        return code.length();
    }

    /** {@code from}부터 200자 안에서 찾은 자리. 없으면 -1. */
    private static int within(String code, String piece, int from) {
        int i = code.substring(from, Math.min(code.length(), from + 200)).indexOf(piece);
        return i < 0 ? -1 : from + i;
    }

    /** 다음 줄이 앞 식을 이어 쓰는가 ({@code .then(…)}·{@code ? a : b}·{@code && …}). */
    private static boolean continues(String code, int newline) {
        int i = newline;
        int limit = Math.min(code.length(), newline + 200);
        while (i < limit && Character.isWhitespace(code.charAt(i))) {
            i++;
        }
        return i < limit && ".?:&|+-*/=<>".indexOf(code.charAt(i)) >= 0;
    }

    /** 여는 괄호({@code ([{})마다 짝이 맞는 닫는 괄호 위치. 짝이 없거나 괄호가 아니면 -1. */
    private static int[] closings(String code) {
        int[] close = new int[code.length()];
        Arrays.fill(close, -1);
        Deque<Integer> open = new ArrayDeque<>();
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '(' || c == '[' || c == '{') {
                open.push(i);
            } else if (c == ')' || c == ']' || c == '}') {
                if (open.isEmpty() || "([{".indexOf(code.charAt(open.peek())) != ")]}".indexOf(c)) {
                    return close; // 짝이 맞지 않으면 그 뒤는 모른다
                }
                close[open.pop()] = i;
            }
        }
        return close;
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
            } else if (c == '/'
                    && "(,=:[!&|?{};>".indexOf(previous) >= 0
                    && !(previous == '}' && s.startsWith("/>", i))) { // JSX의 <A b={c} />는 정규식이 아니다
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
