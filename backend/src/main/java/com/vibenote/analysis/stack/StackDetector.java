package com.vibenote.analysis.stack;

import com.vibenote.analysis.pipeline.SourceFile;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * 인덱스의 빌드 파일로 프로젝트 스택을 한 줄로 요약한다 (WP-4 AC25, spec 5.2절). 결과는 {@code analyses.stack_summary}에 두고 분석
 * 단계 프롬프트 첫 줄({@code {{stack}}})에 쓴다.
 *
 * <p>{@code build.gradle}·{@code build.gradle.kts}·{@code pom.xml} 원문에 {@code spring-boot}·{@code
 * mybatis}·{@code spring-boot-starter-data-jpa}가 있는지, {@code package.json}의
 * dependencies·devDependencies 이름에 {@code vue}·{@code react}·{@code next}·{@code express}·{@code
 * typescript}가 있는지 본다. 파일이 여럿이면(모노레포) 합치고, 백엔드 이름과 프런트 이름을 "{백엔드} 백엔드와 {프런트} 프런트"로 잇는다. Express는
 * 백엔드 이름이다.
 */
public final class StackDetector {

    /** 아무것도 못 찾았을 때. */
    public static final String UNKNOWN = "웹 프로젝트";

    private static final Set<String> BUILD_FILES =
            Set.of("build.gradle", "build.gradle.kts", "pom.xml");

    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private StackDetector() {}

    public static String detect(List<SourceFile> files) {
        boolean springBoot = false;
        boolean mybatis = false;
        boolean jpa = false;
        Set<String> packages = new LinkedHashSet<>();
        for (SourceFile file : files) {
            String name = fileName(file.path());
            if (BUILD_FILES.contains(name)) {
                String content = file.content().toLowerCase(Locale.ROOT);
                springBoot |= content.contains("spring-boot");
                mybatis |= content.contains("mybatis");
                jpa |= content.contains("spring-boot-starter-data-jpa");
            } else if (name.equals("package.json")) {
                packages.addAll(dependencyNames(file.content()));
            }
        }

        Set<String> backend = new LinkedHashSet<>();
        if (springBoot) {
            backend.add("Spring Boot");
        }
        if (mybatis) {
            backend.add("MyBatis");
        }
        if (jpa) {
            backend.add("JPA");
        }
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

        String back = backend.isEmpty() ? null : String.join("·", backend) + " 백엔드";
        String front = frontend.isEmpty() ? null : String.join("·", frontend) + " 프런트";
        if (back != null && front != null) {
            return back + "와 " + front;
        }
        if (back != null) {
            return back;
        }
        return front != null ? front : UNKNOWN;
    }

    private static String fileName(String path) {
        int slash = path.lastIndexOf('/');
        return (slash < 0 ? path : path.substring(slash + 1)).toLowerCase(Locale.ROOT);
    }

    /** dependencies·devDependencies의 이름. 깨진 JSON이면 빈 목록. */
    private static Set<String> dependencyNames(String content) {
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
}
