package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.analysis.full.GroundingChecker;
import com.vibenote.analysis.full.RouteStep;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;

/**
 * {@code custom_unit} 응답 검증·정리 (FR-1d AC46). 단계의 {@code fileId}는 프롬프트의 {@code <<<FILE no=n>>>} 번호다.
 * 번호가 없거나 범위 밖인 단계는 버리고, 줄 범위는 프롬프트에 보여 준 줄 안으로 자르며(밖이면 줄 없음), 이름은 코드 이름 모양만 남긴다. 이름·문장 속 백틱 이름이 그
 * 파일 원문에 없으면 그 단계는 "추정"(grounded=false)이다. 남는 단계가 없거나 이름이 없으면 형식 오류다.
 */
final class CustomUnitParser {

    /** 단계 수 상한 (흐름 단원 프롬프트에 넣는 상한과 같다). */
    static final int MAX_STEPS = FlowUnitGenerator.MAX_STEPS;

    static final int SENTENCE_MAX = 80;

    private static final Pattern SYMBOL =
            Pattern.compile("[A-Za-z_$][\\w$]*(\\.[A-Za-z_$][\\w$]*)*");

    private static final int SYMBOL_MAX = 100;

    /** 프롬프트에 넣은 파일 하나: 번호(1부터), 행, 보여 준 마지막 줄. */
    record Shown(int no, FlowUnitMapper.CustomFile file, int lastLine) {}

    /**
     * @param steps 순서를 1부터 다시 매긴 단계 (파일·줄·이름·문장·실존)
     * @param why 단계 order → "왜"
     */
    record Draft(String title, String oneLine, List<RouteStep> steps, Map<Integer, String> why) {

        /** 모든 단계 문장·이름을 코드에서 찾았는가. */
        boolean grounded() {
            return steps.stream().allMatch(RouteStep::grounded);
        }
    }

    private CustomUnitParser() {}

    /**
     * @param contents 파일 id → 원문 (설정 파일은 값을 지운 본문)
     * @param known 고른 파일 이름(확장자 뺀 것). 다른 파일의 클래스 이름을 문장에 써도 실존으로 본다
     */
    static Draft parse(
            JsonNode root, List<Shown> shown, Map<Long, String> contents, Set<String> known) {
        String title = text(root, "title");
        if (title == null) {
            throw new InvalidResponseException("title 없음");
        }
        Map<Integer, Shown> byNo = new HashMap<>();
        shown.forEach(s -> byNo.put(s.no(), s));
        record Raw(int order, int index, RouteStep step, String why) {}
        List<Raw> raws = new ArrayList<>();
        int index = 0;
        for (JsonNode s : root.path("steps")) {
            index++;
            Shown file = s.path("fileId").isNumber() ? byNo.get(s.path("fileId").asInt()) : null;
            if (file == null) {
                continue;
            }
            int order = s.path("order").isNumber() ? s.path("order").asInt() : Integer.MAX_VALUE;
            String symbol = symbol(text(s, "symbol"));
            Integer start = null;
            Integer end = null;
            if (s.path("startLine").isNumber() && file.lastLine() > 0) {
                int a = s.path("startLine").asInt();
                int b = s.path("endLine").isNumber() ? s.path("endLine").asInt() : a;
                if (a >= 1 && a <= file.lastLine()) {
                    start = a;
                    end = Math.min(Math.max(a, b), file.lastLine());
                }
            }
            String sentence = FlowUnitGenerator.clip(text(s, "sentence"), SENTENCE_MAX);
            String why = FlowUnitGenerator.clip(text(s, "why"), FlowUnitGenerator.WHY_MAX);
            Set<String> names =
                    GroundingChecker.names(
                            symbol == null ? List.of() : List.of(symbol), sentence, why);
            String content = contents.get(file.file().id());
            boolean grounded =
                    GroundingChecker.missing(
                                    names,
                                    file.file().path() + "\n" + (content == null ? "" : content),
                                    known)
                            .isEmpty();
            raws.add(
                    new Raw(
                            order,
                            index,
                            new RouteStep(
                                    0,
                                    file.file().layer(),
                                    file.file().id(),
                                    file.file().path(),
                                    symbol,
                                    start,
                                    end,
                                    sentence,
                                    grounded),
                            why));
        }
        if (raws.isEmpty()) {
            throw new InvalidResponseException("쓸 수 있는 단계 없음");
        }
        raws.sort(Comparator.comparingInt(Raw::order).thenComparingInt(Raw::index));
        List<RouteStep> steps = new ArrayList<>();
        Map<Integer, String> why = new HashMap<>();
        for (Raw r : raws.subList(0, Math.min(MAX_STEPS, raws.size()))) {
            int order = steps.size() + 1;
            RouteStep st = r.step();
            steps.add(
                    new RouteStep(
                            order,
                            st.layer(),
                            st.fileId(),
                            st.path(),
                            st.symbol(),
                            st.startLine(),
                            st.endLine(),
                            st.sentence(),
                            st.grounded()));
            if (r.why() != null) {
                why.put(order, r.why());
            }
        }
        return new Draft(
                FlowUnitGenerator.clip(title, FlowUnitGenerator.TITLE_MAX),
                FlowUnitGenerator.clip(text(root, "oneLine"), FlowUnitGenerator.ONE_LINE_MAX),
                steps,
                why);
    }

    /** 코드 이름 모양(점으로 이은 식별자)만 남긴다. */
    static String symbol(String raw) {
        if (raw == null || raw.length() > SYMBOL_MAX) {
            return null;
        }
        String s = raw.strip();
        if (s.endsWith("()")) {
            s = s.substring(0, s.length() - 2);
        }
        return SYMBOL.matcher(s).matches() ? s : null;
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.path(field);
        if (!v.isString() || v.asString().isBlank()) {
            return null;
        }
        return v.asString().strip();
    }
}
