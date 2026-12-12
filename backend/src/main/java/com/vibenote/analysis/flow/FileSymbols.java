package com.vibenote.analysis.flow;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.CompactConstructorDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 파일의 함수·메서드 선언 목록 (WP-5 AC16). Java는 JavaParser로 메서드·생성자를 모두 보고(줄 범위는 {@link SymbolLocator}와 같은
 * 규칙: 이름 줄 ~ 본문 끝 줄), 파싱에 실패하면 FE와 같은 규칙({@link SymbolRangeScanner})으로 찾는다. JS·TS·Vue {@code
 * <script>}는 그 규칙으로 함수 선언·화살표 함수·클래스·객체 메서드를, 그 밖(XML·SQL 등)은 빈 목록이다. 줄 순서로 {@link #MAX}개까지.
 *
 * <p>찾다가 예외가 나면 빈 목록이다 (화면을 막지 않는다).
 */
public final class FileSymbols {

    public static final int MAX = 200;

    private FileSymbols() {}

    public static List<FileSymbol> list(String content, String path) {
        if (content == null || path == null) {
            return List.of();
        }
        String ext = SymbolRangeScanner.extension(path);
        try {
            List<FileSymbol> found = null;
            if (ext.equals("java")) {
                found = java(content);
            }
            if (found == null) {
                found = SymbolRangeScanner.list(content, ext, MAX);
            }
            return found.stream()
                    .sorted(
                            Comparator.comparingInt(FileSymbol::startLine)
                                    .thenComparingInt(FileSymbol::endLine))
                    .limit(MAX)
                    .toList();
        } catch (RuntimeException | StackOverflowError e) {
            return List.of();
        }
    }

    /** JavaParser로 나열한다. 파싱에 실패하면 null. */
    @SuppressWarnings("rawtypes")
    private static List<FileSymbol> java(String content) {
        ParserConfiguration config =
                new ParserConfiguration()
                        .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)
                        .setAttributeComments(false);
        ParseResult<CompilationUnit> result = new JavaParser(config).parse(content);
        if (!result.isSuccessful() || result.getResult().isEmpty()) {
            return null;
        }
        List<FileSymbol> symbols = new ArrayList<>();
        for (CallableDeclaration c : result.getResult().get().findAll(CallableDeclaration.class)) {
            SymbolRange range = SymbolLocator.range((CallableDeclaration<?>) c);
            if (range != null) {
                symbols.add(
                        new FileSymbol(
                                c.getNameAsString(),
                                c instanceof ConstructorDeclaration
                                        ? FileSymbol.Kind.CONSTRUCTOR
                                        : FileSymbol.Kind.METHOD,
                                range.start(),
                                range.end()));
            }
        }
        // record의 compact 생성자는 CallableDeclaration이 아니다 (Codex #438)
        for (CompactConstructorDeclaration k :
                result.getResult().get().findAll(CompactConstructorDeclaration.class)) {
            int start = k.getName().getBegin().map(p -> p.line).orElse(-1);
            if (start > 0) {
                int end = k.getBody().getEnd().map(p -> p.line).orElse(start);
                symbols.add(
                        new FileSymbol(
                                k.getNameAsString(), FileSymbol.Kind.CONSTRUCTOR, start, end));
            }
        }
        return symbols;
    }
}
