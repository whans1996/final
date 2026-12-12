package com.vibenote.analysis.flow.web;

import com.vibenote.analysis.flow.FlowScenario;
import com.vibenote.analysis.flow.FlowStep;
import com.vibenote.analysis.flow.web.WebConceptNames.Frontend;
import com.vibenote.analysis.flow.web.WebFacts.FileFacts;
import com.vibenote.analysis.flow.web.WebFacts.FilterFact;
import com.vibenote.analysis.flow.web.WebFacts.FilterKind;
import com.vibenote.analysis.structure.HttpCallSite;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 흐름 하나의 웹 바깥 층을 고정 표(W-1 5.2절)대로 조립한다. 순수 함수다. 코드 근거가 있는 단계만 싣고, 글은 화면의 고정 템플릿이 맡는다. */
public final class WebLayerBuilder {

    /** 단계마다 싣는 근거 수. 나머지는 moreEvidence로 센다. */
    static final int MAX_EVIDENCE = 3;

    private WebLayerBuilder() {}

    /**
     * @param method 흐름의 API method (개요 apis 값)
     * @param path 흐름의 API 경로
     * @param controllerFileId 개요 apis에서 그 API를 탐지한 controller 파일. 모르면 null
     * @param steps 흐름의 내 코드 단계 (fileId가 있는 단계의 파일만 트랜잭션 근거로 본다)
     * @param conceptIds 카드 이름 → 공개 카드 id. 없는 이름은 빠진다
     */
    public static FlowWebLayer build(
            String method,
            String path,
            Long controllerFileId,
            List<FlowStep> steps,
            WebFacts facts,
            Map<String, Long> conceptIds) {
        return build(method, path, FlowScenario.NORMAL, controllerFileId, steps, facts, conceptIds);
    }

    /**
     * 시나리오별 바깥 층 (#462). FAILURE면 뒤쪽이 "롤백 → 전역 예외 처리기가 오류 응답 → HTTP 응답 → 화면"이다(커밋·JSON 직렬화 없음). 예외
     * 처리기 단계는 분석에 {@code @RestControllerAdvice}·{@code @ControllerAdvice} 파일이 있을 때만 싣는다.
     */
    public static FlowWebLayer build(
            String method,
            String path,
            FlowScenario scenario,
            Long controllerFileId,
            List<FlowStep> steps,
            WebFacts facts,
            Map<String, Long> conceptIds) {
        boolean failure = scenario == FlowScenario.FAILURE;
        List<WebEvidence> callers = callers(method, path, facts);
        Frontend frontend = callers.isEmpty() ? Frontend.OTHER : Frontend.of(callers.get(0).path());
        FileFacts controller =
                controllerFileId == null ? null : facts.files().get(controllerFileId);
        List<WebEvidence> controllerEvidence =
                controller == null
                        ? List.of()
                        : List.of(
                                evidence(
                                        controller,
                                        controller.controllerLine() == null
                                                ? 1
                                                : controller.controllerLine()));
        boolean security = facts.filters().stream().anyMatch(f -> f.kind() == FilterKind.SECURITY);

        Steps before = new Steps(frontend, security, conceptIds);
        before.add(WebStepKey.BROWSER_EVENT, callers);
        before.add(WebStepKey.FE_CALL, callers);
        before.add(WebStepKey.HTTP_REQUEST, controllerEvidence);
        before.add(
                WebStepKey.FILTER,
                facts.filters().stream()
                        .sorted(Comparator.comparingLong(FilterFact::fileId))
                        .map(
                                f ->
                                        new WebEvidence(
                                                f.selected() ? f.fileId() : null,
                                                f.path(),
                                                f.line()))
                        .toList());
        before.add(WebStepKey.DISPATCHER, controllerEvidence);

        Steps after = new Steps(frontend, security, conceptIds);
        List<WebEvidence> tx = transactional(controllerFileId, steps, facts);
        if (failure) {
            after.add(WebStepKey.TX_ROLLBACK, tx);
            after.add(WebStepKey.ERROR_HANDLER, advices(facts));
        } else {
            after.add(WebStepKey.TX_COMMIT, tx);
            after.add(
                    WebStepKey.JSON_SERIALIZE,
                    controller == null || controller.jsonLine() == null
                            ? List.of()
                            : List.of(evidence(controller, controller.jsonLine())));
        }
        after.add(WebStepKey.HTTP_RESPONSE, controllerEvidence);
        after.add(WebStepKey.SCREEN_UPDATE, callers);
        return new FlowWebLayer(before.list, after.list);
    }

    /** 이 API를 받는다고 하나로 정해진 FE 호출 (AC1·AC3). fileId → 줄 순. */
    private static List<WebEvidence> callers(String method, String path, WebFacts facts) {
        List<WebEvidence> out = new ArrayList<>();
        facts.httpCalls().stream()
                .filter(c -> c.method().equals(method) && c.path().equals(path))
                .sorted(
                        Comparator.comparingLong(HttpCallSite::fromFileId)
                                .thenComparingInt(HttpCallSite::line))
                .forEach(
                        c -> {
                            FileFacts file = facts.files().get(c.fromFileId());
                            if (file != null) {
                                out.add(evidence(file, c.line()));
                            }
                        });
        return out;
    }

    /**
     * 트랜잭션 근거 (AC5, #462). 단계마다 그 단계 메서드({@code Class.method}의 method)에 붙은 줄 → 없으면 그 파일의 클래스 줄 순으로
     * 찾는다. 같은 클래스의 다른 메서드에만 붙은 줄은 가리키지 않는다. controller 파일이 단계에 없으면 클래스 줄만 본다. 파일마다 하나, fileId 오름차순.
     */
    private static List<WebEvidence> transactional(
            Long controllerFileId, List<FlowStep> steps, WebFacts facts) {
        Map<Long, Integer> lines = new java.util.TreeMap<>();
        for (FlowStep step : steps == null ? List.<FlowStep>of() : steps) {
            FileFacts file = step.fileId() == null ? null : facts.files().get(step.fileId());
            if (file == null || lines.containsKey(file.fileId())) {
                continue;
            }
            Integer line = file.methodTransactionalLines().get(methodOf(step.symbol()));
            if (line == null) {
                line = file.transactionalLine();
            }
            if (line != null) {
                lines.put(file.fileId(), line);
            }
        }
        FileFacts controller =
                controllerFileId == null ? null : facts.files().get(controllerFileId);
        if (controller != null
                && !lines.containsKey(controller.fileId())
                && controller.transactionalLine() != null) {
            lines.put(controller.fileId(), controller.transactionalLine());
        }
        return lines.entrySet().stream()
                .map(e -> evidence(facts.files().get(e.getKey()), e.getValue()))
                .toList();
    }

    /**
     * 단계 symbol의 메서드 이름. {@code Class.method}·{@code Class.method()}·{@code Class#method}·{@code
     * Class::method}를 같게 본다 ({@code SymbolRangeScanner.split}과 같은 규칙, 리뷰 권장 1). 없으면 빈 글자.
     */
    static String methodOf(String symbol) {
        if (symbol == null) {
            return "";
        }
        String trimmed = symbol.strip().replaceFirst("(?s)\\(.*\\)\\s*$", "");
        String[] parts = trimmed.split("::|#|\\.");
        return parts.length == 0 ? "" : parts[parts.length - 1];
    }

    /** 전역 예외 처리기 파일 (#462). WebFactsReader가 흐름 입력과 같은 하나에만 줄을 둔다. */
    private static List<WebEvidence> advices(WebFacts facts) {
        return facts.files().values().stream()
                .filter(f -> f.adviceLine() != null)
                .sorted(Comparator.comparingLong(FileFacts::fileId))
                .map(f -> evidence(f, f.adviceLine()))
                .toList();
    }

    /** 근거는 늘 fileId를 단다. 선별 밖 파일 근거를 남에게 가리는 일은 {@link #scope}가 한다 (#468). */
    private static WebEvidence evidence(FileFacts file, int line) {
        return new WebEvidence(file.fileId(), file.path(), line);
    }

    /**
     * 보는 사람에 맞춘 웹 바깥 층 (#468, 결정 D13). 주인이면 그대로(선별 밖 파일도 연다, F-28b). 남이면 지금 선별 파일이 아닌 근거를 빼고, 근거가
     * 남지 않은 단계는 싣지 않는다 (근거가 없으면 단계를 싣지 않는 규칙과 같다).
     */
    public static FlowWebLayer scope(FlowWebLayer layer, boolean owner, WebFacts facts) {
        if (layer == null || owner) {
            return layer;
        }
        return new FlowWebLayer(visible(layer.before(), facts), visible(layer.after(), facts));
    }

    private static List<WebStep> visible(List<WebStep> steps, WebFacts facts) {
        List<WebStep> out = new ArrayList<>();
        for (WebStep step : steps) {
            List<WebEvidence> kept =
                    step.evidence().stream()
                            .filter(
                                    e -> {
                                        FileFacts f =
                                                e.fileId() == null
                                                        ? null
                                                        : facts.files().get(e.fileId());
                                        return f != null && f.selected();
                                    })
                            .toList();
            if (!kept.isEmpty()) {
                out.add(new WebStep(step.key(), kept, step.moreEvidence(), step.concepts()));
            }
        }
        return out;
    }

    private static final class Steps {
        private final Frontend frontend;
        private final boolean security;
        private final Map<String, Long> conceptIds;
        private final List<WebStep> list = new ArrayList<>();

        Steps(Frontend frontend, boolean security, Map<String, Long> conceptIds) {
            this.frontend = frontend;
            this.security = security;
            this.conceptIds = conceptIds;
        }

        /** 근거가 없으면 단계를 싣지 않는다. */
        void add(WebStepKey key, List<WebEvidence> evidence) {
            if (evidence.isEmpty()) {
                return;
            }
            List<WebConcept> concepts =
                    WebConceptNames.of(key, frontend, security).stream()
                            .filter(conceptIds::containsKey)
                            .map(name -> new WebConcept(conceptIds.get(name), name))
                            .toList();
            list.add(
                    new WebStep(
                            key,
                            List.copyOf(
                                    evidence.subList(0, Math.min(MAX_EVIDENCE, evidence.size()))),
                            Math.max(0, evidence.size() - MAX_EVIDENCE),
                            concepts));
        }
    }
}
