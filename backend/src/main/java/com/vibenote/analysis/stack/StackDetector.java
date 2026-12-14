package com.vibenote.analysis.stack;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.pipeline.FileSelector;
import com.vibenote.analysis.pipeline.Layer;
import com.vibenote.analysis.pipeline.SourceFile;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * 인덱스의 빌드·설정 파일로 프로젝트 스택을 감지한다 (WP-4 AC25, UC-3 Q4). 요약 한 줄은 {@code analyses.stack_summary}에 두고 분석
 * 단계 프롬프트 첫 줄({@code {{stack}}})에 쓴다. 감지한 이름 목록은 개요의 빌드·설정 요약(Q5)과 {@code techStack} 병합(Q6)에 쓴다.
 *
 * <p>{@code build.gradle}·{@code build.gradle.kts}·{@code pom.xml} 원문, {@code package.json}의
 * dependencies·devDependencies 이름, {@code application*.yml|yaml|properties}의 {@code jdbc:<종류>}를 본다.
 * 파일이 여럿이면(모노레포) 합친다.
 */
public final class StackDetector {

    /** 아무것도 못 찾았을 때. */
    public static final String UNKNOWN = "웹 프로젝트";

    /** {@code analyses.stack_summary VARCHAR(200)}. */
    static final int MAX_SUMMARY = 200;

    private static final Set<String> BUILD_FILES =
            Set.of("build.gradle", "build.gradle.kts", "pom.xml");

    private static final Pattern CONFIG_FILE =
            Pattern.compile("application[\\w.-]*\\.(?:yml|yaml|properties)");

    private static final Pattern JDBC = Pattern.compile("jdbc:(\\w+)");

    private static final String DGS = "GraphQL(DGS)";

    /**
     * 괄호로 여러 줄에 걸친 Gradle 테스트 범위 의존성 (여는 괄호 뒤에서 줄을 바꾼 {@code testImplementation(}, 괄호 한 겹 중첩까지). 한
     * 줄 규칙보다 먼저 지운다 (PR #511 Codex 리뷰).
     */
    private static final Pattern GRADLE_TEST_BLOCK =
            Pattern.compile(
                    "(?m)^[ \\t]*+(?:test|androidTest)\\w*+[ \\t]*+"
                            + "\\((?:[^()]++|\\([^()]*+\\))*+\\)");

    /** Gradle 테스트 범위 의존성 줄 ({@code testImplementation 'com.h2database:h2'} 등). */
    private static final Pattern GRADLE_TEST_LINE =
            Pattern.compile("(?m)^[ \\t]*+(?:test|androidTest)\\w*+[ \\t(].*$");

    private static final Pattern MAVEN_DEPENDENCY =
            Pattern.compile("(?s)<dependency>((?:(?!</dependency>).)*+)</dependency>");

    private static final Pattern MAVEN_TEST_SCOPE =
            Pattern.compile("<scope>\\s*+test\\s*+</scope>");

    /** 빌드 파일 원문(소문자)에 든 조각 → 이름. 순서가 표시 순서다. */
    private static final List<Map.Entry<String, String>> BUILD_BACKEND =
            List.of(
                    Map.entry("spring-boot", "Spring Boot"),
                    Map.entry("mybatis", "MyBatis"),
                    Map.entry("spring-boot-starter-data-jpa", "JPA"));

    private static final List<Map.Entry<String, String>> BUILD_DB =
            List.of(
                    Map.entry("mysql-connector", "MySQL"),
                    Map.entry("postgresql", "PostgreSQL"),
                    Map.entry("sqlite-jdbc", "SQLite"),
                    Map.entry("mariadb-java-client", "MariaDB"),
                    Map.entry("ojdbc", "Oracle"),
                    Map.entry("mssql-jdbc", "SQL Server"),
                    Map.entry("mongodb", "MongoDB"),
                    Map.entry("h2database", "H2"));

    private static final List<Map.Entry<String, String>> BUILD_TOOLS =
            List.of(
                    Map.entry("flyway", "Flyway"),
                    Map.entry("liquibase", "Liquibase"),
                    Map.entry("graphql-dgs", DGS),
                    Map.entry("com.netflix.graphql.dgs", DGS),
                    Map.entry("spring-boot-starter-graphql", "GraphQL"),
                    Map.entry("spring-graphql", "GraphQL"),
                    Map.entry("spring-boot-starter-security", "Spring Security"),
                    Map.entry("jjwt", "JWT"),
                    Map.entry("java-jwt", "JWT"),
                    Map.entry("nimbus-jose-jwt", "JWT"));

    private static final Map<String, String> JDBC_DB =
            Map.of(
                    "mysql", "MySQL",
                    "postgresql", "PostgreSQL",
                    "sqlite", "SQLite",
                    "mariadb", "MariaDB",
                    "h2", "H2",
                    "oracle", "Oracle",
                    "sqlserver", "SQL Server");

    private static final List<Map.Entry<String, String>> PACKAGE_DB =
            List.of(
                    Map.entry("mysql2", "MySQL"),
                    Map.entry("mysql", "MySQL"),
                    Map.entry("pg", "PostgreSQL"),
                    Map.entry("sqlite3", "SQLite"),
                    Map.entry("better-sqlite3", "SQLite"),
                    Map.entry("mongoose", "MongoDB"),
                    Map.entry("mongodb", "MongoDB"));

    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private StackDetector() {}

    /**
     * 감지한 이름들. 각 목록은 중복 없이 표시 순서대로다.
     *
     * @param backend 백엔드 프레임워크 (Spring Boot·MyBatis·JPA·Express)
     * @param frontend 프런트 (Vue·React·Next.js·TypeScript)
     * @param databases DB (MySQL·PostgreSQL·SQLite·…)
     * @param tools 도구 (Flyway·Liquibase·GraphQL·Spring Security·JWT)
     */
    public record Detected(
            List<String> backend,
            List<String> frontend,
            List<String> databases,
            List<String> tools) {

        public Detected {
            backend = List.copyOf(backend);
            frontend = List.copyOf(frontend);
            databases = List.copyOf(databases);
            tools = List.copyOf(tools);
        }

        /** 백엔드·프런트·DB·도구 순으로 모두 (Q6 병합 순서). */
        public List<String> all() {
            List<String> all = new ArrayList<>(backend);
            all.addAll(frontend);
            all.addAll(databases);
            all.addAll(tools);
            return all;
        }

        public boolean isEmpty() {
            return all().isEmpty();
        }

        /** "{백엔드·도구} 백엔드와 {프런트} 프런트, DB {DB}" 한 줄. 없는 부분은 빼고 200자에서 자른다. */
        public String summary() {
            List<String> back = new ArrayList<>(backend);
            back.addAll(tools);
            String b = back.isEmpty() ? null : String.join("·", back) + " 백엔드";
            String f = frontend.isEmpty() ? null : String.join("·", frontend) + " 프런트";
            String main;
            if (b != null && f != null) {
                main = b + "와 " + f;
            } else if (b != null) {
                main = b;
            } else {
                main = f;
            }
            String result;
            if (databases.isEmpty()) {
                result = main == null ? UNKNOWN : main;
            } else {
                String db = "DB " + String.join("·", databases);
                result = main == null ? db : main + ", " + db;
            }
            return result.length() <= MAX_SUMMARY ? result : result.substring(0, MAX_SUMMARY);
        }
    }

    /** 파이프라인 인덱스(키를 가리기 전 원문)의 요약 한 줄. */
    public static String detect(List<SourceFile> files) {
        List<String[]> pairs = new ArrayList<>();
        files.forEach(f -> pairs.add(new String[] {f.path(), f.content()}));
        return scan(pairs).summary();
    }

    /** 저장된 인덱스 파일로 감지한다. 원문이 없는 행(null)은 건너뛴다 (개요 Q5·Q6). */
    public static Detected detectIndex(List<AnalysisFile> index) {
        List<String[]> pairs = new ArrayList<>();
        index.forEach(f -> pairs.add(new String[] {f.getPath(), f.getContent()}));
        return scan(pairs);
    }

    /** 빌드 파일(build.gradle·build.gradle.kts·pom.xml)인지. */
    public static boolean isBuildFile(String path) {
        return BUILD_FILES.contains(fileName(path));
    }

    /** {@code package.json}인지. */
    public static boolean isPackageJson(String path) {
        return fileName(path).equals("package.json");
    }

    /**
     * 설정 파일(application*.yml|yaml|properties)인지. 테스트 폴더의 설정(예: {@code src/test/resources})은 뺀다
     * (UC-3 리뷰).
     */
    public static boolean isConfigFile(String path) {
        return CONFIG_FILE.matcher(fileName(path)).matches()
                && FileSelector.layer(path, null) != Layer.TEST;
    }

    /**
     * 빌드 파일 원문에서 테스트 범위 의존성을 뺀다: Gradle {@code test*}·{@code androidTest*} 설정 줄(괄호로 여러 줄에 걸친 것 포함),
     * Maven {@code <scope>test</scope>} 의존성. 테스트 전용 H2·Testcontainers를 프로젝트 DB로 잡지 않게 한다 (UC-3 리뷰).
     */
    public static String withoutTestScope(String buildContent) {
        String gradle =
                GRADLE_TEST_LINE
                        .matcher(GRADLE_TEST_BLOCK.matcher(buildContent).replaceAll(""))
                        .replaceAll("");
        Matcher m = MAVEN_DEPENDENCY.matcher(gradle);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(
                    out,
                    MAVEN_TEST_SCOPE.matcher(m.group(1)).find()
                            ? ""
                            : Matcher.quoteReplacement(m.group()));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** 설정 원문의 {@code jdbc:<종류>} 종류들 (소문자, 나온 순서). */
    public static Set<String> jdbcKinds(String content) {
        Set<String> kinds = new LinkedHashSet<>();
        Matcher m = JDBC.matcher(withoutComments(content).toLowerCase(Locale.ROOT));
        while (m.find()) {
            kinds.add(m.group(1));
        }
        return kinds;
    }

    /**
     * 설정 원문에서 주석을 뺀다: {@code #}·{@code !}로 시작하는 줄과 줄 끝의 YAML 주석({@code " #"} 뒤). 예전 DB 연결을 주석으로 남긴
     * 설정이 스택에 들지 않게 한다 (PR #511 Codex 리뷰).
     */
    static String withoutComments(String content) {
        StringBuilder out = new StringBuilder();
        for (String line : content.split("\\R", -1)) {
            String trimmed = line.strip();
            if (trimmed.startsWith("#") || trimmed.startsWith("!")) {
                continue;
            }
            int inline = line.indexOf(" #");
            out.append(inline < 0 ? line : line.substring(0, inline)).append('\n');
        }
        return out.toString();
    }

    /** package.json dependencies·devDependencies의 이름. 깨진 JSON이면 빈 목록. */
    public static Set<String> dependencyNames(String content) {
        Set<String> names = new LinkedHashSet<>();
        try {
            JsonNode root = JSON.readTree(content);
            for (String field : List.of("dependencies", "devDependencies")) {
                JsonNode deps = root.path(field);
                if (deps.isObject()) {
                    deps.properties().forEach(e -> names.add(e.getKey()));
                }
            }
        } catch (JacksonException e) {
            // 깨진 package.json은 건너뛴다
        }
        return names;
    }

    private static Detected scan(List<String[]> files) {
        StringBuilder build = new StringBuilder();
        Set<String> packages = new LinkedHashSet<>();
        Set<String> jdbc = new LinkedHashSet<>();
        for (String[] file : files) {
            String path = file[0];
            String content = file[1];
            if (path == null || content == null) {
                continue;
            }
            if (isBuildFile(path)) {
                build.append(withoutTestScope(content).toLowerCase(Locale.ROOT)).append('\n');
            } else if (isPackageJson(path)) {
                packages.addAll(dependencyNames(content));
            } else if (isConfigFile(path)) {
                jdbc.addAll(jdbcKinds(content));
            }
        }
        String b = build.toString();

        Set<String> backend = new LinkedHashSet<>();
        BUILD_BACKEND.stream()
                .filter(e -> b.contains(e.getKey()))
                .forEach(e -> backend.add(e.getValue()));
        if (packages.contains("express")) {
            backend.add("Express");
        }
        Set<String> frontend = new LinkedHashSet<>();
        if (packages.contains("vue")) {
            frontend.add("Vue");
        }
        if (packages.contains("react")) {
            frontend.add("React");
        }
        if (packages.contains("next")) {
            frontend.add("Next.js");
        }
        if (packages.contains("typescript")) {
            frontend.add("TypeScript");
        }

        Set<String> databases = new LinkedHashSet<>();
        jdbc.stream().map(JDBC_DB::get).filter(n -> n != null).forEach(databases::add);
        BUILD_DB.stream()
                .filter(e -> b.contains(e.getKey()))
                .forEach(e -> databases.add(e.getValue()));
        PACKAGE_DB.stream()
                .filter(e -> packages.contains(e.getKey()))
                .forEach(e -> databases.add(e.getValue()));

        Set<String> tools = new LinkedHashSet<>();
        BUILD_TOOLS.stream()
                .filter(e -> b.contains(e.getKey()))
                .forEach(e -> tools.add(e.getValue()));
        if (packages.contains("graphql")) {
            tools.add("GraphQL");
        }
        if (packages.contains("jsonwebtoken")) {
            tools.add("JWT");
        }
        if (tools.contains(DGS)) {
            tools.remove("GraphQL");
        }
        return new Detected(
                List.copyOf(backend),
                List.copyOf(frontend),
                List.copyOf(databases),
                List.copyOf(tools));
    }

    private static String fileName(String path) {
        int slash = path.lastIndexOf('/');
        return (slash < 0 ? path : path.substring(slash + 1)).toLowerCase(Locale.ROOT);
    }
}
