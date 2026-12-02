package com.vibenote.analysis.concept;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** K-2a AC18·AC20 스택 탐지 규칙 (spec 4절 표). 선별 파일 경로만 본다. */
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
