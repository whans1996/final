package com.vibenote.analysis.full;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.flow.FileSymbol;
import com.vibenote.analysis.flow.FileSymbols;
import com.vibenote.analysis.flow.SymbolLocator;
import com.vibenote.analysis.structure.StructureLinks;
import com.vibenote.analysis.structure.WorkBudget;
import com.vibenote.analysis.structure.js.JsCall;
import com.vibenote.analysis.structure.js.JsImport;
import com.vibenote.analysis.structure.js.JsModule;
import com.vibenote.analysis.structure.js.JsModuleReader;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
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

    /** 실제 일에 앞서 부르는 준비 함수 이름. */
    private static final Pattern PREPARES =
            Pattern.compile(
                    "(?i)^(?:connect|init|auth|session|get(?:server|current)?(?:session|user|auth)(?![a-z])"
                        + "|verify|require|check|validate|assert|parse|ensure|rate|cors|log(?!in|out))");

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
        List<JsCall> calls =
                module.calls().stream()
                        .filter(c -> at.startLine() <= c.line() && c.line() <= at.endLine())
                        .sorted(Comparator.comparingInt(JsCall::start))
                        .toList();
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
