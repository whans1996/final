package com.vibenote.analysis.structure.java;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.Problem;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.PackageDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.TypePatternExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithTypeParameters;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.LocalClassDeclarationStmt;
import com.github.javaparser.ast.stmt.LocalRecordDeclarationStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.structure.EdgeType;
import com.vibenote.analysis.structure.StructureLinks;
import com.vibenote.analysis.structure.UnresolvedKind;
import com.vibenote.analysis.structure.UnresolvedReason;
import com.vibenote.analysis.structure.WorkBudget;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 선별된 .java 파일 사이 타입 참조 (F-21a AC1~AC3).
 *
 * <p>JavaParser AST에서 타입 이름이 나오는 자리(타입 위치 전부, 어노테이션, 단일 타입·static import, 정적 호출·필드 접근·메서드 참조의 대상)를
 * 모아 Java 이름 규칙으로 푼다: 파일 안 선언 → 단일 타입 import → 같은 패키지 → 와일드카드 import. 소문자로 시작하는 점 이름은 FQN으로 보고 첫
 * 대문자 세그먼트까지를 타입 FQN으로 쓴다. 심볼 해석기는 쓰지 않으므로 import 없는 단순 이름이 선별되지 않은 타입이면 FQN을 몰라 남기지 않는다.
 *
 * <p>작업 예산을 다 썼거나 파일 하나를 읽다 예상하지 못한 예외가 나면 그 파일은 PARSE_ERROR다 (타입 이름은 파일 이름으로 남아 다른 파일이 가리킬 수 있다).
 * AST는 메모리를 많이 써서 파일마다 파싱해 쓰고 바로 버린다: 1차로 선언된 타입 이름만 모으고, 2차로 다시 파싱해 참조를 읽는다 (5.3절 3).
 */
public final class JavaStructureReader {

    static final int MAX_DETAIL = 200;

    private static final Pattern PACKAGE_LINE =
            Pattern.compile("^\\s*package\\s+([\\w.]+)\\s*;", Pattern.MULTILINE);

    private JavaStructureReader() {}

    public static JavaTypeIndex read(
            List<AnalysisFile> javaFiles, StructureLinks out, WorkBudget budget) {
        List<AnalysisFile> files =
                javaFiles.stream().sorted(Comparator.comparing(AnalysisFile::getId)).toList();
        List<Parsed> parsed = files.stream().map(f -> parseWithin(f, budget)).toList();

        Map<String, Long> types = new HashMap<>();
        List<String> packages = new ArrayList<>();
        for (Parsed p : parsed) {
            packages.add(p.pkg());
            for (String fqn : p.declaredTypes()) {
                types.putIfAbsent(fqn, p.file().getId());
            }
        }
        JavaTypeIndex index = new JavaTypeIndex(Map.copyOf(types), rootPackage(packages));

        for (Parsed p : parsed) {
            if (p.error() != null) {
                out.parseError(p.file().getId(), p.errorLine(), p.error());
            } else if (budget.exhausted()) {
                out.parseFailure(p.file().getId(), budget);
            } else {
                try {
                    ParseResult<CompilationUnit> result = parseCode(p.file(), budget);
                    if (result.getResult().isEmpty()) {
                        out.parseFailure(p.file().getId(), budget);
                        continue;
                    }
                    new FileReader(p, result.getResult().get(), index, budget).read(out);
                } catch (RuntimeException | StackOverflowError e) {
                    out.parseFailure(p.file().getId(), budget);
                }
            }
        }
        return index;
    }

    /**
     * 파서는 중간에 멈출 수 없어 글자 수로 미리 차감한다 (토큰 하나 ≈ 4글자). 토큰 목록은 노드 줄 번호에 필요해 끄지 않는다 ({@code
     * storeTokens(false)}면 위치가 사라진다).
     */
    private static ParseResult<CompilationUnit> parseCode(AnalysisFile file, WorkBudget budget) {
        String code = file.getContent() == null ? "" : file.getContent();
        budget.spend(code.length() / 4 + 1);
        ParserConfiguration config =
                new ParserConfiguration()
                        .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)
                        .setAttributeComments(false);
        return new JavaParser(config).parse(code);
    }

    /** 예산 안에서 파싱한다. 예산을 다 썼거나 예외가 나면 파일 이름만으로 타입을 등록한 실패 결과다. */
    private static Parsed parseWithin(AnalysisFile file, WorkBudget budget) {
        try {
            if (!budget.exhausted()) {
                return parse(file, budget);
            }
        } catch (RuntimeException | StackOverflowError e) {
            // 아래 실패 결과
        }
        String detail =
                budget.exhausted() ? WorkBudget.EXHAUSTED_DETAIL : StructureLinks.FAILED_DETAIL;
        String pkg = "";
        try {
            Matcher m = PACKAGE_LINE.matcher(file.getContent() == null ? "" : file.getContent());
            pkg = m.find() ? m.group(1) : "";
        } catch (RuntimeException | StackOverflowError e) {
            // 패키지를 모르면 단순 이름만 등록한다
        }
        return new Parsed(file, pkg, Set.of(qualify(pkg, fileTypeName(file.getPath()))), detail, 1);
    }

    /** Java 문법 오류 detail (UC-1 M10). 화면에 "N번째 줄"과 함께 보인다. */
    static final String JAVA_SYNTAX_DETAIL = "Java 문법을 해석하지 못했습니다. 이 줄 근처의 괄호·세미콜론·주석을 확인해 보세요.";

    private static Parsed parse(AnalysisFile file, WorkBudget budget) {
        String fileType = fileTypeName(file.getPath());
        ParseResult<CompilationUnit> result = parseCode(file, budget);
        if (!result.isSuccessful() || result.getResult().isEmpty()) {
            Matcher m = PACKAGE_LINE.matcher(file.getContent() == null ? "" : file.getContent());
            String pkg = m.find() ? m.group(1) : "";
            Problem problem = result.getProblems().isEmpty() ? null : result.getProblems().get(0);
            // UC-1 M10: JavaParser의 영어 원문 대신 고정 문구 (줄 번호는 그대로 보인다)
            String message = JAVA_SYNTAX_DETAIL;
            int line =
                    problem == null
                            ? 1
                            : problem.getLocation()
                                    .flatMap(range -> range.toRange())
                                    .map(range -> range.begin.line)
                                    .orElse(1);
            return new Parsed(
                    file, pkg, Set.of(qualify(pkg, fileType)), truncate(message.strip()), line);
        }
        CompilationUnit unit = result.getResult().get();
        String pkg =
                unit.getPackageDeclaration().map(PackageDeclaration::getNameAsString).orElse("");
        Set<String> declared = new HashSet<>();
        declared.add(qualify(pkg, fileType));
        for (TypeDeclaration<?> type : unit.findAll(TypeDeclaration.class)) {
            budget.spend();
            type.getFullyQualifiedName().ifPresent(declared::add);
        }
        return new Parsed(file, pkg, declared, null, 0);
    }

    /** 선별된 모든 Java 파일 패키지의 공통 접두. 2단 미만이면 빈 문자열 (AC2). */
    static String rootPackage(List<String> packages) {
        if (packages.isEmpty()) {
            return "";
        }
        String[] common = packages.get(0).split("\\.");
        int length = common.length;
        for (String pkg : packages) {
            String[] parts = pkg.split("\\.");
            int i = 0;
            while (i < length && i < parts.length && parts[i].equals(common[i])) {
                i++;
            }
            length = i;
        }
        return length < 2 ? "" : String.join(".", List.of(common).subList(0, length));
    }

    private static String fileTypeName(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        return name.endsWith(".java") ? name.substring(0, name.length() - 5) : name;
    }

    private static String qualify(String pkg, String simple) {
        return pkg.isEmpty() ? simple : pkg + "." + simple;
    }

    private static String truncate(String text) {
        return text.length() <= MAX_DETAIL ? text : text.substring(0, MAX_DETAIL);
    }

    /** 1차 파싱 결과. error가 null이면 파싱에 성공했다 (AST는 보관하지 않는다). */
    private record Parsed(
            AnalysisFile file,
            String pkg,
            Set<String> declaredTypes,
            String error,
            int errorLine) {}

    /** 해석 결과. fileId가 null이면 선별 파일이 아니고, fqn이 null이면 FQN을 모른다. */
    private record Target(Long fileId, String fqn) {}

    /**
     * 파일 하나의 이름 해석. 같은 대상은 가장 작은 줄 하나만 남긴다. 범위 노드마다 그 안에서 보이는 변수·타입 이름 집합을 한 번만 만들어, 참조마다 조상 노드를 따라
     * 올라가며 집합만 본다 (5.3절 3).
     */
    private static final class FileReader {

        private final Parsed parsed;
        private final CompilationUnit unit;
        private final JavaTypeIndex index;
        private final WorkBudget budget;

        /** 범위 노드(메서드·람다·블록·for·try·타입 등) → 그 안에서 보이는 변수 이름들. */
        private final Map<Node, Set<String>> variablesIn = new IdentityHashMap<>();

        /** 노드 → 그 자리에서 선언된 타입 이름들 ({@link #typeNamesAt}). */
        private final Map<Node, Set<String>> typesIn = new IdentityHashMap<>();

        private final Map<String, String> singleImports = new HashMap<>();
        private final List<String> wildcardImports = new ArrayList<>();
        private final Map<Long, Integer> edgeLines = new TreeMap<>();
        private final Map<String, Integer> missingLines = new LinkedHashMap<>();

        FileReader(Parsed parsed, CompilationUnit unit, JavaTypeIndex index, WorkBudget budget) {
            this.parsed = parsed;
            this.unit = unit;
            this.index = index;
            this.budget = budget;
        }

        void read(StructureLinks out) {
            unit.findAll(VariableDeclarator.class)
                    .forEach(v -> variable(v.getNameAsString(), declaratorScope(v)));
            unit.findAll(Parameter.class)
                    .forEach(p -> variable(p.getNameAsString(), p.getParentNode().orElse(null)));
            unit.findAll(TypePatternExpr.class)
                    .forEach(
                            p ->
                                    variable(
                                            p.getNameAsString(),
                                            p.findAncestor(BlockStmt.class)
                                                    .map(Node.class::cast)
                                                    .orElse(p.getParentNode().orElse(null))));

            for (ImportDeclaration imp : unit.getImports()) {
                String name = imp.getNameAsString();
                if (imp.isAsterisk() && !imp.isStatic()) {
                    wildcardImports.add(name);
                    continue;
                }
                if (!imp.isStatic()) {
                    singleImports.put(name.substring(name.lastIndexOf('.') + 1), name);
                }
                // static import의 마지막 세그먼트(멤버)는 첫 대문자 세그먼트 규칙이 떼어 낸다
                reference(name, imp);
            }

            for (ClassOrInterfaceType type : unit.findAll(ClassOrInterfaceType.class)) {
                boolean isScopeOfOuter =
                        type.getParentNode()
                                .filter(ClassOrInterfaceType.class::isInstance)
                                .map(ClassOrInterfaceType.class::cast)
                                .flatMap(ClassOrInterfaceType::getScope)
                                .filter(scope -> scope == type)
                                .isPresent();
                if (!isScopeOfOuter) {
                    reference(type.getNameWithScope(), type);
                }
            }
            for (AnnotationExpr annotation : unit.findAll(AnnotationExpr.class)) {
                reference(annotation.getNameAsString(), annotation);
            }
            for (MethodCallExpr call : unit.findAll(MethodCallExpr.class)) {
                call.getScope().ifPresent(scope -> chain(scope, true));
            }
            for (MethodReferenceExpr ref : unit.findAll(MethodReferenceExpr.class)) {
                chain(ref.getScope(), true);
            }
            for (FieldAccessExpr access : unit.findAll(FieldAccessExpr.class)) {
                if (outermost(access)) {
                    chain(access, false);
                }
            }

            long self = parsed.file().getId();
            edgeLines.forEach((to, line) -> out.edge(self, to, EdgeType.IMPORT, line));
            missingLines.entrySet().stream()
                    .sorted(Map.Entry.comparingByValue())
                    .forEach(
                            e ->
                                    out.unresolved(
                                            self,
                                            e.getValue(),
                                            UnresolvedKind.IMPORT,
                                            UnresolvedReason.NOT_SELECTED,
                                            e.getKey()));
        }

        /**
         * 정적 호출·필드 접근·메서드 참조의 대상이 되는 점 이름. top 사슬({@code a.b.c})의 앞부분은 모두 바깥 필드 접근의 대상이고,
         * includeTop이면 top 자신도 호출·메서드 참조의 대상이다. 이름으로만 된 사슬이고 첫 이름이 변수가 아닐 때만 타입 이름으로 본다.
         *
         * <p>{@link #resolve}는 한 세그먼트 이름과 여러 세그먼트 이름을 다르게 풀고, 여러 세그먼트끼리는 첫 대문자 세그먼트까지만 쓰므로 가장 긴 이름과
         * 결과가 같다. 그래서 사슬마다 한 번 훑어 두 이름만 푼다 (긴 사슬의 앞부분마다 이름을 다시 만들면 제곱 시간이다).
         */
        private void chain(Expression top, boolean includeTop) {
            List<String> segments = new ArrayList<>();
            Expression e = top;
            while (e instanceof FieldAccessExpr access) {
                budget.spend();
                segments.add(access.getNameAsString());
                e = access.getScope();
            }
            if (!(e instanceof NameExpr first)) {
                return;
            }
            segments.add(first.getNameAsString());
            Collections.reverse(segments);
            int longest = includeTop ? segments.size() : segments.size() - 1;
            if (longest < 1 || variableAt(segments.get(0), top)) {
                return;
            }
            reference(segments.get(0), top);
            if (longest > 1) {
                reference(String.join(".", segments.subList(0, longest)), top);
            }
        }

        /** 다른 필드 접근·호출·메서드 참조의 대상(사슬 안쪽)이 아닌 필드 접근. */
        private static boolean outermost(FieldAccessExpr access) {
            Node parent = access.getParentNode().orElse(null);
            return !(parent instanceof FieldAccessExpr outer && outer.getScope() == access)
                    && !(parent instanceof MethodCallExpr call
                            && call.getScope().filter(s -> s == access).isPresent())
                    && !(parent instanceof MethodReferenceExpr ref && ref.getScope() == access);
        }

        private void variable(String name, Node scope) {
            budget.spend();
            if (scope != null) {
                variablesIn.computeIfAbsent(scope, k -> new HashSet<>()).add(name);
            }
        }

        /** 필드는 그 타입 전체, 지역 변수는 선언을 담은 블록·for·try가 범위다. */
        private static Node declaratorScope(VariableDeclarator v) {
            Node node = v.getParentNode().orElse(null);
            if (node instanceof FieldDeclaration field) {
                return field.getParentNode().orElse(null);
            }
            while (node != null
                    && (node instanceof VariableDeclarationExpr
                            || node instanceof ExpressionStmt)) {
                node = node.getParentNode().orElse(null);
            }
            return node;
        }

        /** at에서 name 변수가 보이는지 (그 변수의 범위 노드가 at의 조상인지). */
        private boolean variableAt(String name, Node at) {
            for (Node node = at; node != null; node = node.getParentNode().orElse(null)) {
                budget.spend();
                Set<String> names = variablesIn.get(node);
                if (names != null && names.contains(name)) {
                    return true;
                }
            }
            return false;
        }

        private void reference(String name, Node at) {
            budget.spend();
            Target target = resolve(name, at);
            if (target == null) {
                return;
            }
            int line = at.getBegin().map(p -> p.line).orElse(1);
            if (target.fileId() != null) {
                edgeLines.merge(target.fileId(), line, Math::min);
            } else if (target.fqn() != null && index.inProject(target.fqn())) {
                missingLines.merge(target.fqn(), line, Math::min);
            }
        }

        private Target resolve(String name, Node at) {
            String[] segments = name.split("\\.");
            if (segments.length > 1 && Character.isLowerCase(segments[0].charAt(0))) {
                for (int k = 0; k < segments.length; k++) {
                    if (Character.isUpperCase(segments[k].charAt(0))) {
                        String fqn = String.join(".", List.of(segments).subList(0, k + 1));
                        return new Target(index.fileOf(fqn).orElse(null), fqn);
                    }
                }
                return null;
            }
            String simple = segments[0];
            if (declaredAround(simple, at)) {
                return new Target(parsed.file().getId(), null);
            }
            String imported = singleImports.get(simple);
            if (imported != null) {
                return new Target(index.fileOf(imported).orElse(null), imported);
            }
            Optional<Long> samePackage = index.fileOf(qualify(parsed.pkg(), simple));
            if (samePackage.isPresent()) {
                return new Target(samePackage.get(), null);
            }
            for (String pkg : wildcardImports) {
                Optional<Long> found = index.fileOf(pkg + "." + simple);
                if (found.isPresent()) {
                    return new Target(found.get(), null);
                }
            }
            return null;
        }

        /**
         * at에서 보이는 이 파일 안의 타입 이름인지: 바깥쪽으로 올라가며 둘러싼 타입 자신과 그 멤버 타입, 타입 매개변수, 블록 안 지역 클래스, 최상위 타입을
         * 본다. 중첩 타입 이름은 그 타입 범위 밖에서는 같은 패키지의 다른 파일을 가리킬 수 있다.
         */
        private boolean declaredAround(String simple, Node at) {
            for (Node node = at; node != null; node = node.getParentNode().orElse(null)) {
                budget.spend();
                if (typeNamesAt(node).contains(simple)) {
                    return true;
                }
            }
            return false;
        }

        /** 이 노드가 선언하는 타입 이름: 타입 자신과 멤버 타입, 타입 매개변수, 블록 안 지역 클래스, 최상위 타입. 노드마다 한 번 만든다. */
        private Set<String> typeNamesAt(Node node) {
            Set<String> cached = typesIn.get(node);
            if (cached != null) {
                return cached;
            }
            Set<String> names = new HashSet<>();
            if (node instanceof TypeDeclaration<?> type) {
                names.add(type.getNameAsString());
                for (Node member : type.getMembers()) {
                    budget.spend();
                    if (member instanceof TypeDeclaration<?> inner) {
                        names.add(inner.getNameAsString());
                    }
                }
            }
            if (node instanceof NodeWithTypeParameters<?> generic) {
                generic.getTypeParameters().forEach(p -> names.add(p.getNameAsString()));
            }
            if (node instanceof BlockStmt block) {
                for (Statement stmt : block.getStatements()) {
                    budget.spend();
                    String local = localTypeName(stmt);
                    if (!local.isEmpty()) {
                        names.add(local);
                    }
                }
            }
            if (node instanceof CompilationUnit cu) {
                cu.getTypes().forEach(type -> names.add(type.getNameAsString()));
            }
            Set<String> result = names.isEmpty() ? Set.of() : names;
            typesIn.put(node, result);
            return result;
        }

        private static String localTypeName(Statement stmt) {
            if (stmt instanceof LocalClassDeclarationStmt local) {
                return local.getClassDeclaration().getNameAsString();
            }
            if (stmt instanceof LocalRecordDeclarationStmt local) {
                return local.getRecordDeclaration().getNameAsString();
            }
            return "";
        }
    }
}
