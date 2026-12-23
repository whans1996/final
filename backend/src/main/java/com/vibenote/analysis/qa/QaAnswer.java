package com.vibenote.analysis.qa;

import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;

/**
 * LLM이 돌려준 답 (스키마 {@code llm-schemas/qa.json}) 과 출처 검증 (WP-11 AC21·AC22, 6절). 출처의 조각 번호를 프롬프트에 넣은
 * 조각의 파일·경로로 바꾸고 줄 범위가 그 조각 안인지 본다. 답 본문의 {@code [n]}(조각 번호)은 남은 출처 순번으로 다시 매겨 FE가 {@code
 * citations[k-1]}과 잇게 하고, 남은 출처가 없는 표시는 지운다.
 */
record QaAnswer(boolean found, String answer, List<RawCitation> citations, boolean coach) {

    QaAnswer(boolean found, String answer, List<RawCitation> citations) {
        this(found, answer, citations, false);
    }

    static final String NOT_FOUND = "이 분석의 코드에서 근거를 찾지 못했어요. 질문을 파일·함수 이름으로 좁혀 보세요.";
    static final int MAX_ANSWER = 4000;
    static final int MAX_CITATIONS = 5;

    /**
     * 코드 표기·코드 블록(그룹 1, 그대로 둔다)이거나 출처 표시 {@code [n]}(그룹 2, {@code [1][3]}처럼 붙어 있으면 한 묶음).
     * 식별자·{@code ]}·{@code )} 바로 뒤의 {@code [0]}은 코드 인덱스라 출처로 보지 않는다. 번호는 두 자리까지(조각은 최대 6개)라 큰 숫자도
     * 예외 없이 지나간다.
     */
    private static final Pattern MARK =
            Pattern.compile("(`+)[\\s\\S]*?\\1|(?: |(?<![\\w\\])]))((?:\\[\\d{1,2}])+)");

    /** 출처 표시 묶음 안의 번호 하나. */
    private static final Pattern MARK_NUMBER = Pattern.compile("\\d+");

    record RawCitation(int chunk, int startLine, int endLine) {}

    /** 검증을 마친 답. */
    record Resolved(boolean found, String answer, List<Citation> citations) {}

    static QaAnswer parse(JsonNode node) {
        JsonNode found = node.get("found");
        if (found == null || !found.isBoolean()) {
            throw new InvalidResponseException("found가 boolean이 아님");
        }
        JsonNode answer = node.get("answer");
        String text = answer == null || answer.isNull() ? "" : LlmJsonCall.text(node, "answer");
        List<RawCitation> citations = new ArrayList<>();
        JsonNode list = node.get("citations");
        if (list != null && !list.isNull()) {
            if (!list.isArray()) throw new InvalidResponseException("citations가 배열이 아님");
            for (JsonNode c : list) {
                if (!c.path("chunk").isIntegralNumber()
                        || !c.path("startLine").isIntegralNumber()
                        || !c.path("endLine").isIntegralNumber()) {
                    continue;
                }
                citations.add(
                        new RawCitation(
                                c.get("chunk").asInt(),
                                c.get("startLine").asInt(),
                                c.get("endLine").asInt()));
            }
        }
        return new QaAnswer(found.asBoolean(), text, citations);
    }

    /**
     * 배우기 방 코치 답 ({@code llm-schemas/qa_coach.json}, FR-1c AC33). 답·힌트·되묻기를 한 글로 잇고, {@code CODE}
     * 출처는 파일·줄이 이번 턴 조각 안일 때만 그 조각 번호로 바꾼다. 카드·NCS·기록 출처는 코드가 따로 붙이므로 버린다. 코치 답은 출처가 없어도 답으로 남는다.
     */
    static QaAnswer parseCoach(JsonNode node, List<CodeChunk> prompted) {
        String reply = LlmJsonCall.text(node, "reply");
        String hint = node.path("hint").isString() ? node.get("hint").asString().strip() : "";
        String askBack =
                node.path("askBack").isString() ? node.get("askBack").asString().strip() : "";
        StringBuilder text = new StringBuilder(reply.strip());
        if (!hint.isEmpty()) text.append("\n\n힌트: ").append(hint);
        if (!askBack.isEmpty()) text.append("\n\n되물어 볼게요: ").append(askBack);
        List<RawCitation> citations = new ArrayList<>();
        JsonNode list = node.get("citations");
        if (list != null && list.isArray()) {
            for (JsonNode c : list) {
                if (!"CODE".equals(c.path("kind").asString(""))
                        || !c.path("fileId").isIntegralNumber()
                        || !c.path("startLine").isIntegralNumber()
                        || !c.path("endLine").isIntegralNumber()) {
                    continue;
                }
                long fileId = c.get("fileId").asLong();
                int start = c.get("startLine").asInt();
                int end = c.get("endLine").asInt();
                for (int i = 0; i < prompted.size(); i++) {
                    CodeChunk chunk = prompted.get(i);
                    if (chunk.fileId() == fileId && chunk.contains(start, end)) {
                        citations.add(new RawCitation(i + 1, start, end));
                        break;
                    }
                }
            }
        }
        return new QaAnswer(true, text.toString(), citations, true);
    }

    /** 응답 검사(AC34)에 두 번 걸린 코치 답: 고정 문구, 출처 없음. */
    static QaAnswer hintOnly() {
        return new QaAnswer(true, CoachAnswerGuard.HINT_ONLY, List.of(), true);
    }

    /** 근거를 찾지 못한 답 (AC21·AC22). */
    static Resolved notFound() {
        return new Resolved(false, NOT_FOUND, List.of());
    }

    Resolved resolve(List<CodeChunk> prompted) {
        if (!found || answer.isBlank()) {
            return notFound();
        }
        List<Citation> kept = new ArrayList<>();
        Map<Integer, Integer> order = new HashMap<>();
        for (RawCitation c : citations) {
            if (kept.size() == MAX_CITATIONS) break;
            if (c.chunk() < 1 || c.chunk() > prompted.size()) continue;
            CodeChunk chunk = prompted.get(c.chunk() - 1);
            if (!chunk.contains(c.startLine(), c.endLine())) continue;
            Citation citation =
                    Citation.code(chunk.fileId(), chunk.path(), c.startLine(), c.endLine());
            if (kept.contains(citation)) continue;
            kept.add(citation);
            order.putIfAbsent(c.chunk(), kept.size());
        }
        if (kept.isEmpty() && !coach) {
            return notFound();
        }
        Matcher m = MARK.matcher(answer);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            if (m.group(1) != null) {
                m.appendReplacement(out, Matcher.quoteReplacement(m.group()));
                continue;
            }
            // 붙어 있는 묶음 안에서 같은 번호는 한 번만 ("[1][1]" 방지)
            Set<Integer> seen = new LinkedHashSet<>();
            Matcher number = MARK_NUMBER.matcher(m.group(2));
            while (number.find()) {
                Integer k = order.get(Integer.parseInt(number.group()));
                if (k != null) seen.add(k);
            }
            StringBuilder marks = new StringBuilder();
            seen.forEach(k -> marks.append('[').append(k).append(']'));
            // 남은 번호가 없으면 앞 공백까지 지운다
            String space = !marks.isEmpty() && m.group().startsWith(" ") ? " " : "";
            m.appendReplacement(out, Matcher.quoteReplacement(space + marks));
        }
        m.appendTail(out);
        return new Resolved(true, LlmJsonCall.cut(out.toString().strip(), MAX_ANSWER), kept);
    }
}
