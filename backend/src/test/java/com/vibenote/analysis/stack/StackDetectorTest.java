package com.vibenote.analysis.stack;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.pipeline.SourceFile;
import java.util.List;
import org.junit.jupiter.api.Test;

/** WP-4 AC25 스택 감지 표 (spec 5.2절). */
class StackDetectorTest {

    private static final String GRADLE =
            """
            plugins { id 'org.springframework.boot' version '4.1.0' }
            dependencies {
                implementation 'org.springframework.boot:spring-boot-starter-web'
                implementation 'org.mybatis.spring.boot:mybatis-spring-boot-starter:4.0.0'
            }
            """;

    private static final String PACKAGE_REACT =
            """
            { "name": "web", "dependencies": { "react": "^19.0.0" },
              "devDependencies": { "typescript": "^5.6.0" } }
            """;

    @Test
    void AC25_스프링부트_마이바티스와_리액트_타입스크립트를_이어_쓴다() {
        String stack =
                StackDetector.detect(
                        List.of(
                                new SourceFile("backend/build.gradle", GRADLE),
                                new SourceFile("frontend/package.json", PACKAGE_REACT),
                                new SourceFile("frontend/src/App.tsx", "export default 1")));

        assertThat(stack).isEqualTo("Spring Boot·MyBatis 백엔드와 React·TypeScript 프런트");
    }

    @Test
    void AC25_아무것도_못_찾으면_웹_프로젝트다() {
        assertThat(StackDetector.detect(List.of(new SourceFile("src/a.js", "1"))))
                .isEqualTo(StackDetector.UNKNOWN)
                .isEqualTo("웹 프로젝트");
    }

    @Test
    void AC25_한쪽만_있으면_그쪽만_쓴다() {
        assertThat(
                        StackDetector.detect(
                                List.of(
                                        new SourceFile(
                                                "pom.xml",
                                                "<artifactId>spring-boot-starter-data-jpa</artifactId>"
                                                    + "<artifactId>spring-boot-starter-web</artifactId>"))))
                .isEqualTo("Spring Boot·JPA 백엔드");
        assertThat(
                        StackDetector.detect(
                                List.of(
                                        new SourceFile(
                                                "package.json",
                                                "{\"dependencies\":{\"vue\":\"^3\"}}"))))
                .isEqualTo("Vue 프런트");
    }

    @Test
    void AC25_모노레포는_합치고_이름은_한_번만_쓴다() {
        String stack =
                StackDetector.detect(
                        List.of(
                                new SourceFile("api/build.gradle.kts", GRADLE),
                                new SourceFile("admin/build.gradle", GRADLE),
                                new SourceFile(
                                        "web/package.json",
                                        "{\"dependencies\":{\"next\":\"15\",\"react\":\"19\"}}"),
                                new SourceFile(
                                        "server/package.json",
                                        "{\"dependencies\":{\"express\":\"5\"}}")));

        assertThat(stack).isEqualTo("Spring Boot·MyBatis·Express 백엔드와 React·Next.js 프런트");
    }

    @Test
    void AC25_package_json은_의존성_이름으로만_본다() {
        // 설명·스크립트에 vue가 있어도 의존성이 아니면 세지 않고, 깨진 JSON은 건너뛴다
        assertThat(
                        StackDetector.detect(
                                List.of(
                                        new SourceFile(
                                                "package.json",
                                                "{\"description\":\"vue"
                                                    + " 연습\",\"scripts\":{\"vue\":\"x\"},"
                                                    + "\"dependencies\":{\"vue-router\":\"4\"}}"),
                                        new SourceFile("x/package.json", "{ 깨짐"))))
                .isEqualTo("웹 프로젝트");
    }
}
