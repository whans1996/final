package com.vibenote.analysis.deploy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.vibenote.analysis.deploy.DeployConfig.Fact;
import com.vibenote.analysis.deploy.DeployConfig.Kind;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/** AS-1 AC5: 실행·배포 구성 파일에서 코드로 읽은 사실과 줄 번호. */
class DeployConfigReaderTest {

    private static List<Fact> facts(String path, String content) {
        return DeployConfigReader.read(1, path, content).facts();
    }

    @Test
    void AC5_경로로_구성_파일의_종류를_가린다() {
        assertThat(Kind.of("Dockerfile")).isEqualTo(Kind.DOCKERFILE);
        assertThat(Kind.of("backend/Dockerfile.prod")).isEqualTo(Kind.DOCKERFILE);
        assertThat(Kind.of("deploy/api.dockerfile")).isEqualTo(Kind.DOCKERFILE);
        assertThat(Kind.of("compose.yml")).isEqualTo(Kind.COMPOSE);
        assertThat(Kind.of("deploy/docker-compose.prod.yaml")).isEqualTo(Kind.COMPOSE);
        assertThat(Kind.of(".github/workflows/ci.yml")).isEqualTo(Kind.WORKFLOW);
        for (String path :
                List.of(
                        "src/composer.yml",
                        "docs/compose.md",
                        "workflows/ci.yml",
                        ".github/dependabot.yml",
                        ".github/workflows/scripts/run.yml",
                        "src/Dockerfile.ts",
                        "src/main/resources/application.yml")) {
            assertThat(Kind.of(path)).as(path).isNull();
        }
    }

    @Test
    void AC5_Dockerfile의_이미지_포트_시작_명령을_줄_번호와_함께_읽는다() {
        assertThat(
                        facts(
                                "Dockerfile",
                                """
                                # FROM old:1
                                FROM --platform=linux/amd64 gradle:8-jdk21 AS build
                                RUN gradle \\
                                  bootJar

                                FROM eclipse-temurin:21-jre
                                EXPOSE 8080 9090/udp
                                CMD ["ignored"]
                                ENTRYPOINT ["java", "-jar", "app.jar"]
                                """))
                .containsExactly(
                        new Fact("빌드 이미지", "gradle:8-jdk21", 2),
                        new Fact("실행 이미지", "eclipse-temurin:21-jre", 6),
                        new Fact("여는 포트", "8080, 9090/udp", 7),
                        new Fact("시작 명령", "[\"java\", \"-jar\", \"app.jar\"]", 9));
    }

    @Test
    void AC5_마지막_단계가_앞_단계_이름이면_그_이미지를_보이고_heredoc_안은_명령이_아니다() {
        assertThat(
                        facts(
                                "Dockerfile",
                                """
                                FROM node:22 AS base
                                RUN <<EOF
                                FROM fake:1
                                EOF
                                FROM base
                                """))
                .containsExactly(new Fact("실행 이미지", "node:22", 1));
    }

    @Test
    void AC5_compose의_서비스와_이미지_포트를_읽는다() {
        assertThat(
                        facts(
                                "compose.yml",
                                """
                                services:
                                  db:
                                    image: mysql:8
                                    ports: ["3306:3306"]
                                  api:
                                    build: ./backend
                                    ports:
                                      - 8080:8080
                                      - target: 9090
                                        published: 9000
                                volumes:
                                  data:
                                """))
                .containsExactly(
                        new Fact("서비스 db", "mysql:8 · 포트 3306:3306", 2),
                        new Fact("서비스 api", "직접 빌드 · 포트 8080:8080, 9000:9090", 5));
    }

    @Test
    void AC5_워크플로의_이름_시작_조건_작업을_읽는다() {
        assertThat(
                        facts(
                                ".github/workflows/ci.yml",
                                """
                                name: CI
                                on:
                                  push:
                                    branches: [main]
                                  pull_request:
                                jobs:
                                  test:
                                    runs-on: ubuntu-latest
                                  deploy:
                                    needs: test
                                """))
                .containsExactly(
                        new Fact("이름", "CI", 1),
                        new Fact("시작 조건", "push, pull_request", 2),
                        new Fact("작업", "test, deploy", 6));
        assertThat(facts(".github/workflows/a.yml", "on: push\n"))
                .containsExactly(new Fact("시작 조건", "push", 1));
        assertThat(facts(".github/workflows/a.yml", "on: [push, workflow_dispatch]\n"))
                .containsExactly(new Fact("시작 조건", "push, workflow_dispatch", 1));
    }

    @Test
    void AC5_깨지거나_빈_파일은_사실_없이_둔다() {
        assertThat(facts("compose.yml", "services: [\n  a: {")).isEmpty();
        assertThat(facts("compose.yml", "services: hello")).isEmpty();
        assertThat(facts("compose.yml", "")).isEmpty();
        assertThat(facts("Dockerfile", "[REDACTED]")).isEmpty();
        assertThat(facts(".github/workflows/a.yml", "- 1")).isEmpty();
    }

    @Test
    void AC5_긴_값과_많은_항목은_자르고_일부러_만든_파일도_금방_끝난다() {
        StringBuilder many = new StringBuilder("services:\n");
        for (int i = 0; i < 2_000; i++) {
            many.append("  s")
                    .append(i)
                    .append(": {image: \"")
                    .append("a".repeat(300))
                    .append("\"}\n");
        }
        assertTimeoutPreemptively(
                Duration.ofSeconds(5),
                () -> {
                    List<Fact> facts = facts("compose.yml", many.toString());
                    assertThat(facts).hasSize(DeployConfigReader.MAX_FACTS);
                    assertThat(facts.getFirst().value()).hasSizeLessThanOrEqualTo(120);
                    facts("Dockerfile", "FROM a \\\n".repeat(100_000));
                    facts("compose.yml", "[".repeat(100_000));
                });
    }

    @Test
    void AC5_가린_뒤에도_이미지와_이름이_같은_서비스를_읽는다() {
        String stored =
                com.vibenote.analysis.pipeline.SecretRedactor.redact(
                        "compose.yml",
                        """
                        services:
                          postgres:
                            image: postgres:16
                            environment:
                              POSTGRES_PASSWORD: postgres
                          mysql:
                            image: mysql:8
                            environment: [MYSQL_ROOT_PASSWORD=mysql, MYSQL_DATABASE=a]
                          cache:
                            image: redis:7
                            environment:
                              - "REDIS_PASSWORD=long secret"
                        """);
        assertThat(facts("compose.yml", stored))
                .containsExactly(
                        new Fact("서비스 postgres", "postgres:16", 2),
                        new Fact("서비스 mysql", "mysql:8", 6),
                        new Fact("서비스 cache", "redis:7", 9));
    }

    @Test
    void AC5_다른_설정을_이어받는_서비스를_적혀_있지_않다고_하지_않는다() {
        assertThat(
                        facts(
                                "compose.yml",
                                """
                                x-base: &base
                                  image: node:22
                                services:
                                  web:
                                    <<: *base
                                  api:
                                    extends: web
                                    ports: ["80:80"]
                                  bare: {}
                                """))
                .containsExactly(
                        new Fact("서비스 web", "다른 설정을 이어받음", 4),
                        new Fact("서비스 api", "포트 80:80 · 다른 설정을 이어받음", 6),
                        new Fact("서비스 bare", "이미지·포트가 적혀 있지 않음", 9));
    }
}
