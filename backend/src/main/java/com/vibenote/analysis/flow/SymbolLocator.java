package com.vibenote.analysis.flow;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.Optional;

/**
 * 흐름 단계 symbol({@code TodoService.create}·{@code TodoService#create}·{@code
 * TodoService::create()})로 파일 안 선언 블록의 줄 범위를 찾는다 (WP-5 AC1). Java는 JavaParser 선언 범위(메서드 이름 줄 ~ 본문 끝
 * 줄, 본문이 없는 인터페이스 메서드는 이름 줄)를 쓰고, 파싱에 실패하면 FE와 같은 규칙({@link SymbolRangeScanner})으로 찾는다.
 * JS·TS·Vue·MyBatis XML은 그 규칙만 쓴다. 범위는 FE처럼 80줄까지다.
 *
 * <p>못 찾으면 null이고 예외를 던지지 않는다 (흐름 조회를 막지 않는다).
 */
public final class SymbolLocator {

    static final int MAX_LINES = 80;

    private SymbolLocator() {}

    /**
     * 주석·문자열(JS 계열은 정규식 리터럴도)을 공백으로 지운 원문. 줄바꿈은 그대로라 줄 번호가 같다. 읽지 못하면 원문을 그대로 준다 (AX-1 AC22: 요청 경로는
     * 실제 코드 호출만 잇는다).
     */
    public static String maskCode(String content, String path) {
        if (content == null) {
            return "";
        }
        String ext = path == null ? "" : SymbolRangeScanner.extension(path);
        try {
            return SymbolRangeScanner.maskCode(
                    content, !ext.equals("java"), ext.equals("jsx") || ext.equals("tsx"));
        } catch (RuntimeException e) {
            return content;
        }
    }

    /**
     * @param content 파일 원문
     * @param symbol 흐름 단계 symbol
     * @param path 확장자로 언어를 고른다
     * @return 1부터 센 줄 범위, 못 찾으면 null
     */
    public static SymbolRange locate(String content, String symbol, String path) {
        if (content == null || symbol == null || path == null) {
            return null;
        }
        SymbolRangeScanner.Parts parts = SymbolRangeScanner.split(symbol);
        if (parts == null) {
            return null;
        }
        String ext = SymbolRangeScanner.extension(path);
        if (!SymbolRangeScanner.supports(ext)) {
            return null;
        }
        try {
            SymbolRange range;
            if (ext.equals("java")) {
                Found found = java(content, parts);
                range =
                        found != null
                                ? found.range()
                                : SymbolRangeScanner.find(content, parts, ext);
            } else {
                range = SymbolRangeScanner.find(content, parts, ext);
            }
            return range == null
                    ? null
                    : new SymbolRange(
                            range.start(), Math.min(range.end(), range.start() + MAX_LINES - 1));
        } catch (RuntimeException | StackOverflowError e) {
            return null;
        }
    }

    /** JavaParser로 찾은 결과 (못 찾았으면 range가 null). */
    private record Found(SymbolRange range) {}

    /** JavaParser로 찾는다. 파싱에 실패하면 null이고 규칙으로 다시 찾는다. */
    private static Found java(String content, SymbolRangeScanner.Parts parts) {
        ParserConfiguration config =
                new ParserConfiguration()
                        .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)
                        .setAttributeComments(false);
        ParseResult<CompilationUnit> result = new JavaParser(config).parse(content);
        if (!result.isSuccessful() || result.getResult().isEmpty()) {
            return null;
        }
        return javaFind(result.getResult().get(), parts);
    }

    private static Found javaFind(CompilationUnit unit, SymbolRangeScanner.Parts parts) {
        String name = parts.name();
        if (parts.single()) {
            SymbolRange type = typeLine(unit, name);
            return new Found(type != null ? type : callable(unit, name));
        }
        SymbolRange decl;
        Optional<TypeDeclaration> owner =
                parts.owner() == null
                        ? Optional.empty()
                        : unit.findFirst(
                                TypeDeclaration.class,
                                t -> t.getNameAsString().equals(parts.owner()));
        if (owner.isPresent()) {
            // 그 타입이 직접 선언한 메서드·생성자만 본다. 중첩·익명 클래스의 같은 이름을 잡으면 다른 줄을 코드로 확인했다고 보인다 (Codex #434)
            decl = owned((TypeDeclaration<?>) owner.get(), name);
        } else {
            decl = callable(unit, name);
        }
        return new Found(decl != null ? decl : typeLine(unit, name));
    }

    private static SymbolRange typeLine(Node scope, String name) {
        return scope.findFirst(TypeDeclaration.class, t -> t.getNameAsString().equals(name))
                .flatMap(t -> ((TypeDeclaration<?>) t).getName().getBegin())
                .map(p -> new SymbolRange(p.line, p.line))
                .orElse(null);
    }

    private static SymbolRange owned(TypeDeclaration<?> owner, String name) {
        return owner.getMembers().stream()
                .filter(
                        m ->
                                m instanceof CallableDeclaration<?> c
                                        && c.getNameAsString().equals(name))
                .findFirst()
                .map(m -> range((CallableDeclaration<?>) m))
                .orElse(null);
    }

    @SuppressWarnings("rawtypes")
    private static SymbolRange callable(Node scope, String name) {
        Optional<CallableDeclaration> found =
                scope.findFirst(CallableDeclaration.class, c -> c.getNameAsString().equals(name));
        return found.map(c -> range((CallableDeclaration<?>) c)).orElse(null);
    }

    static SymbolRange range(CallableDeclaration<?> c) {
        int start = c.getName().getBegin().map(p -> p.line).orElse(-1);
        if (start < 0) {
            return null;
        }
        Optional<? extends Node> body =
                c instanceof MethodDeclaration m
                        ? m.getBody()
                        : c instanceof ConstructorDeclaration k
                                ? Optional.of(k.getBody())
                                : Optional.empty();
        int end = body.flatMap(Node::getEnd).map(p -> p.line).orElse(start);
        return new SymbolRange(start, end);
    }
}
