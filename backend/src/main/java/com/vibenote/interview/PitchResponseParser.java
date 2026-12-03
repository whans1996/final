package com.vibenote.interview;

import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * 소개 자료 응답 검증·정리 (I-2 AC3·AC4, 5.3절). 스크립트가 없거나 근거가 검증된 기술 선택 항목이 하한보다 적으면 형식 오류로 본다 ({@link
 * LlmJsonCall}이 1회 다시 묻는다). 근거·개념 검증은 면접 질문({@link InterviewResponseParser}, I-1a AC3)과 같다.
 */
public final class PitchResponseParser {

    static final int MAX_SHORT_SCRIPT_CHARS = 400;
    static final int MAX_LONG_SCRIPT_CHARS = 1500;
    static final int MAX_NAME_CHARS = 60;
    static final int MAX_ROLE_CHARS = 300;
    static final int MAX_TRADEOFF_CHARS = 300;
    static final int MAX_ALTERNATIVES = 3;
    static final int MAX_ALTERNATIVE_CHARS = 100;
    static final int MAX_CONCEPTS = 2;

    private PitchResponseParser() {}

    /**
     * @param input 면접 입력 ({@link PitchPrompts.Input#base()}). 근거는 코드를 넣은 파일·줄 안에서만 받는다
     * @throws InvalidResponseException 형식이 틀리거나 남은 항목이 {@code minTechChoices}보다 적을 때
     */
    public static PitchContent parse(
            JsonNode root, InterviewPrompts.Input input, PitchProperties props) {
        if (root == null || !root.isObject()) {
            throw new InvalidResponseException("객체가 아님");
        }
        String shortScript = InterviewResponseParser.string(root.get("shortScript"));
        String longScript = InterviewResponseParser.string(root.get("longScript"));
        if (shortScript == null || longScript == null) {
            throw new InvalidResponseException("소개 스크립트가 없음");
        }
        if (!root.path("techChoices").isArray()) {
            throw new InvalidResponseException("techChoices 배열이 없음");
        }
        List<TechChoice> choices = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (JsonNode item : root.path("techChoices")) {
            if (choices.size() >= props.maxTechChoices()) {
                break;
            }
            TechChoice choice = choice(item, input);
            if (choice != null && names.add(choice.name().toLowerCase(Locale.ROOT))) {
                choices.add(choice);
            }
        }
        if (choices.size() < props.minTechChoices()) {
            throw new InvalidResponseException(
                    "유효한 기술 선택 " + choices.size() + "개 (최소 " + props.minTechChoices() + "개)");
        }
        return new PitchContent(
                LlmJsonCall.cut(shortScript, MAX_SHORT_SCRIPT_CHARS),
                LlmJsonCall.cut(longScript, MAX_LONG_SCRIPT_CHARS),
                List.copyOf(choices));
    }

    /** 버릴 항목이면 null. */
    private static TechChoice choice(JsonNode item, InterviewPrompts.Input input) {
        if (!item.isObject()) {
            return null;
        }
        String name = InterviewResponseParser.string(item.get("name"));
        String role = InterviewResponseParser.string(item.get("role"));
        String tradeoff = InterviewResponseParser.string(item.get("tradeoff"));
        if (name == null || role == null || tradeoff == null) {
            return null;
        }
        List<InterviewEvidence> evidence =
                InterviewResponseParser.evidence(item.get("evidence"), input, false);
        if (evidence.isEmpty()) {
            return null;
        }
        List<Long> conceptIds =
                InterviewResponseParser.conceptIds(item.get("conceptIds"), input.conceptIds());
        return new TechChoice(
                LlmJsonCall.cut(name, MAX_NAME_CHARS),
                LlmJsonCall.cut(role, MAX_ROLE_CHARS),
                alternatives(item.get("alternatives")),
                LlmJsonCall.cut(tradeoff, MAX_TRADEOFF_CHARS),
                evidence,
                List.copyOf(conceptIds.subList(0, Math.min(MAX_CONCEPTS, conceptIds.size()))));
    }

    private static List<String> alternatives(JsonNode node) {
        List<String> result = new ArrayList<>();
        if (node == null || !node.isArray()) {
            return result;
        }
        for (JsonNode a : node) {
            String value = InterviewResponseParser.string(a);
            if (value != null) {
                result.add(LlmJsonCall.cut(value, MAX_ALTERNATIVE_CHARS));
                if (result.size() == MAX_ALTERNATIVES) {
                    break;
                }
            }
        }
        return List.copyOf(result);
    }
}
