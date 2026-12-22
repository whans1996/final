package com.vibenote.analysis.full;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Spring Data JPA 리포지토리와 엔티티를 코드에서 읽는다 (AS-1 AC4). 상속이 {@code org.springframework.data}의 것으로 확인될 때만
 * 상속 메서드를 인정하고, 확인되지 않으면 null이다 (추측해서 잇지 않는다).
 */
final class JpaRepositories {

    private static final String DATA_PACKAGE = "org.springframework.data.";

    private static final Set<String> CRUD =
            Set.of(
                    "save",
                    "saveAll",
                    "findById",
                    "existsById",
                    "findAll",
                    "findAllById",
                    "count",
                    "deleteById",
                    "delete",
                    "deleteAllById",
                    "deleteAll");

    /** JpaRepository가 더 주는 메서드. {@code flush}는 특정 엔티티의 일이 아니라 뺀다. */
    private static final Set<String> JPA_ONLY =
            Set.of(
                    "saveAndFlush",
                    "saveAllAndFlush",
                    "deleteInBatch",
                    "deleteAllInBatch",
                    "deleteAllByIdInBatch",
                    "getOne",
                    "getById",
                    "getReferenceById",
                    "findOne",
                    "findBy",
                    "exists");

    private static final Map<String, Set<String>> INHERITED =
            Map.of(
                    "JpaRepository", union(CRUD, JPA_ONLY),
                    "CrudRepository", CRUD,
                    "ListCrudRepository", CRUD,
                    "PagingAndSortingRepository", Set.of("findAll"),
                    "ListPagingAndSortingRepository", Set.of("findAll"));

    /** 메서드 이름 대신 본문의 쿼리로 동작이 정해지는 어노테이션. 어느 엔티티를 다루는지 단정하지 않는다. */
    private static final Set<String> CUSTOM_QUERY =
            Set.of("Query", "NativeQuery", "NamedNativeQuery", "Procedure");

    /** 엔티티 단계로 보일 줄 수 상한. */
    static final int MAX_ENTITY_LINES = 40;

    private JpaRepositories() {}

    /**
     * @param entity 첫 타입 인자의 이름
     * @param startLine 인터페이스 이름 줄
     * @param endLine 상속 선언이 끝나는 줄
     * @param inherited 물려받은 메서드 이름
     * @param custom 쿼리를 직접 쓴 메서드와 default 메서드 이름
     */
    record Repository(
            String entity, int startLine, int endLine, Set<String> inherited, Set<String> custom) {}

    /** 엔티티 선언의 줄 범위(어노테이션부터)와 테이블. */
    record Entity(int startLine, int endLine, EntityTable table) {}

    static Repository repository(String content, String typeName) {
        CompilationUnit unit = parse(content);
        ClassOrInterfaceDeclaration type = unit == null ? null : type(unit, typeName);
        if (type == null || !type.isInterface()) {
            return null;
        }
        for (ClassOrInterfaceType parent : type.getExtendedTypes()) {
            Set<String> inherited = INHERITED.get(parent.getNameAsString());
            String entity =
                    parent.getTypeArguments()
                            .filter(args -> args.size() == 2)
                            .map(args -> args.get(0))
                            .filter(a -> a.isClassOrInterfaceType())
                            .map(a -> a.asClassOrInterfaceType().getNameAsString())
                            .orElse(null);
            if (inherited == null || entity == null || !springData(unit, parent)) {
                continue;
            }
            Set<String> custom = new HashSet<>();
            for (MethodDeclaration m : type.getMethods()) {
                if (m.getBody().isPresent()
                        || m.getAnnotations().stream()
                                .anyMatch(a -> CUSTOM_QUERY.contains(simple(a)))) {
                    custom.add(m.getNameAsString());
                }
            }
            int start = type.getName().getBegin().map(p -> p.line).orElse(1);
            int end = parent.getEnd().map(p -> p.line).orElse(start);
            return new Repository(entity, start, end, inherited, custom);
        }
        return null;
    }

    static Entity entity(String content, String typeName) {
        CompilationUnit unit = parse(content);
        ClassOrInterfaceDeclaration type = unit == null ? null : type(unit, typeName);
        if (type == null || annotation(type, "Entity") == null) {
            return null;
        }
        int start = type.getBegin().map(p -> p.line).orElse(1);
        int end = type.getEnd().map(p -> p.line).orElse(start);
        return new Entity(
                start, Math.min(end, start + MAX_ENTITY_LINES - 1), new EntityTable(table(type)));
    }

    /** {@code @Table(name = "…")}의 문자열. 상수·빈 값·없음은 null (이름 규칙 설정에 따라 달라져 코드만으로 정할 수 없다). */
    private static String table(ClassOrInterfaceDeclaration type) {
        if (!(annotation(type, "Table") instanceof NormalAnnotationExpr table)) {
            return null;
        }
        return table.getPairs().stream()
                .filter(p -> p.getNameAsString().equals("name"))
                .map(p -> p.getValue())
                .filter(Expression::isStringLiteralExpr)
                .map(v -> v.asStringLiteralExpr().asString().replaceAll("^[`\"]|[`\"]$", ""))
                .filter(name -> !name.isBlank())
                .findFirst()
                .orElse(null);
    }

    /** 상속한 이름이 Spring Data의 것인지: import(와일드카드 포함)나 전체 이름으로 확인한다. */
    private static boolean springData(CompilationUnit unit, ClassOrInterfaceType parent) {
        String name = parent.getNameAsString();
        if (parent.getScope().isPresent()) {
            return parent.getScope().get().asString().startsWith(DATA_PACKAGE);
        }
        List<ImportDeclaration> imports = unit.getImports();
        return imports.stream()
                .filter(i -> !i.isStatic() && i.getNameAsString().startsWith(DATA_PACKAGE))
                .anyMatch(i -> i.isAsterisk() || i.getNameAsString().endsWith("." + name));
    }

    private static AnnotationExpr annotation(NodeWithAnnotations<?> node, String name) {
        return node.getAnnotations().stream()
                .filter(a -> simple(a).equals(name))
                .findFirst()
                .orElse(null);
    }

    private static String simple(AnnotationExpr a) {
        return a.getName().getIdentifier();
    }

    private static ClassOrInterfaceDeclaration type(CompilationUnit unit, String name) {
        return unit.getTypes().stream()
                .filter(t -> t.getNameAsString().equals(name))
                .filter(ClassOrInterfaceDeclaration.class::isInstance)
                .map(ClassOrInterfaceDeclaration.class::cast)
                .findFirst()
                .orElse(null);
    }

    private static CompilationUnit parse(String content) {
        if (content == null) {
            return null;
        }
        try {
            ParserConfiguration config =
                    new ParserConfiguration()
                            .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)
                            .setAttributeComments(false);
            ParseResult<CompilationUnit> result = new JavaParser(config).parse(content);
            return result.isSuccessful() ? result.getResult().orElse(null) : null;
        } catch (RuntimeException | StackOverflowError e) {
            return null;
        }
    }

    private static Set<String> union(Set<String> a, Set<String> b) {
        Set<String> all = new HashSet<>(a);
        all.addAll(b);
        return Set.copyOf(all);
    }
}
