package com.vibenote.analysis.pipeline;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ApiDetector;
import com.vibenote.analysis.stack.StackDetector;
import com.vibenote.analysis.structure.AnalysisStructureResponse;
import com.vibenote.analysis.structure.StructureAnalyzer;
import com.vibenote.analysis.structure.StructureEdge;
import com.vibenote.analysis.structure.WorkBudget;
import com.vibenote.analysis.structure.http.ContextPathReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 인덱스에서 설명할 파일을 중요도로 고른다 (F-26a 5.4절).
 *
 * <p>importance = layer 가중치 + 연결 수 + 진입점 보너스. 연결 수는 구조 그래프(F-21a {@link StructureAnalyzer})에서 서로 다른
 * 파일 기준 {@code 2 × 들어오는 연결 + 나가는 연결}이다. FE·BE가 둘 다 있으면 한쪽이 자리를 다 가져가지 않게 몫을 나눈다.
 */
@Component
public class ImportanceRanker {

    private static final Logger log = LoggerFactory.getLogger(ImportanceRanker.class);

    private static final int MAX_DEGREE = 20;
    private static final int ENTRY_BONUS = 5;

    /** 경로에 중점 낱말이 든 파일 (WP-5 AC32). */
    static final int FOCUS_BONUS = 5;

    private static final Map<Layer, Integer> WEIGHTS = new EnumMap<>(Layer.class);

    static {
        WEIGHTS.put(Layer.CONTROLLER, 10);
        WEIGHTS.put(Layer.SERVICE, 8);
        WEIGHTS.put(Layer.MAPPER, 6);
        WEIGHTS.put(Layer.VUE, 6);
        WEIGHTS.put(Layer.CONFIG, 5);
        WEIGHTS.put(Layer.JS, 4);
        WEIGHTS.put(Layer.DOMAIN, 3);
        WEIGHTS.put(Layer.OTHER, 1);
    }

    private static final Pattern SPRING_BOOT_APPLICATION =
            Pattern.compile("@(?:\\w+\\.)*SpringBootApplication\\b");

    /**
     * {@code App.vue}·{@code App.tsx}·{@code App.jsx}, src 바로 아래 {@code
     * main.{js,ts,tsx,jsx}}·{@code index.{js,ts,tsx,jsx}}(React, F-26b AC6), {@code
     * router/index.{js,ts}}.
     */
    private static final Pattern ENTRY_PATH =
            Pattern.compile(
                    "(?:.*/)?(?:App\\.(?:vue|tsx|jsx)|src/App\\.js|src/(?:main|index)\\.(?:js|ts|tsx|jsx)"
                        + "|router/index\\.(?:js|ts))");

    private static final Pattern JS_FILE = Pattern.compile(".+\\.(?:js|mjs|cjs|ts)");

    /** React 컴포넌트 파일. layer는 js 그대로이되 가중치는 Vue 컴포넌트와 같다 (F-26b AC6). */
    private static final Set<String> COMPONENT_EXTENSIONS = Set.of("tsx", "jsx");

    /** JPA 엔티티 domain의 가중치: config와 같은 5 ({@code @Table}만 있으면 3 그대로, WP-5 AC20). */
    private static final int ENTITY_WEIGHT = 5;

    private static final Pattern ENTITY_ANNOTATION = Pattern.compile("@(?:\\w+\\.)*Entity\\b");

    /** 요청 경로 Java(필터·인터셉터)의 가중치 하한: service와 같다 (F-26b AC7, #283). */
    private static final int REQUEST_PATH_WEIGHT = 8;

    private static final Comparator<Scored> BY_SCORE =
            Comparator.comparingInt(Scored::importance).reversed().thenComparing(Scored::path);

    private final SelectionProperties properties;

    public ImportanceRanker(SelectionProperties properties) {
        this.properties = properties;
    }

    /**
     * 인덱스 전체에 선별 여부와 점수를 붙여 저장 순서로 돌려준다: 선별 파일을 (layer 선언 순서, 경로) 순으로 먼저, 이어서 선별되지 않은 파일을 경로 순으로
     * (5.4절 7).
     */
    public List<RankedFile> rank(List<SourceFile> index, int limit) {
        return rank(index, limit, List.of());
    }

    /**
     * @param focusWords 중점 낱말 ({@link FocusWords#of}). 경로에 하나라도 들면 {@link #FOCUS_BONUS}점을 더한다 (WP-5
     *     AC32)
     */
    public List<RankedFile> rank(List<SourceFile> index, int limit, List<String> focusWords) {
        List<SourceFile> sorted =
                index.stream().sorted(Comparator.comparing(SourceFile::path)).toList();
        List<Scored> candidates = new ArrayList<>();
        List<RankedFile> indexOnly = new ArrayList<>();
        for (SourceFile file : sorted) {
            Layer layer = FileSelector.layer(file.path(), file.content());
            if (layer.indexOnly()) {
                indexOnly.add(new RankedFile(file.path(), layer, file.content(), false, null));
            } else {
                candidates.add(new Scored(file, layer, 0));
            }
        }

        Map<String, Integer> degrees = degrees(candidates);
        List<Scored> scored =
                candidates.stream()
                        .map(
                                c ->
                                        new Scored(
                                                c.file(),
                                                c.layer(),
                                                weight(c)
                                                        + degrees.getOrDefault(c.path(), 0)
                                                        + (isEntry(c) ? ENTRY_BONUS : 0)
                                                        + (FocusWords.matches(c.path(), focusWords)
                                                                ? FOCUS_BONUS
                                                                : 0)))
                        .toList();

        Set<String> selected = choose(scored, limit);
        List<RankedFile> ranked = new ArrayList<>();
        scored.stream()
                .filter(s -> selected.contains(s.path()))
                .sorted(Comparator.comparing(Scored::layer).thenComparing(Scored::path))
                .forEach(s -> ranked.add(s.toRanked(true)));
        List<RankedFile> rest = new ArrayList<>(indexOnly);
        scored.stream()
                .filter(s -> !selected.contains(s.path()))
                .forEach(s -> rest.add(s.toRanked(false)));
        rest.sort(Comparator.comparing(RankedFile::path));
        ranked.addAll(rest);
        return ranked;
    }

    /**
     * 빌드 파일·application 설정 고정석(UC-3 Q8)을 먼저 채우고, (importance 내림차순, 경로) 순으로 FE·BE 몫 안에서 고르고, 한쪽이 몫을
     * 다 못 채우면 남은 자리를 다른 쪽이 같은 순서로 채운다. config는 실제로 고른 것만 세어 FE·BE 합쳐 {@code max-config}개까지 둔다
     * (#159: 몫이 찬 쪽의 config가 상한 자리를 먼저 차지하지 않게).
     */
    private Set<String> choose(List<Scored> scored, int limit) {
        List<Scored> ordered = scored.stream().sorted(BY_SCORE).toList();
        long feCandidates = scored.stream().filter(ImportanceRanker::isFrontend).count();
        int feShare = frontendShare(limit, feCandidates, scored.size());
        String base = javaBasePackage(scored.stream().map(Scored::path).toList());
        Map<String, String> modules = new HashMap<>();
        scored.forEach(s -> modules.put(s.path(), module(s.path(), base)));

        Set<String> chosen = new HashSet<>();
        int[] taken = new int[3]; // [FE, BE, config]
        Map<String, Integer> perModule = new HashMap<>();
        int[] quota = {feShare, limit - feShare};
        // UC-3 Q8: 빌드 파일 1개와 application 설정 1개를 점수와 상관없이 먼저 고른다 (각각 점수가 가장 높은 것, 쪽별 몫·config 상한에
        // 센다)
        Selection fixedSeats = new Selection(limit, quota, Integer.MAX_VALUE, modules);
        for (Predicate<String> fixed :
                List.<Predicate<String>>of(
                        StackDetector::isBuildFile, StackDetector::isConfigFile)) {
            ordered.stream()
                    .filter(s -> fixed.test(s.path()))
                    .findFirst()
                    .ifPresent(s -> fill(List.of(s), fixedSeats, chosen, taken, perModule));
        }
        // #557: 1차는 쪽별 몫과 기능 폴더별 상한 안에서, 2차는 상한 없이 몫 안에서, 3차는 몫이 남은 쪽의 자리를 다른 쪽이 채운다
        fill(
                ordered,
                new Selection(limit, quota, moduleCap(limit), modules),
                chosen,
                taken,
                perModule);
        fill(
                ordered,
                new Selection(limit, quota, Integer.MAX_VALUE, modules),
                chosen,
                taken,
                perModule);
        fill(
                ordered,
                new Selection(limit, new int[] {limit, limit}, Integer.MAX_VALUE, modules),
                chosen,
                taken,
                perModule);
        return chosen;
    }

    /** 한 번의 채우기 조건: 전체 상한, 쪽별 몫 [FE, BE], 기능 폴더 하나의 상한, 경로 → 기능 폴더. */
    private record Selection(int limit, int[] quota, int moduleCap, Map<String, String> modules) {}

    /** 기능 폴더 상한이 있는 1차에 고를 수 있는 최소 점수: service·요청 경로 가중치와 같은 8 (#557). */
    static final int SPREAD_MIN_SCORE = 8;

    /** 기능 폴더 하나가 1차에 차지할 수 있는 자리: max(3, ⌈limit/5⌉) (#557, 30이면 6). */
    static int moduleCap(int limit) {
        return Math.max(3, (limit + 4) / 5);
    }

    /**
     * {@code ordered} 순서로 쪽별 몫·config 상한·기능 폴더 상한 안에서 {@code chosen}이 상한이 될 때까지 더하고 {@code
     * taken}·{@code perModule}을 늘린다. config는 실제로 고른 것만 세어 FE·BE 합쳐 {@code max-config}개까지 둔다 (#159).
     */
    private void fill(
            List<Scored> ordered,
            Selection sel,
            Set<String> chosen,
            int[] taken,
            Map<String, Integer> perModule) {
        for (Scored s : ordered) {
            if (chosen.size() >= sel.limit()) {
                return;
            }
            boolean config = s.layer() == Layer.CONFIG;
            int side = isFrontend(s) ? 0 : 1;
            String module = sel.modules().get(s.path());
            // 기능 폴더 상한이 있는 1차에는 config를 고르지 않는다: config는 고정석·config 상한으로 따로 다루고, 몫이 찬 쪽 config가
            // 상한 자리를 먼저 차지하지 않게 한다 (#159)
            // 점수가 낮은 파일(타입 선언·유틸)이 작은 폴더라는 이유로 앞서지 않게 1차에는 service 수준 점수 이상만 고른다
            boolean capped = sel.moduleCap() != Integer.MAX_VALUE;
            if (chosen.contains(s.path())
                    || (capped && (config || s.importance() < SPREAD_MIN_SCORE))
                    || taken[side] >= sel.quota()[side]
                    || (config && taken[2] >= properties.maxConfig())
                    || perModule.getOrDefault(module, 0) >= sel.moduleCap()) {
                continue;
            }
            chosen.add(s.path());
            taken[side]++;
            perModule.merge(module, 1, Integer::sum);
            if (config) {
                taken[2]++;
            }
        }
    }

    private static final String JAVA_ROOT = "src/main/java";

    private static final Set<String> SPLIT_DIRS =
            Set.of("components", "pages", "views", "features", "modules");

    /** {@code src/main/java} 아래 Java 파일들의 공통 패키지 폴더 (예: {@code com/vibenote}). 없으면 빈 문자열. */
    static String javaBasePackage(List<String> paths) {
        List<String> common = null;
        for (String path : paths) {
            String pkg = javaPackageDir(path);
            if (pkg == null) {
                continue;
            }
            List<String> dirs = pkg.isEmpty() ? List.of() : List.of(pkg.split("/"));
            if (common == null) {
                common = dirs;
                continue;
            }
            int same = 0;
            while (same < Math.min(common.size(), dirs.size())
                    && common.get(same).equals(dirs.get(same))) {
                same++;
            }
            common = common.subList(0, same);
        }
        return common == null ? "" : String.join("/", common);
    }

    /** {@code …/src/main/java/} 아래 Java 파일의 패키지 폴더 (바로 아래면 빈 문자열). 아니면 null. */
    private static String javaPackageDir(String path) {
        if (!path.endsWith(".java")) {
            return null;
        }
        String marker = JAVA_ROOT + "/";
        int at = path.startsWith(marker) ? 0 : path.indexOf("/" + marker);
        if (at < 0) {
            return null;
        }
        int from = at == 0 ? marker.length() : at + 1 + marker.length();
        int slash = path.lastIndexOf('/');
        return slash < from ? "" : path.substring(from, slash);
    }

    /**
     * 기능 폴더 (#557). Java는 {@code src/main/java}의 공통 패키지 다음 칸까지({@code …/com/x/analysis}), 그 밖은
     * {@code src} 아래 첫 폴더까지이고 {@code components}·{@code pages}·{@code views}·{@code
     * features}·{@code modules}이면 한 칸 더 본다. {@code src}가 없으면 파일이 든 폴더다.
     */
    static String module(String path, String javaBase) {
        int slash = path.lastIndexOf('/');
        String dir = slash < 0 ? "" : path.substring(0, slash);
        String pkg = javaPackageDir(path);
        if (pkg != null) {
            String root = dir.substring(0, dir.length() - pkg.length()).replaceAll("/$", "");
            String prefix = javaBase.isEmpty() ? "" : javaBase + "/";
            if (!pkg.startsWith(prefix)
                    || pkg.length() == prefix.length() - 1
                    || pkg.equals(javaBase)) {
                return dir;
            }
            String rest = pkg.substring(prefix.length());
            int next = rest.indexOf('/');
            return root + "/" + prefix + (next < 0 ? rest : rest.substring(0, next));
        }
        String[] parts = dir.split("/");
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].equals("src")) {
                continue;
            }
            int end = Math.min(parts.length, i + 2);
            if (end < parts.length && SPLIT_DIRS.contains(parts[i + 1])) {
                end++;
            }
            return String.join("/", java.util.Arrays.copyOf(parts, end));
        }
        return dir;
    }

    /** FE 몫 = round(N × FE / 전체)를 [⌈N/3⌉, N − ⌈N/3⌉]로 자른다. 한쪽만 있으면 그쪽이 다 쓴다 (AC6). */
    static int frontendShare(int limit, long frontend, long total) {
        if (frontend == 0) {
            return 0;
        }
        if (frontend == total) {
            return limit;
        }
        int min = (limit + 2) / 3;
        int proportional = (int) Math.round((double) limit * frontend / total);
        return Math.min(limit - min, Math.max(min, proportional));
    }

    /** 경로 → 연결 수. 예산을 다 쓰면 그때까지 찾은 간선만 센다 (AC11). */
    private Map<String, Integer> degrees(List<Scored> candidates) {
        List<AnalysisFile> graph = new ArrayList<>();
        for (Scored c : candidates) {
            AnalysisFile file = new AnalysisFile();
            file.setId((long) graph.size() + 1);
            file.setPath(c.path());
            file.setLayer(c.layer().value());
            file.setContent(c.file().content());
            graph.add(file);
        }
        if (graph.isEmpty()) {
            return Map.of();
        }

        ApiDetector.Detection detection = ApiDetector.scan(graph);
        StructureAnalyzer analyzer =
                new StructureAnalyzer(
                        Integer.MAX_VALUE, 0, properties.maxWorkSteps(), properties.maxWorkTime());
        WorkBudget budget = analyzer.newBudget();
        AnalysisStructureResponse structure =
                analyzer.analyze(
                        graph,
                        detection.edgeCandidates(),
                        ContextPathReader.read(graph),
                        detection.incomplete(),
                        budget);
        if (budget.exhausted()) {
            log.warn(
                    "선별 그래프 계산 예산을 다 써서 그때까지 찾은 연결만 셉니다 (후보 {}개, 간선 {}개)",
                    graph.size(),
                    structure.edges().size());
        }

        Map<Long, Set<Long>> incoming = new HashMap<>();
        Map<Long, Set<Long>> outgoing = new HashMap<>();
        for (StructureEdge edge : structure.edges()) {
            if (edge.from() != edge.to()) {
                outgoing.computeIfAbsent(edge.from(), k -> new HashSet<>()).add(edge.to());
                incoming.computeIfAbsent(edge.to(), k -> new HashSet<>()).add(edge.from());
            }
        }
        Map<String, Integer> degrees = new HashMap<>();
        for (AnalysisFile file : graph) {
            int in = incoming.getOrDefault(file.getId(), Set.of()).size();
            int out = outgoing.getOrDefault(file.getId(), Set.of()).size();
            degrees.put(file.getPath(), Math.min(MAX_DEGREE, 2 * in + out));
        }
        return degrees;
    }

    /**
     * layer 가중치. {@code .tsx}·{@code .jsx}는 Vue 컴포넌트와 같은 6, 요청 경로 Java(필터·인터셉터)는 service와 같은 8을
     * 하한으로 둔다 (F-26b AC6·AC7). 주석 밖 {@code @Entity}가 있는 domain은 5다 (WP-5 AC20). layer 값은 바꾸지 않으므로
     * config 상한에도 세지 않는다.
     */
    private static int weight(Scored s) {
        int weight = WEIGHTS.get(s.layer());
        if (s.layer() == Layer.JS && COMPONENT_EXTENSIONS.contains(extension(s.path()))) {
            weight = WEIGHTS.get(Layer.VUE);
        }
        if (FileSelector.isRequestPath(s.path(), s.file().content())) {
            weight = Math.max(weight, REQUEST_PATH_WEIGHT);
        }
        if (s.layer() == Layer.DOMAIN && isEntity(s)) {
            weight = Math.max(weight, ENTITY_WEIGHT);
        }
        return weight;
    }

    /** 주석 밖에 {@code @Entity}가 있는 Java 파일 (WP-5 AC20). */
    private static boolean isEntity(Scored s) {
        String content = s.file().content();
        return content != null
                && s.path().toLowerCase(Locale.ROOT).endsWith(".java")
                && ENTITY_ANNOTATION.matcher(JavaComments.strip(content)).find();
    }

    private static boolean isEntry(Scored s) {
        if (ENTRY_PATH.matcher(s.path()).matches()) {
            return true;
        }
        return s.path().toLowerCase(Locale.ROOT).endsWith(".java")
                && SPRING_BOOT_APPLICATION.matcher(JavaComments.strip(s.file().content())).find();
    }

    /** FE = vue·js layer, {@code package.json}, JS 계열 설정 파일 (5.4절 5). */
    private static boolean isFrontend(Scored s) {
        if (s.layer() == Layer.VUE || s.layer() == Layer.JS) {
            return true;
        }
        String name = s.path().substring(s.path().lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        return s.layer() == Layer.CONFIG
                && (name.equals("package.json") || JS_FILE.matcher(name).matches());
    }

    private static String extension(String path) {
        int dot = path.lastIndexOf('.');
        return dot < 0 ? "" : path.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private record Scored(SourceFile file, Layer layer, int importance) {
        String path() {
            return file.path();
        }

        RankedFile toRanked(boolean selected) {
            return new RankedFile(file.path(), layer, file.content(), selected, importance);
        }
    }
}
