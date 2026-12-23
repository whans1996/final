package com.vibenote.analysis.pipeline;

import com.vibenote.analysis.deploy.DeployConfig;
import com.vibenote.analysis.explain.JsApiRoutes;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * layer 판정 (F-05a 5.2절, F-26a 5.3절). 선별은 {@link ImportanceRanker}가 한다.
 *
 * <p>판정 규칙 중 경로만 보는 것(doc·test·migration)은 ZIP을 읽기 전에 인덱스 묶음을 나누는 데도 쓴다 ({@link #layer}에 content
 * null).
 */
public final class FileSelector {

    private static final Pattern APPLICATION_CONFIG =
            Pattern.compile("application[^/]*\\.(yml|yaml|properties)");
    private static final Set<String> DOMAIN_DIRS = Set.of("domain", "entity", "dto", "model");
    private static final Set<String> TEST_DIRS = Set.of("test", "tests", "__tests__", "e2e");
    private static final Pattern TEST_NAME =
            Pattern.compile(".+\\.(?:test|spec)\\.(?:java|js|mjs|vue|ts|tsx|jsx)");
    private static final Pattern JAVA_TEST_NAME = Pattern.compile(".+(?:Test|Tests|IT)\\.java");
    private static final Set<String> MIGRATION_DIRS = Set.of("migration", "migrations");
    private static final Pattern MIGRATION_FILE = Pattern.compile(".+\\.(?:sql|xml|ya?ml)");
    private static final Pattern FLYWAY_NAME = Pattern.compile("V\\d+(?:[._]\\d+)*__.+\\.sql");
    private static final Pattern JS_CONFIG = Pattern.compile(".+\\.config\\.(?:js|mjs|cjs|ts)");
    private static final Pattern JS_EXTENSION = Pattern.compile(".+\\.(?:js|mjs|ts|tsx|jsx)");

    /** {@code @RestControllerAdvice}·{@code @ControllerAdvice}는 단어 경계에서 걸러진다. */
    private static final Pattern CONTROLLER_ANNOTATION =
            Pattern.compile("@(?:\\w+\\.)*(?:Rest)?Controller\\b");

    /** {@code @ServiceActivator} 등은 단어 경계에서 걸러진다. */
    private static final Pattern SERVICE_ANNOTATION = Pattern.compile("@(?:\\w+\\.)*Service\\b");

    private static final Pattern MAPPER_ANNOTATION =
            Pattern.compile("@(?:\\w+\\.)*(?:Repository|Mapper)\\b");

    /** {@code @ConfigurationProperties}는 단어 경계에서 걸러진다. */
    private static final Pattern CONFIGURATION_ANNOTATION =
            Pattern.compile("@(?:\\w+\\.)*Configuration\\b");

    /** 설정 클래스 이름 (AU-1 AC25): {@code *AutoConfiguration}·{@code *Configuration}·{@code *Config}. */
    private static final Pattern CONFIG_CLASS_NAME =
            Pattern.compile(".+(?:AutoConfiguration|Configuration|Config)\\.java");

    /** 요청·응답 DTO 이름 (AU-1 AC25). */
    private static final Pattern DTO_NAME =
            Pattern.compile(".+(?:Request|Response|Dto|DTO)\\.java");

    private static final Pattern DOMAIN_ANNOTATION =
            Pattern.compile("@(?:\\w+\\.)*(?:Entity|Table)\\b");

    /** 요청 경로 Java: 서블릿 필터·Spring 인터셉터 (F-26b AC7, #283). 주석 밖 코드에서 본다. */
    private static final Pattern REQUEST_PATH_EXTENDS =
            Pattern.compile(
                    "\\bextends\\s+(?:[\\w.]+\\.)?(?:OncePerRequestFilter|GenericFilterBean)\\b");

    private static final Pattern IMPLEMENTS = Pattern.compile("\\bimplements\\b");

    /** {@code implements} 목록 안의 {@code Filter}·{@code HandlerInterceptor} (패키지 이름이 붙어도 된다). */
    private static final Pattern REQUEST_PATH_TYPE =
            Pattern.compile("(?<![\\w])(?:\\w+\\.)*(?:Filter|HandlerInterceptor)\\b(?!\\s*\\.)");

    /**
     * {@code implements} 뒤에서 보는 최대 글자 수. 본문 {@code {}·{@code ;}에서 먼저 멈춘다. 업로드 코드로 계산량을 불리지 않게 창을
     * 제한한다 (이 판정은 WorkBudget 밖이다, F-26b 리뷰).
     */
    static final int IMPLEMENTS_WINDOW = 500;

    private static final Pattern REQUEST_PATH_NAME =
            Pattern.compile(".+(?:Filter|Interceptor)\\.java");

    private FileSelector() {}

    /**
     * JWT 필터처럼 요청이 컨트롤러에 닿기 전에 지나는 Java 파일인지 (F-26b AC7, #283): 파일명 {@code *Filter.java}·{@code
     * *Interceptor.java}(domain layer 제외)이거나, 주석 밖 코드가 {@code OncePerRequestFilter}·{@code
     * GenericFilterBean}을 상속하거나 {@code Filter}·{@code HandlerInterceptor}를 구현한다. layer 판정과 별개로 선별
     * 가중치에만 쓴다. 테스트 파일은 아니다.
     */
    public static boolean isRequestPath(String path, String content) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        if (!name.endsWith(".java") || layer(path, null) == Layer.TEST) {
            return false;
        }
        // 파일명 규칙은 검색 조건 DTO(ProductSearchFilter)·엔티티에는 적용하지 않는다 (F-26b 리뷰, 12-01 결정)
        if (REQUEST_PATH_NAME.matcher(name).matches() && layer(path, content) != Layer.DOMAIN) {
            return true;
        }
        if (content == null) {
            return false;
        }
        String code = JavaComments.strip(content);
        return REQUEST_PATH_EXTENDS.matcher(code).find() || implementsRequestPath(code);
    }

    /** {@code implements} 목록(본문 {@code {}·{@code ;} 전까지, 최대 {@link #IMPLEMENTS_WINDOW}자)에 필터·인터셉터가 있는지. */
    private static boolean implementsRequestPath(String code) {
        Matcher m = IMPLEMENTS.matcher(code);
        Matcher type = REQUEST_PATH_TYPE.matcher(code);
        int from = 0;
        // 이미 본 창 뒤에서 다음 implements를 찾아 전체 O(n)으로 훑는다
        while (from < code.length() && m.find(from)) {
            int limit = Math.min(code.length(), m.end() + IMPLEMENTS_WINDOW);
            int stop = limit;
            for (int i = m.end(); i < limit; i++) {
                char c = code.charAt(i);
                if (c == '{' || c == ';') {
                    stop = i;
                    break;
                }
            }
            if (type.region(m.end(), stop).find()) {
                return true;
            }
            from = Math.max(stop, m.end() + 1);
        }
        return false;
    }

    /**
     * 판정 순서는 F-26a 5.3절 표와 같다 (위에서 먼저 맞는 것). 예: SecurityConfig.java는 domain/ 아래에 있어도 config, {@code
     * vite.config.js}는 js가 아니라 config. 어노테이션은 {@code .java}의 주석 밖에서만 본다. 파일명이 {@code
     * *Controller.java}가 아니어도 {@code @RestController}·{@code @Controller}가 있으면 controller다 (F-07
     * AC12, 예: {@code ArticlesApi.java}).
     *
     * @param content null이면 경로만으로 판정한다 (어노테이션 규칙을 건너뛴다)
     */
    public static Layer layer(String path, String content) {
        int slash = path.lastIndexOf('/');
        String name = path.substring(slash + 1);
        String lower = name.toLowerCase(Locale.ROOT);
        List<String> dirs = slash < 0 ? List.of() : List.of(path.substring(0, slash).split("/"));

        if (lower.endsWith(".md")) {
            return Layer.DOC;
        }
        if (dirs.stream().anyMatch(TEST_DIRS::contains)
                || TEST_NAME.matcher(lower).matches()
                || JAVA_TEST_NAME.matcher(name).matches()) {
            return Layer.TEST;
        }
        if ((MIGRATION_FILE.matcher(lower).matches() && isMigrationDir(dirs))
                || FLYWAY_NAME.matcher(name).matches()) {
            return Layer.MIGRATION;
        }

        if (DeployConfig.Kind.of(path) != null) {
            return Layer.DEPLOY; // AS-1 AC5
        }

        String code = lower.endsWith(".java") && content != null ? JavaComments.strip(content) : "";
        // AU-1 AC25: 자동 설정·설정 클래스와 요청·응답 DTO는 컨트롤러 이름·어노테이션이 섞여도 컨트롤러 층에 넣지 않는다
        if (lower.endsWith(".java")
                && (CONFIG_CLASS_NAME.matcher(name).matches()
                        || CONFIGURATION_ANNOTATION.matcher(code).find())) {
            return Layer.CONFIG;
        }
        if (lower.endsWith(".java") && (DTO_NAME.matcher(name).matches() || dirs.contains("dto"))) {
            return Layer.DOMAIN;
        }
        if (name.endsWith("Controller.java") || CONTROLLER_ANNOTATION.matcher(code).find()) {
            return Layer.CONTROLLER;
        }
        if (JsApiRoutes.isRouteFile(path, content)) {
            return Layer.CONTROLLER; // WP-5 AC19: Express 라우트·Next API 파일
        }
        if (name.endsWith("Service.java")
                || name.endsWith("ServiceImpl.java")
                || SERVICE_ANNOTATION.matcher(code).find()) {
            return Layer.SERVICE;
        }
        if (name.endsWith("Mapper.java")
                || name.endsWith("Mapper.xml")
                || name.endsWith("Dao.java")
                || name.endsWith("Repository.java")
                || (lower.endsWith(".xml") && dirs.contains("mapper"))
                || MAPPER_ANNOTATION.matcher(code).find()) {
            return Layer.MAPPER;
        }
        if (lower.endsWith(".vue")) {
            return Layer.VUE;
        }
        if (name.endsWith("Config.java")
                || APPLICATION_CONFIG.matcher(lower).matches()
                || lower.startsWith("build.gradle")
                || lower.equals("package.json")
                || lower.equals("pom.xml")
                || JS_CONFIG.matcher(lower).matches()
                || CONFIGURATION_ANNOTATION.matcher(code).find()) {
            return Layer.CONFIG;
        }
        if (JS_EXTENSION.matcher(lower).matches()) {
            return Layer.JS;
        }
        if (lower.endsWith(".java")
                && (dirs.stream().anyMatch(DOMAIN_DIRS::contains)
                        || DOMAIN_ANNOTATION.matcher(code).find())) {
            return Layer.DOMAIN;
        }
        return Layer.OTHER;
    }

    /** {@code db/migration}·{@code migrations}·{@code migration}·{@code db/changelog} 아래. */
    private static boolean isMigrationDir(List<String> dirs) {
        for (int i = 0; i < dirs.size(); i++) {
            if (MIGRATION_DIRS.contains(dirs.get(i))
                    || (dirs.get(i).equals("changelog") && i > 0 && dirs.get(i - 1).equals("db"))) {
                return true;
            }
        }
        return false;
    }
}
