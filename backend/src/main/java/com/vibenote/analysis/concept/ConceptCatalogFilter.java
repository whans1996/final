package com.vibenote.analysis.concept;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * 개념 추출 카탈로그에 넣을 카테고리를 선별 파일 경로로 정한다 (K-2a AC18·AC20, spec 4절 표). LLM·DB를 쓰지 않고 경로만 본다. 카탈로그가
 * 상한(6,000자)에 잘려 이 프로젝트와 상관없는 스택 카드만 들어가는 일을 줄인다. WP-7b AC37: 화면 파일·컴포넌트는 html·css, entity 폴더나 이름이
 * Repository로 끝나는 java는 jpa도 넣는다 (경로만 보므로 짐작이다).
 */
public final class ConceptCatalogFilter {

    /** 스택과 상관없이 항상 넣는 공통 카테고리 */
    static final List<String> ALWAYS = List.of("web", "security", "tooling", "cs", "database");

    private ConceptCatalogFilter() {}

    /**
     * @param paths 선별 파일 경로
     * @return 탐지된 스택 카테고리 + 공통 카테고리. 지원 스택이 하나도 탐지되지 않으면 비어 있다 (거르지 않는다, AC20)
     */
    public static Optional<Set<String>> categoriesFor(Collection<String> paths) {
        Set<String> detected = new LinkedHashSet<>();
        for (String path : paths) {
            detected.addAll(categoriesOf(path.toLowerCase(Locale.ROOT)));
        }
        if (detected.isEmpty()) {
            return Optional.empty();
        }
        detected.addAll(ALWAYS);
        return Optional.of(Set.copyOf(detected));
    }

    private static List<String> categoriesOf(String path) {
        if (path.endsWith(".java")) {
            boolean jpa =
                    path.contains("/entity/")
                            || path.contains("/entities/")
                            || path.endsWith("repository.java");
            return jpa ? List.of("java", "spring", "jpa") : List.of("java", "spring");
        }
        if (path.endsWith(".html") || path.endsWith(".htm")) {
            return List.of("html");
        }
        if (path.endsWith(".css")
                || path.endsWith(".scss")
                || path.endsWith(".sass")
                || path.endsWith(".less")) {
            return List.of("css");
        }
        if (path.endsWith(".xml")) {
            return path.contains("mapper") ? List.of("mybatis") : List.of();
        }
        if (path.endsWith(".vue")) {
            return List.of("vue", "javascript", "html", "css");
        }
        if (path.endsWith(".js") || path.endsWith(".mjs") || path.endsWith(".cjs")) {
            return List.of("javascript");
        }
        if (path.endsWith(".jsx")) {
            return List.of("react", "javascript", "html", "css");
        }
        if (path.endsWith(".tsx")) {
            return List.of("react", "typescript", "html", "css");
        }
        if (path.endsWith(".ts")) {
            return List.of("typescript");
        }
        if (path.endsWith(".sql")) {
            return List.of("database");
        }
        return List.of();
    }
}
