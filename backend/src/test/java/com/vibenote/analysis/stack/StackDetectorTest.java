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

    @Test
    void UC3_AC6_빌드_파일의_DB_GraphQL_Flyway_보안_JWT를_감지한다() {
        String gradle =
                """
                dependencies {
                    implementation 'org.springframework.boot:spring-boot-starter-web'
                    implementation 'org.springframework.boot:spring-boot-starter-security'
                    implementation 'com.netflix.graphql.dgs:graphql-dgs-spring-graphql-starter'
                    implementation 'org.flywaydb:flyway-core'
                    implementation 'io.jsonwebtoken:jjwt-api:0.12.6'
                    implementation 'org.mybatis.spring.boot:mybatis-spring-boot-starter:3.0.3'
                    runtimeOnly 'org.xerial:sqlite-jdbc:3.46.0.0'
                }
                """;

        StackDetector.Detected detected =
                StackDetector.detectIndex(List.of(index("build.gradle", gradle)));

        assertThat(detected.backend()).containsExactly("Spring Boot", "MyBatis");
        assertThat(detected.databases()).containsExactly("SQLite");
        // DGS가 있으면 일반 GraphQL은 따로 쓰지 않는다
        assertThat(detected.tools())
                .containsExactly("Flyway", "GraphQL(DGS)", "Spring Security", "JWT");
        assertThat(detected.summary())
                .isEqualTo(
                        "Spring Boot·MyBatis·Flyway·GraphQL(DGS)·Spring Security·JWT 백엔드, DB"
                                + " SQLite");
        assertThat(detected.all())
                .containsExactly(
                        "Spring Boot",
                        "MyBatis",
                        "SQLite",
                        "Flyway",
                        "GraphQL(DGS)",
                        "Spring Security",
                        "JWT");
    }

    @Test
    void UC3_AC7_설정_파일_jdbc와_package_json_DB_도구를_감지하고_요약은_200자를_넘지_않는다() {
        String stack =
                StackDetector.detect(
                        List.of(
                                new SourceFile(
                                        "src/main/resources/application-prod.properties",
                                        "spring.datasource.url=jdbc:postgresql://db:5432/app\n"
                                                + "spring.datasource.password=pw"),
                                new SourceFile(
                                        "server/package.json",
                                        "{\"dependencies\":{\"express\":\"5\",\"pg\":\"8\","
                                                + "\"jsonwebtoken\":\"9\",\"graphql\":\"16\"}}"),
                                new SourceFile("docs/application.md", "jdbc:mysql://x")));

        assertThat(stack).isEqualTo("Express·GraphQL·JWT 백엔드, DB PostgreSQL");

        List<SourceFile> many = new java.util.ArrayList<>();
        StringBuilder deps = new StringBuilder("{\"dependencies\":{");
        for (int i = 0; i < 60; i++) {
            deps.append("\"d").append(i).append("\":\"1\",");
        }
        deps.append("\"vue\":\"3\",\"react\":\"19\",\"next\":\"15\",\"typescript\":\"5\",")
                .append("\"express\":\"5\",\"mysql2\":\"3\",\"pg\":\"8\",\"sqlite3\":\"5\",")
                .append("\"mongoose\":\"8\",\"graphql\":\"16\",\"jsonwebtoken\":\"9\"}}");
        many.add(new SourceFile("package.json", deps.toString()));
        many.add(
                new SourceFile(
                        "pom.xml",
                        "spring-boot mybatis spring-boot-starter-data-jpa flyway liquibase"
                            + " spring-boot-starter-security mariadb-java-client ojdbc mssql-jdbc"
                            + " h2database"));
        assertThat(StackDetector.detect(many)).hasSizeLessThanOrEqualTo(200);
    }

    @Test
    void UC3_AC7_설정_파일만_있어도_DB를_쓰고_원문이_없는_인덱스_행은_건너뛴다() {
        assertThat(
                        StackDetector.detectIndex(
                                        List.of(
                                                index(
                                                        "src/main/resources/application.yml",
                                                        "spring:\n"
                                                                + "  datasource:\n"
                                                                + "    url: jdbc:sqlite:./app.db"),
                                                index("build.gradle", null)))
                                .summary())
                .isEqualTo("DB SQLite");
    }

    @Test
    void UC3_AC7_주석으로_남긴_설정의_jdbc는_DB로_보지_않는다() {
        String properties =
                """
                # spring.datasource.url=jdbc:mysql://localhost/old
                ! spring.datasource.url=jdbc:postgresql://old
                spring.datasource.url=jdbc:sqlite:app.db
                """;
        String yaml =
                """
                spring:
                  datasource:
                    #   url: jdbc:mysql://localhost/old
                    url: jdbc:mariadb://db/app # 예전 jdbc:h2:mem:test
                """;

        assertThat(StackDetector.jdbcKinds(properties)).containsExactly("sqlite");
        assertThat(StackDetector.jdbcKinds(yaml)).containsExactly("mariadb");
        assertThat(
                        StackDetector.detect(
                                List.of(
                                        new SourceFile(
                                                "src/main/resources/application.properties",
                                                properties))))
                .isEqualTo("DB SQLite");
    }

    @Test
    void UC3_AC7_테스트_범위_의존성과_테스트_폴더_설정은_DB로_보지_않는다() {
        String gradle =
                """
                dependencies {
                    runtimeOnly 'com.mysql:mysql-connector-j'
                    testRuntimeOnly 'com.h2database:h2'
                    testImplementation("org.testcontainers:postgresql:1.20.0")
                }
                """;
        String pom =
                """
                <dependencies>
                  <dependency><groupId>org.xerial</groupId><artifactId>sqlite-jdbc</artifactId></dependency>
                  <dependency>
                    <groupId>com.h2database</groupId><artifactId>h2</artifactId>
                    <scope>test</scope>
                  </dependency>
                </dependencies>
                """;

        assertThat(
                        StackDetector.detect(
                                List.of(
                                        new SourceFile("build.gradle", gradle),
                                        new SourceFile(
                                                "src/test/resources/application.yml",
                                                "url: jdbc:h2:mem:test"))))
                .isEqualTo("DB MySQL");
        assertThat(StackDetector.detect(List.of(new SourceFile("pom.xml", pom))))
                .isEqualTo("DB SQLite");
        assertThat(StackDetector.isConfigFile("src/test/resources/application.yml")).isFalse();

        // 여러 줄로 쓴 테스트 의존성도 뺀다 (PR #511 Codex 리뷰)
        String multiline =
                """
                dependencies {
                    implementation("org.springframework.boot:spring-boot-starter-web")
                    testImplementation(
                        "org.testcontainers:postgresql:1.20.0"
                    )
                    testRuntimeOnly(platform("x:bom:1")) {
                    }
                    androidTestImplementation(
                        group = "com.h2database", name = "h2", version = property("h2")
                    )
                    runtimeOnly("org.xerial:sqlite-jdbc")
                }
                """;
        assertThat(StackDetector.withoutTestScope(multiline))
                .doesNotContain("postgresql", "h2database")
                .contains("spring-boot-starter-web", "sqlite-jdbc");
        assertThat(StackDetector.detect(List.of(new SourceFile("build.gradle.kts", multiline))))
                .endsWith("DB SQLite");
        assertThat(StackDetector.isConfigFile("src/main/resources/application.yml")).isTrue();
    }

    private static com.vibenote.analysis.domain.AnalysisFile index(String path, String content) {
        com.vibenote.analysis.domain.AnalysisFile f =
                new com.vibenote.analysis.domain.AnalysisFile();
        f.setPath(path);
        f.setContent(content);
        return f;
    }
}
