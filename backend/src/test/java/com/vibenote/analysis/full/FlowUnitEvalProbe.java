package com.vibenote.analysis.full;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ApiDetector;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.flow.unit.FlowCheckBuilder;
import com.vibenote.analysis.flow.unit.FlowSelfExplanationGenerator;
import com.vibenote.analysis.flow.unit.FlowSelfExplanationResult;
import com.vibenote.analysis.flow.unit.FlowUnitGenerator;
import com.vibenote.analysis.flow.unit.FlowUnitPicker;
import com.vibenote.analysis.structure.StructureAnalyzer;
import com.vibenote.analysis.structure.http.ContextPathReader;
import com.vibenote.common.Level;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmModelNames;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * UX-8a AC22 평가: 앱과 같은 코드로 요청 경로를 만들고 흐름 단원을 고른 뒤 {@code flow_unit}을 부르고, 만든 흐름마다 {@code
 * flow_self_explain}을 한 번 불러 이름 실존률·근거 줄 유효율·스키마 적합률을 잰다. 학습자 글은 흐름 단계 이름으로 코드가 만든다 (eval 데이터를
 * 프롬프트에 쓰지 않는다).
 */
public final class FlowUnitEvalProbe {

    private FlowUnitEvalProbe() {}

    /**
     * @param index 분석 인덱스 파일 (원문 포함, id가 채워져 있어야 한다)
     * @param selfExplain true면 흐름마다 {@code flow_self_explain}도 부른다
     */
    public static Map<String, Object> run(
            LlmClient client,
            List<AnalysisFile> index,
            String projectName,
            String stack,
            Level level,
            int max,
            boolean selfExplain) {
        FullRunProperties properties =
                new FullRunProperties(
                        true,
                        false,
                        false,
                        true,
                        false,
                        false,
                        10,
                        6000,
                        20,
                        5,
                        8,
                        1,
                        200_000,
                        2,
                        true,
                        new FullRunProperties.Explain(false, 0, 0));
        List<AnalysisFile> files = index.stream().filter(f -> f.getContent() != null).toList();
        ApiDetector.Detection detection =
                ApiDetector.scan(
                        files.stream().filter(f -> "controller".equals(f.getLayer())).toList());
        StructureAnalyzer analyzer = new StructureAnalyzer(2000, 200);
        List<StaticRoute> routes =
                detection.apis().isEmpty()
                        ? List.of()
                        : StaticRouteBuilder.build(
                                files,
                                analyzer.analyze(
                                        files,
                                        detection.edgeCandidates(),
                                        ContextPathReader.read(
                                                files.stream()
                                                        .filter(AnalysisFile::isSelected)
                                                        .toList()),
                                        detection.incomplete(),
                                        analyzer.newBudget()),
                                detection.apis());
        List<StaticRoute> picked = FlowUnitPicker.pick(routes, max);
        Map<Long, String> contents = new HashMap<>();
        Set<String> known = new LinkedHashSet<>();
        for (AnalysisFile f : files) {
            contents.put(f.getId(), ConfigValueStripper.strip(f.getPath(), f.getContent()));
            String name = f.getPath().substring(f.getPath().lastIndexOf('/') + 1);
            known.add(name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name);
        }
        LlmModelNames names =
                new LlmModelNames(null) {
                    @Override
                    public String modelFor(LlmStage stage) {
                        return "eval";
                    }
                };
        FlowUnitGenerator generator =
                new FlowUnitGenerator(
                        new LlmCallGate(client, properties), new PromptTemplates(), names);
        FlowUnitGenerator.Result result =
                picked.isEmpty()
                        ? new FlowUnitGenerator.Result(List.of(), false, 0, null)
                        : generator.generate(
                                new FlowUnitGenerator.Input(
                                        0L, null, projectName, stack, level, known),
                                picked,
                                contents,
                                e -> false);

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("routes", routes.size());
        report.put("picked", picked.size());
        int drafted = 0;
        int grounded = 0;
        int checks = 0;
        int interview = 0;
        List<FlowCheckBuilder.Unit> units = new ArrayList<>();
        long unitId = 1;
        for (FlowUnitGenerator.Generated g : result.flows()) {
            if (g.draft() != null) {
                drafted++;
                checks += g.draft().checks().size();
                interview += g.draft().interview().size();
            }
            if (g.grounded()) {
                grounded++;
            }
            units.add(new FlowCheckBuilder.Unit(unitId++, g.route().steps(), g.draft()));
        }
        long predict =
                FlowCheckBuilder.build(units, contents).stream()
                        .filter(q -> q.question().type().name().equals("PREDICT_NEXT"))
                        .count();
        report.put("drafted", drafted);
        report.put("schemaRate", rate(drafted, picked.size()));
        report.put("groundedRate", rate(grounded, picked.size()));
        report.put("checks", checks);
        report.put("predict", predict);
        report.put("interview", interview);
        report.put("partial", result.partial());
        report.put("tokens", result.tokens());

        if (selfExplain) {
            report.put("selfExplain", selfExplain(client, result, contents, projectName, level));
        }
        return report;
    }

    private static Map<String, Object> selfExplain(
            LlmClient client,
            FlowUnitGenerator.Result result,
            Map<Long, String> contents,
            String projectName,
            Level level) {
        FlowSelfExplanationGenerator reviewer =
                new FlowSelfExplanationGenerator(
                        null, null, null, client, new PromptTemplates(), null);
        int calls = 0;
        int parsed = 0;
        int passed = 0;
        int items = 0;
        int grounded = 0;
        for (FlowUnitGenerator.Generated g : result.flows()) {
            List<RouteStep> steps = g.route().steps();
            String text = learnerText(g);
            calls++;
            Optional<FlowSelfExplanationResult> r =
                    reviewer.review(
                            new FlowSelfExplanationGenerator.Target(
                                    0L,
                                    null,
                                    level,
                                    projectName,
                                    g.draft() == null ? g.route().path() : g.draft().title(),
                                    g.route().method() + " " + g.route().path()),
                            steps,
                            contents,
                            text);
            if (r.isEmpty()) {
                continue;
            }
            parsed++;
            if (r.get().passed()) {
                passed++;
            }
            for (FlowSelfExplanationResult.Item i : r.get().items()) {
                items++;
                if (i.stepOrder() != null && i.startLine() != null) {
                    grounded++;
                }
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("calls", calls);
        out.put("schemaRate", rate(parsed, calls));
        out.put("items", items);
        out.put("lineValidRate", rate(grounded, items));
        out.put("passed", passed);
        return out;
    }

    /** 단계 이름을 차례로 이은 학습자 글 (30자 이상). */
    static String learnerText(FlowUnitGenerator.Generated g) {
        StringBuilder s =
                new StringBuilder(g.route().method())
                        .append(' ')
                        .append(g.route().path())
                        .append(" 요청은 ");
        List<RouteStep> steps = g.route().steps();
        for (int i = 0; i < steps.size(); i++) {
            RouteStep step = steps.get(i);
            String file = step.path().substring(step.path().lastIndexOf('/') + 1);
            s.append(file).append("의 ").append(step.symbol());
            s.append(i == steps.size() - 1 ? "에서 처리를 마쳐요." : "를 거쳐 ");
        }
        return s.toString();
    }

    private static double rate(int part, int total) {
        return total == 0 ? 0 : Math.round(part * 1000.0 / total) / 1000.0;
    }
}
