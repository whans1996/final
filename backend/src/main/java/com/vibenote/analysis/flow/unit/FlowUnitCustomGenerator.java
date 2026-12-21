package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.full.ConfigValueStripper;
import com.vibenote.analysis.full.StaticRoute;
import com.vibenote.common.Level;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmModelNames;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 만드는 중(PENDING)인 선택 단원 하나를 만든다 (FR-1d AC46): 고른 파일(줄 번호) → LLM {@code custom_unit}(형식 오류면 1회 더)로
 * 이름·한 줄·단계 → 그 단계를 흐름 하나로 삼아 ROUTE 단원과 같은 {@code flow_unit}으로 확인 문항·면접 질문을 받아 → 저장. 어느 단계든 실패하면
 * FAILED로 두고 하루 한도에 세지 않는다.
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다. 흐름 실행기 스레드에서 돈다.
 */
@Component
public class FlowUnitCustomGenerator {

    public static final String PROMPT_VERSION = "custom-unit-v1";

    /** 파일 하나에 넣는 코드 글자 상한 (줄 번호 포함). 다섯 개면 약 15,000자. */
    static final int FILE_CHARS = 3000;

    private static final Logger log = LoggerFactory.getLogger(FlowUnitCustomGenerator.class);

    private final FlowUnitMapper mapper;
    private final FlowUnitCustomSaver saver;
    private final FlowUnitGenerator flowUnitGenerator;
    private final LlmClient llm;
    private final PromptTemplates templates;
    private final LlmModelNames modelNames;

    FlowUnitCustomGenerator(
            FlowUnitMapper mapper,
            FlowUnitCustomSaver saver,
            FlowUnitGenerator flowUnitGenerator,
            LlmClient llm,
            PromptTemplates templates,
            LlmModelNames modelNames) {
        this.mapper = mapper;
        this.saver = saver;
        this.flowUnitGenerator = flowUnitGenerator;
        this.llm = llm;
        this.templates = templates;
        this.modelNames = modelNames;
    }

    public void generate(long analysisId, long unitId, Level level) {
        try {
            Optional<FlowUnitRow> pending =
                    mapper.findUnit(analysisId, unitId)
                            .filter(u -> FlowUnitRow.CUSTOM.equals(u.source()))
                            .filter(u -> FlowUnitRow.PENDING.equals(u.status()));
            if (pending.isEmpty()) {
                return;
            }
            FlowUnitRow unit = pending.get();
            List<FlowUnitMapper.CustomFile> files = files(analysisId, unit);
            if (files.isEmpty()) {
                fail(unitId, "고른 파일이 없음");
                return;
            }
            Map<Long, String> contents = new HashMap<>();
            files.forEach(
                    f -> contents.put(f.id(), ConfigValueStripper.strip(f.path(), f.content())));
            Set<String> known = known(files);
            String project = mapper.findProjectName(analysisId).orElse("");

            Optional<CustomUnitParser.Draft> draft =
                    draft(analysisId, unit.createdBy(), project, level, files, contents, known);
            if (draft.isEmpty()) {
                fail(unitId, "custom_unit 형식 오류가 두 번 남");
                return;
            }
            StaticRoute route =
                    new StaticRoute(FlowUnitCustomService.METHOD, unit.path(), draft.get().steps());
            FlowUnitGenerator.Result result =
                    flowUnitGenerator.generate(
                            new FlowUnitGenerator.Input(
                                    analysisId, unit.createdBy(), project, null, level, known),
                            List.of(route),
                            contents,
                            e -> true);
            FlowUnitGenerator.Generated generated = result.flows().get(0);
            if (generated.draft() == null) {
                // 확인 문항·면접 질문이 없으면 4단계를 끝낼 수 없다 (AC46 "같은 4단계")
                fail(unitId, "flow_unit 형식 오류");
                return;
            }
            boolean saved =
                    saver.complete(
                            unit,
                            route,
                            draft.get(),
                            generated,
                            contents,
                            modelNames.modelFor(LlmStage.CUSTOM_UNIT));
            if (!saved) {
                log.info("선택 단원 {}: 그사이 FAILED가 되어 결과를 버림", unitId);
            }
        } catch (RuntimeException e) {
            log.warn("선택 단원 {}: 실패로 FAILED ({})", unitId, e.getClass().getSimpleName());
            fail(unitId, null);
        } catch (Error e) {
            log.error("선택 단원 {}: 치명적 오류로 FAILED", unitId);
            fail(unitId, null);
            throw e;
        }
    }

    /** 만드는 중인 단원의 단계 열에 담아 둔 고른 파일을 그 순서대로 읽는다. 그사이 지운 분석이면 비어 있다. */
    private List<FlowUnitMapper.CustomFile> files(long analysisId, FlowUnitRow unit) {
        List<Long> ids =
                unit.stepList().stream()
                        .map(FlowUnitStep::fileId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, FlowUnitMapper.CustomFile> byId = new HashMap<>();
        mapper.findCustomFiles(analysisId, ids).forEach(f -> byId.put(f.id(), f));
        return ids.stream().map(byId::get).filter(Objects::nonNull).toList();
    }

    /**
     * 고른 파일을 {@code <<<FILE no=n>>>}로 번호 붙여 {@code custom_unit}을 한 번(형식 오류면 한 번 더) 부른다. 평가 러너도 이
     * 메서드를 쓸 수 있게 열어 둔다.
     */
    Optional<CustomUnitParser.Draft> draft(
            long analysisId,
            Long userId,
            String project,
            Level level,
            List<FlowUnitMapper.CustomFile> files,
            Map<Long, String> contents,
            Set<String> known) {
        List<CustomUnitParser.Shown> shown = new ArrayList<>();
        StringBuilder blocks = new StringBuilder();
        for (FlowUnitMapper.CustomFile f : files) {
            int no = shown.size() + 1;
            String content = contents.get(f.id());
            String numbered = ExplainPrompts.numberLines(content == null ? "" : content);
            int last = ExplainPrompts.lastVisibleLine(numbered, FILE_CHARS);
            String body =
                    numbered.length() <= FILE_CHARS
                            ? numbered
                            : numbered.substring(0, FILE_CHARS) + "\n… (이하 생략)";
            if (!blocks.isEmpty()) {
                blocks.append("\n\n");
            }
            blocks.append(
                            "<<<FILE no=%d path=%s layer=%s>>>\n"
                                    .formatted(
                                            no,
                                            ExplainPrompts.escapeDelimiters(f.path()),
                                            ExplainPrompts.escapeDelimiters(
                                                    String.valueOf(f.layer()))))
                    .append(ExplainPrompts.escapeDelimiters(body))
                    .append("\n<<<END FILE>>>");
            shown.add(new CustomUnitParser.Shown(no, f, last));
        }
        String prompt =
                templates.render(
                        LlmStage.CUSTOM_UNIT,
                        Map.of(
                                "projectName",
                                ExplainPrompts.escapeDelimiters(project),
                                "level",
                                FlowUnitGenerator.levelText(level),
                                "files",
                                blocks.toString()));
        return LlmJsonCall.call(
                llm,
                new LlmRequest(LlmStage.CUSTOM_UNIT, null, prompt, userId, analysisId),
                root -> CustomUnitParser.parse(root, shown, contents, known));
    }

    /** 고른 파일 이름(확장자 뺀 것). */
    static Set<String> known(List<FlowUnitMapper.CustomFile> files) {
        Set<String> out = new LinkedHashSet<>();
        for (FlowUnitMapper.CustomFile f : files) {
            String name = f.path().substring(f.path().lastIndexOf('/') + 1);
            int dot = name.indexOf('.');
            out.add(dot > 0 ? name.substring(0, dot) : name);
        }
        return out;
    }

    private void fail(long unitId, String reason) {
        if (reason != null) {
            log.warn("선택 단원 {}: {} → FAILED", unitId, reason);
        }
        try {
            saver.fail(unitId);
        } catch (RuntimeException e) {
            log.error("선택 단원 {}: FAILED 기록 실패", unitId);
        }
    }
}
