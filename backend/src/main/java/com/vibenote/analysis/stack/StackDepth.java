package com.vibenote.analysis.stack;

import com.vibenote.analysis.pipeline.UnsupportedFiles;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 스택 하나를 어디까지 읽었는지 (AS-1 AC1). 스택 이름으로 짐작하지 않고 이 분석의 실제 결과로 정한다: 요청 흐름이 그 파일을 지나갔으면 FLOW, 그 파일에서
 * API를 찾았으면 ROUTE, 파일만 읽었으면 STRUCTURE, 지원 밖이라 읽지 않았으면 NOT_READ. 여러 파일이면 가장 깊은 쪽이다.
 */
@Schema(description = "스택별 읽은 깊이")
public record StackDepth(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "언어·형식 이름",
                        example = "Java")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일 수 (설정·테스트 파일 제외)",
                        example = "24")
                int files,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그 깊이까지 닿은 파일 수. STRUCTURE면 files와 같고 NOT_READ면 0",
                        example = "8")
                int reached,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "FLOW 요청 흐름이 이 파일들을 지나감, ROUTE API까지 찾음, STRUCTURE 파일 구조만 읽음,"
                                        + " NOT_READ 지원하지 않아 읽지 않음",
                        example = "FLOW")
                Depth depth) {

    /** 깊은 순. */
    public enum Depth {
        FLOW,
        ROUTE,
        STRUCTURE,
        NOT_READ
    }

    /** 확장자 하나의 집계 (AnalysisMapper.findStackReach). */
    public record Reach(String ext, int files, int routeFiles, int flowFiles) {}

    /** 읽은 확장자 → 이름. {@code xml}은 매퍼 파일만 집계에 들어온다. */
    private static final Map<String, String> READ =
            Map.of(
                    "java", "Java",
                    "xml", "MyBatis XML",
                    "vue", "Vue",
                    "jsx", "React",
                    "tsx", "React",
                    "js", "JavaScript",
                    "mjs", "JavaScript",
                    "ts", "TypeScript");

    /** 읽지 않은 확장자 → 이름. 여기 없는 것(문서·이미지 등)은 스택이 아니라 넣지 않는다. */
    private static final Map<String, String> NOT_READ =
            Map.ofEntries(
                    Map.entry("py", "Python"),
                    Map.entry("kt", "Kotlin"),
                    Map.entry("go", "Go"),
                    Map.entry("rb", "Ruby"),
                    Map.entry("php", "PHP"),
                    Map.entry("rs", "Rust"),
                    Map.entry("cs", "C#"),
                    Map.entry("c", "C"),
                    Map.entry("cpp", "C++"),
                    Map.entry("swift", "Swift"),
                    Map.entry("dart", "Dart"),
                    Map.entry("scala", "Scala"),
                    Map.entry("groovy", "Groovy"),
                    Map.entry("jsp", "JSP"),
                    Map.entry("svelte", "Svelte"),
                    Map.entry("html", "HTML"),
                    Map.entry("css", "CSS"),
                    Map.entry("scss", "SCSS"));

    /** 깊은 순, 같으면 파일이 많은 순, 이름순. */
    public static List<StackDepth> of(List<Reach> read, UnsupportedFiles.Extension[] unsupported) {
        Map<String, StackDepth> byName = new LinkedHashMap<>();
        for (Reach r : read) {
            String name = READ.get(r.ext().toLowerCase(Locale.ROOT));
            if (name != null) {
                Depth depth =
                        r.flowFiles() > 0
                                ? Depth.FLOW
                                : r.routeFiles() > 0 ? Depth.ROUTE : Depth.STRUCTURE;
                int reached =
                        switch (depth) {
                            case FLOW -> r.flowFiles();
                            case ROUTE -> r.routeFiles();
                            default -> r.files();
                        };
                byName.merge(
                        name, new StackDepth(name, r.files(), reached, depth), StackDepth::plus);
            }
        }
        if (unsupported != null) {
            for (UnsupportedFiles.Extension u : unsupported) {
                String name = NOT_READ.get(u.ext().toLowerCase(Locale.ROOT));
                if (name != null) {
                    byName.merge(
                            name,
                            new StackDepth(name, u.count(), 0, Depth.NOT_READ),
                            StackDepth::plus);
                }
            }
        }
        List<StackDepth> out = new ArrayList<>(byName.values());
        out.sort(
                Comparator.comparing(StackDepth::depth)
                        .thenComparing(Comparator.comparingInt(StackDepth::files).reversed())
                        .thenComparing(StackDepth::name));
        return List.copyOf(out);
    }

    private StackDepth plus(StackDepth other) {
        int order = depth.compareTo(other.depth);
        return new StackDepth(
                name,
                files + other.files,
                order == 0 ? reached + other.reached : order < 0 ? reached : other.reached,
                order <= 0 ? depth : other.depth);
    }
}
