package com.vibenote.analysis.full;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.flow.FileSymbol;
import com.vibenote.analysis.flow.FileSymbols;
import com.vibenote.analysis.flow.SymbolLocator;
import com.vibenote.analysis.structure.StructureLinks;
import com.vibenote.analysis.structure.WorkBudget;
import com.vibenote.analysis.structure.js.JsCall;
import com.vibenote.analysis.structure.js.JsFunction;
import com.vibenote.analysis.structure.js.JsImport;
import com.vibenote.analysis.structure.js.JsModule;
import com.vibenote.analysis.structure.js.JsModuleReader;
import com.vibenote.analysis.structure.js.JsToken;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * JS·TS 함수 본문에서 부르는, 다른 파일에서 가져온 함수를 찾는다 (AS-1 AC6). import가 저장소 파일로 풀리고 그 파일에 그 함수가 하나만 선언돼 있을 때만
 * 잇는다. 패키지 함수, 타입만 가져온 이름, 안에서 다시 선언한 이름은 건너뛴다.
 */
final class JsServerCalls {

    /** 요청 경로에 필요한 파일만 읽으므로 구조 분석보다 작은 예산을 둔다. */
    private static final long MAX_STEPS = 5_000_000;

    private static final Duration MAX_TIME = Duration.ofSeconds(3);

    private static final Pattern DEFAULT_FUNCTION =
            Pattern.compile(
                    "\\bexport\\s+default\\s+(?:async\\s+)?function\\s*\\*?\\s*([A-Za-z_$][\\w$]*)");
    private static final Pattern DEFAULT_NAME =
            Pattern.compile(
                    "\\bexport\\s+default\\s+(?!async\\b|function\\b|class\\b|new\\b|await\\b)([A-Za-z_$][\\w$]*)\\s*(?:;|\\n"
                        + "|$)");

    /** 함수 하나에서 살펴보는 서로 다른 호출 수. */
    private static final int MAX_CANDIDATES = 200;

    /** 안쪽 함수를 따라 들어가는 깊이. */
    private static final int MAX_NESTED = 50;

    /** 실제 일에 앞서 부르는 준비 함수 이름. */
    private static final Pattern PREPARES =
            Pattern.compile(
                    "(?i)^(?:connect|init|auth|session|get(?:server|current)?(?:session|user|auth)(?![a-z])"
                        + "|with(?:auth|session|user|error)|verify|require|check|validate|assert|parse|ensure|rate|cors|log(?!in|out))");

    /** 찾은 함수. */
    record Target(AnalysisFile file, FileSymbol function) {}

    private final Map<String, Long> paths = new HashMap<>();
    private final Map<Long, AnalysisFile> byId;
    private final Map<Long, Optional<JsModule>> modules = new HashMap<>();
    private final Map<Long, Source> sources = new HashMap<>();
    private final WorkBudget budget = new WorkBudget(MAX_STEPS, MAX_TIME);

    JsServerCalls(Map<Long, AnalysisFile> byId) {
        this.byId = byId;
        byId.values().forEach(f -> paths.put(f.getPath(), f.getId()));
    }

    /**
     * {@code at} 본문의 호출 중 처음으로 확인되는 것. 연결·로그인 확인 같은 준비 함수({@link #PREPARES})는 뒤에 다른 함수가 있으면 건너뛴다.
     * 어느 함수인지 정할 수 없는 호출은 지나친다.
     */
    Target next(AnalysisFile from, FileSymbol at) {
        JsModule module = module(from);
        if (module == null) {
            return null;
        }
        List<JsCall> calls = executed(from, module, at);
        Target prepares = null;
        Set<String> tried = new HashSet<>();
        for (JsCall call : calls) {
            Map.Entry<JsImport, String> imported = module.importOf(call.receiver()).orElse(null);
            if (imported == null
                    || imported.getKey().typeOnly()
                    || module.lookup(call.receiver(), call.start()).isPresent()
                    || !tried.add(call.receiver() + "." + call.member())) {
                continue;
            }
            if (tried.size() > MAX_CANDIDATES) {
                break;
            }
            AnalysisFile file =
                    JsModuleReader.target(from.getPath(), imported.getKey().specifier(), paths)
                            .map(byId::get)
                            .orElse(null);
            FileSymbol function =
                    file == null ? null : function(file, imported.getValue(), call.member());
            if (function == null) {
                continue;
            }
            Target target = new Target(file, function);
            if (!PREPARES.matcher(function.name()).find()) {
                return target;
            }
            if (prepares == null) {
                prepares = target;
            }
        }
        return prepares;
    }

    /**
     * {@code at}이 실행되면 불리는 호출, 불리는 순서. 안에 선언만 한 함수({@code const later = () => remove()})와 객체에 담은
     * 함수의 호출은 빼고, 그 함수를 이 안에서 부르면 부른 자리에 넣는다. 다른 호출에 바로 넘긴 함수({@code run(async () => save())})는
     * 실행된다고 본다.
     */
    private static List<JsCall> executed(AnalysisFile file, JsModule module, FileSymbol at) {
        String content = file.getContent();
        int from = lineStart(content, at.startLine());
        int to = lineStart(content, at.endLine() + 1);
        List<JsFunction> functions =
                module.functions().stream()
                        .filter(f -> from <= f.start() && f.end() <= to)
                        .sorted(
                                Comparator.comparingInt(JsFunction::start)
                                        .thenComparing(
                                                Comparator.comparingInt(JsFunction::end)
                                                        .reversed()))
                        .toList();
        List<JsCall> calls =
                module.calls().stream()
                        .filter(c -> from <= c.start() && c.start() < to)
                        .sorted(Comparator.comparingInt(JsCall::start))
                        .toList();
        // 시작 순서로 훑으며 지금 자리를 감싼 함수를 쌓아 둔다
        Map<JsFunction, List<JsCall>> byOwner = new IdentityHashMap<>();
        List<JsCall> outside = new ArrayList<>();
        List<JsFunction> outer = new ArrayList<>();
        Deque<JsFunction> open = new ArrayDeque<>();
        int next = 0;
        for (JsCall call : calls) {
            while (next < functions.size() && functions.get(next).start() <= call.start()) {
                push(open, functions.get(next++), outer);
            }
            while (!open.isEmpty() && open.peek().end() <= call.start()) {
                open.pop();
            }
            (open.isEmpty()
                            ? outside
                            : byOwner.computeIfAbsent(open.peek(), k -> new ArrayList<>()))
                    .add(call);
        }
        while (next < functions.size()) {
            push(open, functions.get(next++), outer);
        }
        Walk walk = new Walk(module, functions, byOwner);
        JsFunction named =
                outer.stream().filter(f -> at.name().equals(f.name())).findFirst().orElse(null);
        if (named != null) {
            walk.enter(named);
        } else {
            walk.visit(outside);
            // 이름 없는 함수 하나뿐이면(객체의 메서드) 그것이 이 함수다. 한 줄에 여럿이면 어느 것인지 알 수 없다
            if (outer.size() == 1) {
                walk.enter(outer.getFirst());
            }
        }
        return walk.out;
    }

    private static void push(Deque<JsFunction> open, JsFunction f, List<JsFunction> outer) {
        while (!open.isEmpty() && open.peek().end() <= f.start()) {
            open.pop();
        }
        if (open.isEmpty()) {
            outer.add(f);
        }
        open.push(f);
    }

    /** 실행되는 함수만 따라가며 호출을 모은다. */
    private static final class Walk {
        private final JsModule module;
        private final Map<JsFunction, List<JsCall>> byOwner;
        private final Map<String, List<JsFunction>> named = new HashMap<>();
        private final Map<Integer, JsFunction> byStart = new HashMap<>();
        private final Set<JsFunction> entered = Collections.newSetFromMap(new IdentityHashMap<>());
        private final List<JsCall> out = new ArrayList<>();
        private int depth;

        Walk(JsModule module, List<JsFunction> functions, Map<JsFunction, List<JsCall>> byOwner) {
            this.module = module;
            this.byOwner = byOwner;
            for (JsFunction f : functions) {
                byStart.put(f.start(), f);
                if (f.name() != null) {
                    named.computeIfAbsent(f.name(), k -> new ArrayList<>()).add(f);
                }
            }
        }

        void enter(JsFunction f) {
            if (depth < MAX_NESTED && entered.add(f)) {
                depth++;
                visit(byOwner.getOrDefault(f, List.of()));
                depth--;
            }
        }

        void visit(List<JsCall> calls) {
            for (JsCall call : calls) {
                out.add(call);
                List<JsFunction> local = named.getOrDefault(call.receiver(), List.of());
                if (call.member() == null
                        && local.size() == 1
                        && module.lookup(call.receiver(), call.start()).isPresent()) {
                    enter(local.getFirst());
                }
                for (List<JsToken> arg : call.args()) {
                    JsFunction passed = passed(arg);
                    if (passed != null) {
                        enter(passed);
                    }
                }
            }
        }

        /** 인자가 바로 쓴 함수면 그 함수 ({@code async}·{@code function 이름} 뒤 매개변수 자리에서 찾는다). */
        private JsFunction passed(List<JsToken> arg) {
            for (int i = 0; i < Math.min(arg.size(), 5); i++) {
                JsFunction f = byStart.get(arg.get(i).start());
                if (f != null) {
                    return f;
                }
                if (!arg.get(i).is("async")
                        && !arg.get(i).is("function")
                        && !arg.get(i).is("*")
                        && !(i > 0 && arg.get(i - 1).is("function"))) {
                    return null;
                }
            }
            return null;
        }
    }

    /** 줄(1부터)이 시작하는 위치. 끝을 넘으면 본문 길이. */
    private static int lineStart(String content, int line) {
        int at = 0;
        for (int i = 1; i < line; i++) {
            int newline = content.indexOf('\n', at);
            if (newline < 0) {
                return content.length();
            }
            at = newline + 1;
        }
        return at;
    }

    private FileSymbol function(AnalysisFile file, String exported, String member) {
        Source source = sources.computeIfAbsent(file.getId(), id -> Source.of(file));
        if (exported.equals("*")) {
            return member == null ? null : source.topLevel(member);
        }
        String name = exported.equals("default") ? source.defaultName() : exported;
        if (name == null) {
            return null;
        }
        // 객체의 메서드는 그 객체 바로 아래에 있는 것만 본다 (안쪽 객체나 같은 파일의 다른 함수로 잇지 않는다)
        return member == null ? source.topLevel(name) : source.objectMethod(name, member);
    }

    /** 부르는 쪽마다 다시 읽지 않게 파일 하나에서 한 번만 만드는 것. {@code depths}는 줄 시작의 중괄호 깊이다 (0부터 센 줄). */
    private record Source(
            String code,
            int[] depths,
            Map<String, List<FileSymbol>> symbols,
            String defaultName,
            Map<String, Map<String, Integer>> objects) {

        static Source of(AnalysisFile file) {
            String code = SymbolLocator.maskCode(file.getContent(), file.getPath());
            int[] depths = new int[(int) code.chars().filter(c -> c == '\n').count() + 1];
            int depth = 0;
            int line = 0;
            for (int i = 0; i < code.length(); i++) {
                char c = code.charAt(i);
                if (c == '{') {
                    depth++;
                } else if (c == '}') {
                    depth--;
                } else if (c == '\n') {
                    depths[++line] = depth;
                }
            }
            Map<String, List<FileSymbol>> symbols = new HashMap<>();
            for (FileSymbol s : FileSymbols.list(file.getContent(), file.getPath())) {
                symbols.computeIfAbsent(s.name(), k -> new ArrayList<>()).add(s);
            }
            return new Source(code, depths, symbols, findDefault(code), new HashMap<>());
        }

        /** 파일 맨 바깥에 하나뿐인 함수. */
        FileSymbol topLevel(String name) {
            List<FileSymbol> found =
                    symbols.getOrDefault(name, List.of()).stream()
                            .filter(s -> s.kind() == FileSymbol.Kind.FUNCTION)
                            .filter(
                                    s ->
                                            s.startLine() <= depths.length
                                                    && depths[s.startLine() - 1] == 0)
                            .toList();
            return found.size() == 1 ? found.getFirst() : null;
        }

        FileSymbol objectMethod(String object, String member) {
            Integer line = objects.computeIfAbsent(object, this::members).get(member);
            if (line == null) {
                return null;
            }
            List<FileSymbol> found =
                    symbols.getOrDefault(member, List.of()).stream()
                            .filter(s -> s.startLine() == line)
                            .toList();
            return found.size() == 1 ? found.getFirst() : null;
        }

        /** {@code const name = { … }} 바로 아래 이름 → 줄 (1부터). 객체 리터럴이 아니면 빈 묶음, 같은 이름이 둘이면 뺀다. */
        private Map<String, Integer> members(String object) {
            Matcher m =
                    Pattern.compile(
                                    "\\b(?:const|let|var)\\s+"
                                            + Pattern.quote(object)
                                            + "(?![\\w$])[^={}\\n]{0,200}=\\s*\\{")
                            .matcher(code);
            if (!m.find()) {
                return Map.of();
            }
            Map<String, Integer> found = new HashMap<>();
            Set<String> twice = new HashSet<>();
            int line = 1 + (int) code.chars().limit(m.end()).filter(c -> c == '\n').count();
            int depth = 1;
            boolean key = true; // 여는 중괄호나 쉼표 바로 뒤: 이름이 올 자리
            for (int i = m.end(); i < code.length() && depth > 0; i++) {
                char c = code.charAt(i);
                if (c == '\n') {
                    line++;
                } else if (c == '{' || c == '(' || c == '[') {
                    depth++;
                    key = false;
                } else if (c == '}' || c == ')' || c == ']') {
                    depth--;
                } else if (c == ',' && depth == 1) {
                    key = true;
                } else if (depth == 1 && key && Character.isJavaIdentifierStart(c)) {
                    int end = i + 1;
                    while (end < code.length()
                            && Character.isJavaIdentifierPart(code.charAt(end))) {
                        end++;
                    }
                    String name = code.substring(i, end);
                    i = end - 1;
                    if (!name.equals("async")) {
                        key = false;
                        if (found.put(name, line) != null) {
                            twice.add(name);
                        }
                    }
                }
            }
            found.keySet().removeAll(twice);
            return found;
        }

        private static String findDefault(String code) {
            for (Pattern p : List.of(DEFAULT_FUNCTION, DEFAULT_NAME)) {
                Matcher m = p.matcher(code);
                if (m.find()) {
                    return m.group(1);
                }
            }
            return null;
        }
    }

    private JsModule module(AnalysisFile file) {
        return modules.computeIfAbsent(
                        file.getId(),
                        id ->
                                Optional.ofNullable(
                                        JsModuleReader.read(
                                                        List.of(file), new StructureLinks(), budget)
                                                .get(id)))
                .orElse(null);
    }
}
