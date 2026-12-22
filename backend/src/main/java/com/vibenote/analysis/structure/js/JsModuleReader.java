package com.vibenote.analysis.structure.js;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.structure.EdgeType;
import com.vibenote.analysis.structure.StructureLinks;
import com.vibenote.analysis.structure.UnresolvedKind;
import com.vibenote.analysis.structure.UnresolvedReason;
import com.vibenote.analysis.structure.WorkBudget;
import com.vibenote.analysis.structure.js.JsToken.Kind;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * JS·Vue 모듈 import (F-21a AC6).
 *
 * <p>{@code import … from 'm'}, {@code import 'm'}, {@code export … from 'm'}, {@code import('m')},
 * {@code require('m')}에서 m이 문자열 리터럴이면 경로를 푼다. {@code ./}·{@code ../}는 그 파일 폴더, {@code @/}는 가장 가까운
 * 상위 {@code src/} 기준이고 후보는 그대로 → .ts → .tsx → .js → .jsx → .mjs → .vue → /index.ts → /index.tsx →
 * /index.js → /index.jsx 순이다 (F-26b AC3). {@code .js}·{@code .jsx}로 적은 지정자에 맞는 파일이 없으면 같은 이름의
 * {@code .ts}·{@code .tsx}를 본다(TS가 출력 확장자로 적는 관례). 패키지 이름은 무시한다. 풀리지 않은 상대·{@code @/} 경로는
 * NOT_SELECTED로 남기되, .css·이미지처럼 코드가 아닌 확장자는 선별 대상이 될 수 없어 남기지 않는다. 타입만 가져오는 import는 실행 시 지워지므로 간선도
 * NOT_SELECTED도 만들지 않는다 (F-26b AC1). 템플릿 {@code ${}} 안의 {@code import()}·{@code require()}도 읽는다
 * (AC12).
 */
public final class JsModuleReader {

    private static final List<String> SUFFIXES =
            List.of(
                    "",
                    ".ts",
                    ".tsx",
                    ".js",
                    ".jsx",
                    ".mjs",
                    ".vue",
                    "/index.ts",
                    "/index.tsx",
                    "/index.js",
                    "/index.jsx");

    /** {@code .js}·{@code .jsx}로 적은 지정자가 가리킬 수 있는 TS 확장자 (AC3). */
    private static final Map<String, List<String>> TS_SOURCES =
            Map.of(".js", List.of(".ts", ".tsx"), ".jsx", List.of(".tsx"));

    private static final Set<String> CODE_EXTENSIONS =
            Set.of("js", "mjs", "vue", "ts", "tsx", "jsx");

    /** 파일 하나의 토큰 수 상한. 넘으면 그 파일은 PARSE_ERROR (토큰은 HTTP 판정까지 메모리에 둔다, 5.3절 3). */
    static final int MAX_FILE_TOKENS = 500_000;

    /** 분석 하나에서 메모리에 두는 토큰 수 합계 상한. 넘게 하는 파일은 PARSE_ERROR. */
    static final int MAX_TOTAL_TOKENS = 2_000_000;

    private JsModuleReader() {}

    /**
     * 파일마다 토큰과 import를 읽고 import 간선을 남긴다. 토큰으로 나눌 수 없는 파일은 PARSE_ERROR이고 결과에서 빠진다. 예산을 다 썼거나 예상하지
     * 못한 예외가 나면 그 파일(예산이면 남은 파일 모두)도 PARSE_ERROR다.
     */
    public static Map<Long, JsModule> read(
            List<AnalysisFile> files, StructureLinks out, WorkBudget budget) {
        return read(files, out, budget, MAX_FILE_TOKENS, MAX_TOTAL_TOKENS);
    }

    static Map<Long, JsModule> read(
            List<AnalysisFile> files,
            StructureLinks out,
            WorkBudget budget,
            int maxFileTokens,
            int maxTotalTokens) {
        int kept = 0;
        Map<String, Long> paths = new HashMap<>();
        files.forEach(f -> paths.putIfAbsent(f.getPath(), f.getId()));

        Map<Long, JsModule> modules = new LinkedHashMap<>();
        for (AnalysisFile file :
                files.stream().sorted(Comparator.comparing(AnalysisFile::getId)).toList()) {
            if (budget.exhausted()) {
                out.parseFailure(file.getId(), budget);
                continue;
            }
            try {
                String content = file.getContent() == null ? "" : file.getContent();
                List<JsToken> tokens =
                        JsTokenizer.tokenizeFile(
                                file.getPath(),
                                content,
                                budget,
                                Math.min(maxFileTokens, maxTotalTokens - kept));
                // TS는 타입 표기를 지워 JS와 같은 모양으로 읽는다 (F-26b AC5)
                if (JsTokenizer.modeOf(file.getPath(), content).typed()) {
                    tokens = TsTypeEraser.erase(tokens, budget);
                }
                JsModule module =
                        new JsModule(file.getId(), file.getPath(), content, tokens, budget);
                readImports(module);
                JsDeclarations.read(module);
                linkImports(module, paths, out);
                modules.put(file.getId(), module);
                kept += tokens.size();
            } catch (JsSyntaxException e) {
                out.parseError(file.getId(), e.getLine(), e.getMessage());
            } catch (RuntimeException | StackOverflowError e) {
                out.parseFailure(file.getId(), budget);
            }
        }
        return modules;
    }

    private static void linkImports(JsModule module, Map<String, Long> paths, StructureLinks out) {
        Map<Long, Integer> edgeLines = new TreeMap<>();
        Map<String, Integer> missing = new LinkedHashMap<>();
        for (JsImport imp : module.imports()) {
            if (imp.typeOnly()) {
                continue;
            }
            Optional<String> base = resolve(module.path(), imp.specifier());
            if (base.isEmpty()) {
                continue;
            }
            Optional<Long> target = find(base.get(), paths);
            if (target.isPresent()) {
                imp.setTarget(target.get());
                edgeLines.merge(target.get(), imp.line(), Math::min);
            } else if (isCodePath(base.get())) {
                missing.merge(base.get(), imp.line(), Math::min);
            }
        }
        edgeLines.forEach((to, line) -> out.edge(module.fileId(), to, EdgeType.IMPORT, line));
        missing.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .forEach(
                        e ->
                                out.unresolved(
                                        module.fileId(),
                                        e.getValue(),
                                        UnresolvedKind.IMPORT,
                                        UnresolvedReason.NOT_SELECTED,
                                        e.getKey()));
    }

    /** 확장자 후보 순서로 찾고, 없으면 {@code .js}·{@code .jsx}를 TS 확장자로 바꿔 찾는다 (AC3). */
    private static Optional<Long> find(String base, Map<String, Long> paths) {
        for (String suffix : SUFFIXES) {
            Long id = paths.get(base + suffix);
            if (id != null) {
                return Optional.of(id);
            }
        }
        for (Map.Entry<String, List<String>> js : TS_SOURCES.entrySet()) {
            if (base.endsWith(js.getKey())) {
                String stem = base.substring(0, base.length() - js.getKey().length());
                for (String ts : js.getValue()) {
                    Long id = paths.get(stem + ts);
                    if (id != null) {
                        return Optional.of(id);
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * 모듈 지정자가 가리키는 파일 (AS-1 AC6). {@code @/}는 {@code src}가 없으면 위 폴더들에서 찾고, 맞는 파일이 하나일 때만 돌려준다
     * (create-next-app의 {@code "@/*": ["./*"]}). 구조 그래프의 규칙은 그대로다.
     */
    public static Optional<Long> target(
            String fromPath, String specifier, Map<String, Long> paths) {
        Optional<String> base = resolve(fromPath, specifier);
        if (base.isPresent()) {
            return find(base.get(), paths);
        }
        if (!specifier.startsWith("@/")) {
            return Optional.empty();
        }
        String rest = specifier.substring(2);
        Set<Long> found = new HashSet<>();
        String dir = fromPath;
        while (!dir.isEmpty()) {
            dir = dir.contains("/") ? dir.substring(0, dir.lastIndexOf('/')) : "";
            find(dir.isEmpty() ? rest : dir + "/" + rest, paths).ifPresent(found::add);
        }
        return found.size() == 1 ? Optional.of(found.iterator().next()) : Optional.empty();
    }

    private static boolean isCodePath(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        int dot = name.lastIndexOf('.');
        return dot < 0
                || CODE_EXTENSIONS.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    /** 모듈 지정자를 저장소 기준 경로(확장자 후보 붙이기 전)로 푼다. 패키지 이름이거나 풀 수 없으면 empty. */
    static Optional<String> resolve(String fromPath, String specifier) {
        List<String> base;
        String rest;
        List<String> dir = new ArrayList<>(List.of(fromPath.split("/")));
        dir.remove(dir.size() - 1);
        if (specifier.startsWith("./") || specifier.startsWith("../")) {
            base = dir;
            rest = specifier;
        } else if (specifier.startsWith("@/")) {
            int src = dir.lastIndexOf("src");
            if (src < 0) {
                return Optional.empty();
            }
            base = new ArrayList<>(dir.subList(0, src + 1));
            rest = specifier.substring(2);
        } else {
            return Optional.empty();
        }
        Deque<String> parts = new ArrayDeque<>(base);
        for (String part : rest.split("/")) {
            if (part.isEmpty() || part.equals(".")) {
                continue;
            }
            if (part.equals("..")) {
                if (parts.isEmpty()) {
                    return Optional.empty();
                }
                parts.removeLast();
            } else {
                parts.addLast(part);
            }
        }
        return parts.isEmpty() ? Optional.empty() : Optional.of(String.join("/", parts));
    }

    /** import·export from·import()·require() 문을 찾는다. 템플릿 {@code ${}} 안도 본다 (F-26b AC12). */
    static void readImports(JsModule module) {
        readImports(module, module.tokens());
    }

    private static void readImports(JsModule module, List<JsToken> t) {
        for (int i = 0; i < t.size(); i++) {
            module.budget().spend();
            JsToken token = t.get(i);
            if (token.kind() == Kind.TEMPLATE) {
                token.parts().forEach(part -> readImports(module, part));
                continue;
            }
            if (token.kind() != Kind.IDENT || JsTokens.isMemberName(t, i)) {
                continue;
            }
            switch (token.text()) {
                case "import" -> i = readImport(module, t, i);
                case "export" -> i = readExportFrom(module, t, i);
                case "require" -> {
                    if (JsTokens.is(t, i + 1, "(")
                            && JsTokens.kind(t, i + 2) == Kind.STRING
                            && JsTokens.is(t, i + 3, ")")) {
                        module.imports()
                                .add(new JsImport(t.get(i + 2).value(), token.line(), Map.of()));
                    }
                }
                default -> {}
            }
        }
    }

    private static int readImport(JsModule module, List<JsToken> t, int i) {
        int line = t.get(i).line();
        if (JsTokens.is(t, i + 1, "(")) {
            if (JsTokens.kind(t, i + 2) == Kind.STRING && JsTokens.is(t, i + 3, ")")) {
                module.imports().add(new JsImport(t.get(i + 2).value(), line, Map.of()));
            }
            return i;
        }
        if (JsTokens.is(t, i + 1, ".")) {
            return i;
        }
        if (JsTokens.kind(t, i + 1) == Kind.STRING) {
            module.imports().add(new JsImport(t.get(i + 1).value(), line, Map.of()));
            return i + 1;
        }
        // import type X from·import type {…}·import type * as X는 타입만 (import type from·import type,
        // {…}는 기본 이름 type)
        boolean typeKeyword =
                JsTokens.is(t, i + 1, "type")
                        && !JsTokens.is(t, i + 2, "from")
                        && !JsTokens.is(t, i + 2, ",");
        Map<String, String> bindings = new LinkedHashMap<>();
        boolean[] sawType = {false};
        int j = typeKeyword ? i + 2 : i + 1;
        while (j < t.size()
                && !t.get(j).is("from")
                && !t.get(j).is(";")
                && !statementStart(t.get(j))) {
            JsToken b = t.get(j);
            if (b.is("*") && JsTokens.is(t, j + 1, "as") && JsTokens.kind(t, j + 2) == Kind.IDENT) {
                bindings.put(t.get(j + 2).text(), "*");
                j += 3;
            } else if (b.is("{")) {
                j = readSpecifiers(t, j + 1, bindings, sawType);
            } else {
                if (b.kind() == Kind.IDENT) {
                    bindings.put(b.text(), "default");
                }
                j++;
            }
        }
        if (JsTokens.is(t, j, "from") && JsTokens.kind(t, j + 1) == Kind.STRING) {
            boolean typeOnly = typeKeyword || (sawType[0] && bindings.isEmpty());
            module.imports()
                    .add(
                            new JsImport(
                                    t.get(j + 1).value(),
                                    line,
                                    typeOnly ? Map.of() : bindings,
                                    typeOnly));
            return j + 1;
        }
        return i;
    }

    /**
     * {@code export * from}, {@code export {…} from}, {@code export {…}}(다시 내보내지 않는 목록은 exports로).
     * {@code export type {…} from}·{@code export type * from}과 모든 이름이 {@code type}인 목록은 타입만이다
     * (F-26b AC1).
     */
    private static int readExportFrom(JsModule module, List<JsToken> t, int i) {
        int line = t.get(i).line();
        boolean typeKeyword =
                JsTokens.is(t, i + 1, "type")
                        && (JsTokens.is(t, i + 2, "*") || JsTokens.is(t, i + 2, "{"));
        int k = typeKeyword ? i + 2 : i + 1;
        Map<String, String> names = new LinkedHashMap<>();
        boolean[] sawType = {false};
        int j;
        if (JsTokens.is(t, k, "*")) {
            j = k + 1;
            if (JsTokens.is(t, j, "as")) {
                j += 2;
            }
        } else if (JsTokens.is(t, k, "{")) {
            j = readSpecifiers(t, k + 1, names, sawType);
        } else {
            return i;
        }
        if (JsTokens.is(t, j, "from") && JsTokens.kind(t, j + 1) == Kind.STRING) {
            boolean typeOnly = typeKeyword || (sawType[0] && names.isEmpty());
            module.imports().add(new JsImport(t.get(j + 1).value(), line, Map.of(), typeOnly));
            return j + 1;
        }
        return i;
    }

    static int readSpecifiers(List<JsToken> t, int j, Map<String, String> names) {
        return readSpecifiers(t, j, names, new boolean[1]);
    }

    /**
     * {@code {a, b as c, default as d}} 안을 읽어 names에 넣는다. import면 지역 이름 → 가져온 이름, export면 내보낸 이름 →
     * 지역 이름. 닫는 중괄호 다음 위치를 돌려준다. 중괄호가 닫히기 전에 다음 {@code import}·{@code export}가 나오면 거기서 멈추고 그 위치를
     * 돌려준다 (닫히지 않은 목록이 이어질 때마다 파일 끝까지 다시 읽지 않게). {@code type X}(TS 타입 수식어) 이름은 names에 넣지 않고
     * sawType[0]을 켠다 ({@code {type}}·{@code {type as t}}는 이름 type이다).
     */
    static int readSpecifiers(
            List<JsToken> t, int j, Map<String, String> names, boolean[] sawType) {
        while (j < t.size() && !t.get(j).is("}")) {
            if (statementStart(t.get(j))) {
                return j;
            }
            JsToken name = t.get(j);
            if (name.is("type")
                    && j + 1 < t.size()
                    && (t.get(j + 1).kind() == Kind.STRING
                            || (t.get(j + 1).kind() == Kind.IDENT && !t.get(j + 1).is("as")))) {
                sawType[0] = true;
                j++;
                while (j < t.size()
                        && !t.get(j).is(",")
                        && !t.get(j).is("}")
                        && !statementStart(t.get(j))) {
                    j++;
                }
                continue;
            }
            if (name.kind() == Kind.IDENT || name.kind() == Kind.STRING) {
                String original = name.value();
                String alias = original;
                if (JsTokens.is(t, j + 1, "as") && j + 2 < t.size()) {
                    alias = t.get(j + 2).value();
                    j += 2;
                }
                names.put(alias, original);
            }
            j++;
        }
        return j + 1;
    }

    /** import 문의 이름 목록에는 나오지 않는 다음 문의 시작. */
    private static boolean statementStart(JsToken token) {
        return token.is("import") || token.is("export");
    }
}
