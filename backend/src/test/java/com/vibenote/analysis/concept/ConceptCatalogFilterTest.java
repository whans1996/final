package com.vibenote.analysis.concept;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** K-2a AC18·AC20 스택 탐지 규칙 (spec 4절 표, WP-7b AC37로 html·css·jpa 추가). 선별 파일 경로만 본다. */
class ConceptCatalogFilterTest {

    private static final List<String> ALWAYS =
            List.of("web", "security", "tooling", "cs", "database");

    @Test
    void AC18_java_Mapper_xml_vue면_탐지_스택과_공통_카테고리다() {
        assertThat(
                        ConceptCatalogFilter.categoriesFor(
                                List.of(
                                        "src/main/java/a/UserController.java",
                                        "src/main/java/a/UserService.java",
                                        "src/main/java/a/User.java",
                                        "src/main/resources/mapper/UserMapper.xml",
                                        "frontend/src/App.vue",
                                        "frontend/src/views/Home.vue")))
                .hasValueSatisfying(
                        set ->
                                assertThat(set)
                                        .containsExactlyInAnyOrder(
                                                "java",
                                                "spring",
                                                "mybatis",
                                                "vue",
                                                "javascript",
                                                "html",
                                                "css",
                                                "web",
                                                "security",
                                                "tooling",
                                                "cs",
                                                "database"));
    }

    @Test
    void AC18_확장자별_탐지_규칙() {
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("a.js")).orElseThrow())
                .contains("javascript")
                .doesNotContain("react", "typescript", "java");
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("a.mjs", "b.cjs")).orElseThrow())
                .contains("javascript");
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("App.jsx")).orElseThrow())
                .contains("react", "javascript")
                .doesNotContain("typescript");
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("a.ts")).orElseThrow())
                .contains("typescript")
                .doesNotContain("react", "javascript");
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("App.TSX")).orElseThrow())
                .contains("react", "typescript");
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("db/schema.sql")).orElseThrow())
                .containsExactlyInAnyOrderElementsOf(ALWAYS);
    }

    @Test
    void WP7_AC37_html_css_화면_파일과_JPA_엔티티_리포지토리_경로를_탐지한다() {
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("public/index.HTML")).orElseThrow())
                .contains("html")
                .doesNotContain("css", "javascript");
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("index.htm")).orElseThrow())
                .contains("html");
        for (String path : List.of("a.css", "a.scss", "a.sass", "a.less")) {
            assertThat(ConceptCatalogFilter.categoriesFor(List.of(path)).orElseThrow())
                    .as(path)
                    .contains("css")
                    .doesNotContain("html");
        }
        // 컴포넌트 파일은 템플릿·스타일을 담는다
        for (String path : List.of("App.vue", "App.jsx", "App.tsx")) {
            assertThat(ConceptCatalogFilter.categoriesFor(List.of(path)).orElseThrow())
                    .as(path)
                    .contains("html", "css");
        }
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("a.js", "a.ts")).orElseThrow())
                .doesNotContain("html", "css");
        // JPA는 경로로만 짐작한다: entity 폴더나 이름이 Repository로 끝나는 java
        assertThat(
                        ConceptCatalogFilter.categoriesFor(
                                        List.of("src/main/java/a/entity/User.java"))
                                .orElseThrow())
                .contains("jpa", "java", "spring");
        assertThat(
                        ConceptCatalogFilter.categoriesFor(
                                        List.of("src/main/java/a/user/UserRepository.java"))
                                .orElseThrow())
                .contains("jpa");
        assertThat(
                        ConceptCatalogFilter.categoriesFor(
                                        List.of(
                                                "src/main/java/a/user/UserService.java",
                                                "src/main/java/a/user/UserMapper.java"))
                                .orElseThrow())
                .doesNotContain("jpa");
    }

    @Test
    void AC18_mapper가_경로나_이름에_없는_xml은_mybatis가_아니다() {
        // pom.xml만 있으면 지원 스택 탐지가 없다 (AC20)
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("pom.xml", "web.xml"))).isEmpty();
        assertThat(
                        ConceptCatalogFilter.categoriesFor(
                                        List.of("src/main/resources/mappers/user.xml", "A.java"))
                                .orElseThrow())
                .contains("mybatis");
    }

    @Test
    void AC20_지원_스택_확장자가_하나도_없으면_거르지_않는다() {
        assertThat(ConceptCatalogFilter.categoriesFor(List.of("main.py", "README.md"))).isEmpty();
        assertThat(ConceptCatalogFilter.categoriesFor(List.of())).isEmpty();
    }
}
