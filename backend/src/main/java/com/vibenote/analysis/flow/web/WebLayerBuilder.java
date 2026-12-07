package com.vibenote.analysis.flow.web;

import com.vibenote.analysis.flow.FlowStep;
import com.vibenote.analysis.flow.web.WebConceptNames.Frontend;
import com.vibenote.analysis.flow.web.WebFacts.FileFacts;
import com.vibenote.analysis.flow.web.WebFacts.FilterFact;
import com.vibenote.analysis.flow.web.WebFacts.FilterKind;
import com.vibenote.analysis.structure.HttpCallSite;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
        after.add(WebStepKey.TX_COMMIT, transactional(controllerFileId, steps, facts));
        after.add(
                WebStepKey.JSON_SERIALIZE,
                controller == null || controller.jsonLine() == null
                        ? List.of()
                        : List.of(evidence(controller, controller.jsonLine())));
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

    /** 흐름 단계 파일과 controller 중 @Transactional이 있는 파일 (AC5). fileId 오름차순. */
    private static List<WebEvidence> transactional(
            Long controllerFileId, List<FlowStep> steps, WebFacts facts) {
        Set<Long> ids = new LinkedHashSet<>();
        if (controllerFileId != null) {
            ids.add(controllerFileId);
        }
        for (FlowStep step : steps == null ? List.<FlowStep>of() : steps) {
            if (step.fileId() != null) {
                ids.add(step.fileId());
            }
        }
        return ids.stream()
                .sorted()
                .map(id -> facts.files().get(id))
                .filter(f -> f != null && f.transactionalLine() != null)
                .map(f -> evidence(f, f.transactionalLine()))
                .toList();
    }

    private static WebEvidence evidence(FileFacts file, int line) {
        return new WebEvidence(file.selected() ? file.fileId() : null, file.path(), line);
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
