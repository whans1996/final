package com.vibenote.analysis.structure;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.domain.AnalysisFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * AU-1 AC7: 큰 저장소(이 저장소, Java 약 400개·Vue/JS 약 300개)에서 코드 지도 연결이 0개가 되던 문제의 재현. 테스트 작업 폴더(backend)의
 * 실제 소스를 분석 파일로 넣고 운영과 같은 예산(단계 2천만·3초)으로 계산한다.
 */
class StructureAnalyzerLargeRepoTest {

    private static final Path ROOT = Path.of("..").toAbsolutePath().normalize();

    private static final List<String> SELECTED =
            List.of(
                    "analysis/AnalysisController.java",
                    "analysis/AnalysisService.java",
                    "analysis/AnalysisMapper.java",
                    "quiz/QuizController.java",
                    "quiz/QuizService.java");

    /** 이 저장소의 BE main Java·FE src JS/Vue를 분석 파일로 (id는 경로순 1부터). */
    static List<AnalysisFile> repoFiles() {
        List<Path> paths = new ArrayList<>();
        for (String dir : List.of("backend/src/main/java", "frontend/src")) {
            try (Stream<Path> walk = Files.walk(ROOT.resolve(dir))) {
                walk.filter(Files::isRegularFile)
                        .filter(
                                p -> {
                                    String name = p.getFileName().toString();
                                    return (name.endsWith(".java")
                                                    || name.endsWith(".js")
                                                    || name.endsWith(".vue"))
                                            && !p.toString().contains("__tests__");
                                })
                        .forEach(paths::add);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        paths.sort(null);
        List<AnalysisFile> files = new ArrayList<>();
        long id = 1;
        for (Path p : paths) {
            AnalysisFile f = new AnalysisFile();
            f.setId(id++);
            f.setAnalysisId(1L);
            f.setPath(ROOT.relativize(p).toString().replace('\\', '/'));
            f.setLayer(layer(f.getPath()));
            // 실제 분석처럼 핵심 파일 몇 개만 선별(설명한 파일)이다
            f.setSelected(SELECTED.stream().anyMatch(f.getPath()::endsWith));
            try {
                f.setContent(Files.readString(p, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            files.add(f);
        }
        return files;
    }

    private static String layer(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        if (name.endsWith("Controller.java")) {
            return "controller";
        }
        if (name.endsWith("Service.java")) {
            return "service";
        }
        if (name.endsWith("Mapper.java")) {
            return "mapper";
        }
        return path.startsWith("frontend") ? "view" : "other";
    }

    @Test
    void AC7_이_저장소_크기_입력에서도_연결을_찾고_AnalysisController가_AnalysisService를_쓴다() {
        List<AnalysisFile> files = repoFiles();
        assertThat(files).hasSizeGreaterThan(500);
        Map<String, Long> idOf =
                files.stream()
                        .collect(Collectors.toMap(AnalysisFile::getPath, AnalysisFile::getId));
        StructureAnalyzer analyzer =
                new StructureAnalyzer(
                        Integer.MAX_VALUE,
                        100,
                        StructureAnalyzer.DEFAULT_MAX_WORK_STEPS,
                        StructureAnalyzer.DEFAULT_MAX_WORK_TIME);

        long started = System.nanoTime();
        WorkBudget budget = analyzer.newBudget();
        AnalysisStructureResponse response =
                analyzer.analyze(files, List.of(), null, false, budget);
        long millis = (System.nanoTime() - started) / 1_000_000;

        System.out.printf(
                "AU-1 AC7 재현: 파일 %d개, 간선 %d개, 예산 소진 %s, %dms%n",
                files.size(), response.edges().size(), budget.exhausted(), millis);
        assertThat(response.edges()).isNotEmpty();
        long controller =
                idOf.get("backend/src/main/java/com/vibenote/analysis/AnalysisController.java");
        long service = idOf.get("backend/src/main/java/com/vibenote/analysis/AnalysisService.java");
        Set<Long> calls =
                response.edges().stream()
                        .filter(e -> e.from() == controller)
                        .map(StructureEdge::to)
                        .collect(Collectors.toSet());
        assertThat(calls).contains(service);
    }

    @Test
    void AC8_scope_all을_400개로_잘라도_최상위_패키지가_5개_이상_남는다() {
        List<AnalysisFile> files = repoFiles();
        StructureAnalyzer analyzer =
                new StructureAnalyzer(
                        Integer.MAX_VALUE,
                        100,
                        StructureAnalyzer.DEFAULT_MAX_WORK_STEPS,
                        StructureAnalyzer.DEFAULT_MAX_WORK_TIME);
        AnalysisStructureResponse full =
                analyzer.analyze(files, List.of(), null, false, analyzer.newBudget());

        AnalysisStructureResponse limited = StructureScope.limit(full, 400, 600);

        Set<String> packages =
                limited.nodes().stream().map(n -> topPackage(n.path())).collect(Collectors.toSet());
        System.out.printf("AU-1 AC8: 최상위 패키지 %d개 %s%n", packages.size(), packages);
        assertThat(limited.nodes()).hasSize(400);
        assertThat(packages).hasSizeGreaterThanOrEqualTo(5);
        // 백엔드 한쪽만 남지 않는다 (선별·이어진 파일이 백엔드여도 나머지는 층별로 번갈아 고른다)
        assertThat(packages).anyMatch(p -> p.startsWith("fe:"));
        assertThat(packages.size()).isGreaterThanOrEqualTo(10);
    }

    /** backend는 com/vibenote 다음 폴더, frontend는 src 다음 폴더. */
    private static String topPackage(String path) {
        String base = "backend/src/main/java/com/vibenote/";
        String rest =
                path.startsWith(base)
                        ? path.substring(base.length())
                        : path.substring(path.indexOf("/src/") + 5);
        int slash = rest.indexOf('/');
        return (path.startsWith(base) ? "be:" : "fe:")
                + (slash < 0 ? "" : rest.substring(0, slash));
    }
}
