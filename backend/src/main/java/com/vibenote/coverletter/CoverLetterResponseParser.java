package com.vibenote.coverletter;

import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.coverletter.CoverLetterResult.Blank;
import com.vibenote.coverletter.CoverLetterResult.Material;
import com.vibenote.coverletter.CoverLetterResult.Question;
import com.vibenote.coverletter.CoverLetterResult.Sentence;
import com.vibenote.coverletter.CoverLetterResult.Star;
import com.vibenote.coverletter.CoverLetterResult.Strength;
import com.vibenote.coverletter.CoverLetterResult.Warning;
import com.vibenote.interview.InterviewEvidence;
import com.vibenote.interview.InterviewPrompts;
import com.vibenote.interview.InterviewResponseParser;
import com.vibenote.team.OwnershipPaths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import tools.jackson.databind.JsonNode;

/**
 * 자소서 검증 응답 검증·정리 (WP-9 AC11·AC12·AC14·AC15·AC30, 6절). 라벨은 서버가 정한다: {@code kind = NOT_CODE} →
 * {@code NOT_CODE}, 유효 근거 0개 → {@code NOT_FOUND}, 그 밖에 {@code support} FULL → {@code CONFIRMED},
 * PARTIAL → {@code PARTIAL}, NONE → {@code NOT_FOUND}. 근거는 면접 질문과 같은 규칙({@link
 * InterviewResponseParser#evidence})으로 확인한다.
 *
 * <p>예외 메시지에는 LLM 응답·자소서 원문을 넣지 않는다 (AC4). {@link LlmJsonCall}이 로그에 남기기 때문이다.
 */
public final class CoverLetterResponseParser {

    static final int MAX_CLAIM_CHARS = 40;
    static final int MIN_QUESTIONS = 3;
    static final int MAX_QUESTIONS = 5;
    static final int MAX_QUESTION_CHARS = 300;
    static final int MAX_INTENT_CHARS = 200;
    static final int MAX_STRENGTHS = 3;
    static final int MAX_TITLE_CHARS = 100;
    static final int MAX_DETAIL_CHARS = 400;
    static final int MIN_MATERIALS = 2;
    static final int MAX_MATERIALS = 5;
    static final int MIN_BLANKS = 3;
    static final int MAX_BLANKS = 5;

    private CoverLetterResponseParser() {}

    /**
     * CHECK 응답.
     *
     * @param sentenceCount 서버가 나눈 문장 수. 응답은 1..n 번호를 하나씩 모두 가져야 한다
     * @throws InvalidResponseException 번호가 빠지거나 겹침, claim이 비었거나 40자 초과, 유효한 질문이 3개 미만
     */
    public static CoverLetterResult parseCheck(
            JsonNode root, InterviewPrompts.Input input, int sentenceCount) {
        if (root == null || !root.isObject() || !root.path("sentences").isArray()) {
            throw new InvalidResponseException("sentences 배열이 없음");
        }
        List<String> owned = input.ownedPaths();
        Map<Integer, Sentence> byNo = new TreeMap<>();
        for (JsonNode item : root.path("sentences")) {
            Sentence s = sentence(item, input, sentenceCount, owned);
            if (byNo.putIfAbsent(s.no(), s) != null) {
                throw new InvalidResponseException("문장 번호가 겹침: " + s.no());
            }
        }
        if (byNo.size() != sentenceCount) {
            throw new InvalidResponseException(
                    "문장 " + byNo.size() + "개 (나눈 문장 " + sentenceCount + "개)");
        }
        List<Question> questions = questions(root.path("questions"), sentenceCount);
        if (questions.size() < MIN_QUESTIONS) {
            throw new InvalidResponseException(
                    "유효한 질문 " + questions.size() + "개 (최소 " + MIN_QUESTIONS + "개)");
        }
        return CoverLetterResult.check(
                List.copyOf(byNo.values()),
                questions,
                strengths(root.path("missingStrengths"), input));
    }

    /**
     * CHECK 응답 + claim이 원문 문장을 그대로 옮기지 않았는지 확인한다. {@code result}에는 원문 문장을 넣지 않으므로(4절, 결정 13), 짧은
     * 문장을 claim에 통째로 옮긴 응답은 형식 오류로 한 번 더 부른다 (리뷰 반영).
     *
     * @param sentences 서버가 나눈 문장 (번호 순)
     */
    public static CoverLetterResult parseCheck(
            JsonNode root, InterviewPrompts.Input input, List<String> sentences) {
        CoverLetterResult result = parseCheck(root, input, sentences.size());
        for (Sentence s : result.sentences()) {
            if (copiesSentence(s.claim(), sentences.get(s.no() - 1))) {
                throw new InvalidResponseException("문장 " + s.no() + "의 claim이 원문과 같음");
            }
        }
        return result;
    }

    /** 공백·문장부호를 뗀 claim이 문장을 품거나, 문장 안에 있으면서 문장 길이의 80% 이상이면 옮긴 것으로 본다. */
    static boolean copiesSentence(String claim, String sentence) {
        String c = normalized(claim);
        String s = normalized(sentence);
        if (c.isEmpty() || s.isEmpty()) {
            return false;
        }
        return c.contains(s) || (s.contains(c) && c.length() * 10 >= s.length() * 8);
    }

    private static String normalized(String text) {
        return text.replaceAll("[\\s\\p{P}\\p{S}]", "").toLowerCase(Locale.ROOT);
    }

    private static Sentence sentence(
            JsonNode item, InterviewPrompts.Input input, int sentenceCount, List<String> owned) {
        if (!item.isObject()) {
            throw new InvalidResponseException("문장 항목이 객체가 아님");
        }
        JsonNode noNode = item.get("no");
        if (noNode == null || !noNode.isIntegralNumber() || !noNode.canConvertToInt()) {
            throw new InvalidResponseException("문장 번호가 없음");
        }
        int no = noNode.asInt();
        if (no < 1 || no > sentenceCount) {
            throw new InvalidResponseException("범위 밖 문장 번호: " + no);
        }
        String claim = InterviewResponseParser.string(item.get("claim"));
        if (claim == null || claim.codePointCount(0, claim.length()) > MAX_CLAIM_CHARS) {
            throw new InvalidResponseException("문장 " + no + "의 claim이 비었거나 너무 김");
        }
        String kind = upper(item.get("kind"));
        if (!"CODE".equals(kind) && !"NOT_CODE".equals(kind)) {
            throw new InvalidResponseException("문장 " + no + "의 kind가 올바르지 않음");
        }
        if ("NOT_CODE".equals(kind)) {
            return new Sentence(no, claim, CoverLetterLabel.NOT_CODE, List.of(), List.of(), null);
        }
        List<InterviewEvidence> evidence =
                InterviewResponseParser.evidence(item.get("evidence"), input, false);
        CoverLetterLabel label = label(upper(item.get("support")), evidence);
        if (label == CoverLetterLabel.NOT_FOUND) {
            evidence = List.of();
        }
        List<Long> conceptIds =
                InterviewResponseParser.conceptIds(item.get("conceptIds"), input.conceptIds());
        boolean firstPerson = item.path("firstPerson").asBoolean(false);
        return new Sentence(
                no,
                claim,
                label,
                evidence,
                conceptIds,
                warning(label, firstPerson, evidence, owned));
    }

    private static CoverLetterLabel label(String support, List<InterviewEvidence> evidence) {
        if (evidence.isEmpty()) {
            return CoverLetterLabel.NOT_FOUND;
        }
        if ("FULL".equals(support)) {
            return CoverLetterLabel.CONFIRMED;
        }
        if ("PARTIAL".equals(support)) {
            return CoverLetterLabel.PARTIAL;
        }
        return CoverLetterLabel.NOT_FOUND;
    }

    /** 담당이 유효하고, 확인된 '내가 했다' 문장인데 근거가 모두 담당 밖이면 경고 (L3, AC14). */
    private static Warning warning(
            CoverLetterLabel label,
            boolean firstPerson,
            List<InterviewEvidence> evidence,
            List<String> owned) {
        if (owned.isEmpty()
                || !firstPerson
                || evidence.isEmpty()
                || (label != CoverLetterLabel.CONFIRMED && label != CoverLetterLabel.PARTIAL)) {
            return null;
        }
        if (evidence.stream().anyMatch(e -> OwnershipPaths.covers(owned, e.path()))) {
            return null;
        }
        Set<String> paths = new LinkedHashSet<>();
        evidence.forEach(e -> paths.add(e.path()));
        return new Warning(Warning.OUTSIDE_OWNERSHIP, List.copyOf(paths));
    }

    /** 범위 밖 문장 번호·빈 질문은 버리고 최대 5개 (AC12·AC13). */
    private static List<Question> questions(JsonNode node, int sentenceCount) {
        List<Question> result = new ArrayList<>();
        if (!node.isArray()) {
            return result;
        }
        for (JsonNode item : node) {
            if (!item.isObject()) {
                continue;
            }
            JsonNode no = item.get("sentenceNo");
            String question = InterviewResponseParser.string(item.get("question"));
            if (no == null
                    || !no.isIntegralNumber()
                    || !no.canConvertToInt()
                    || no.asInt() < 1
                    || no.asInt() > sentenceCount
                    || question == null) {
                continue;
            }
            String intent = InterviewResponseParser.string(item.get("intent"));
            result.add(
                    new Question(
                            no.asInt(),
                            LlmJsonCall.cut(question, MAX_QUESTION_CHARS),
                            intent == null ? null : LlmJsonCall.cut(intent, MAX_INTENT_CHARS)));
            if (result.size() == MAX_QUESTIONS) {
                break;
            }
        }
        return List.copyOf(result);
    }

    /** 유효 근거가 있는 것만 최대 3개 (L4, AC15). 0개여도 된다. */
    private static List<Strength> strengths(JsonNode node, InterviewPrompts.Input input) {
        List<Strength> result = new ArrayList<>();
        if (!node.isArray()) {
            return result;
        }
        for (JsonNode item : node) {
            if (!item.isObject()) {
                continue;
            }
            String title = InterviewResponseParser.string(item.get("title"));
            String detail = InterviewResponseParser.string(item.get("detail"));
            List<InterviewEvidence> evidence =
                    InterviewResponseParser.evidence(item.get("evidence"), input, false);
            if (title == null || detail == null || evidence.isEmpty()) {
                continue;
            }
            result.add(
                    new Strength(
                            LlmJsonCall.cut(title, MAX_TITLE_CHARS),
                            LlmJsonCall.cut(detail, MAX_DETAIL_CHARS),
                            evidence,
                            InterviewResponseParser.conceptIds(
                                    item.get("conceptIds"), input.conceptIds())));
            if (result.size() == MAX_STRENGTHS) {
                break;
            }
        }
        return List.copyOf(result);
    }

    /**
     * MATERIAL 응답 (L7, AC30). 소재는 유효 근거가 있는 것만 최대 5개이고 2개 미만이면 형식 오류다. 빈칸 질문·STAR는 남은 소재 번호를 가리키는
     * 것만 남기고, 빈칸 질문이 3개 미만이면 형식 오류다 (spec 3~5개, 12-07 사용자 결정: 엄격하게). STAR의 행동·결과는 받지 않는다 (대필 없음).
     */
    public static CoverLetterResult parseMaterial(JsonNode root, InterviewPrompts.Input input) {
        if (root == null || !root.isObject() || !root.path("materials").isArray()) {
            throw new InvalidResponseException("materials 배열이 없음");
        }
        List<Material> materials = new ArrayList<>();
        Set<Integer> nos = new HashSet<>();
        for (JsonNode item : root.path("materials")) {
            if (materials.size() == MAX_MATERIALS) {
                break;
            }
            if (!item.isObject()) {
                continue;
            }
            JsonNode no = item.get("no");
            String title = InterviewResponseParser.string(item.get("title"));
            String detail = InterviewResponseParser.string(item.get("detail"));
            List<InterviewEvidence> evidence =
                    InterviewResponseParser.evidence(item.get("evidence"), input, false);
            if (no == null
                    || !no.isIntegralNumber()
                    || !no.canConvertToInt()
                    || no.asInt() < 1
                    || title == null
                    || detail == null
                    || evidence.isEmpty()
                    || !nos.add(no.asInt())) {
                continue;
            }
            materials.add(
                    new Material(
                            no.asInt(),
                            LlmJsonCall.cut(title, MAX_TITLE_CHARS),
                            LlmJsonCall.cut(detail, MAX_DETAIL_CHARS),
                            evidence,
                            InterviewResponseParser.conceptIds(
                                    item.get("conceptIds"), input.conceptIds())));
        }
        if (materials.size() < MIN_MATERIALS) {
            throw new InvalidResponseException(
                    "유효한 소재 " + materials.size() + "개 (최소 " + MIN_MATERIALS + "개)");
        }
        List<Blank> blanks = new ArrayList<>();
        for (JsonNode item : root.path("blanks")) {
            if (blanks.size() == MAX_BLANKS) {
                break;
            }
            Integer no = materialNo(item, nos);
            String question = InterviewResponseParser.string(item.path("question"));
            if (no != null && question != null) {
                blanks.add(new Blank(no, LlmJsonCall.cut(question, MAX_QUESTION_CHARS)));
            }
        }
        if (blanks.size() < MIN_BLANKS) {
            throw new InvalidResponseException(
                    "유효한 빈칸 질문 " + blanks.size() + "개 (최소 " + MIN_BLANKS + "개)");
        }
        List<Star> star = new ArrayList<>();
        Set<Integer> starred = new HashSet<>();
        for (JsonNode item : root.path("star")) {
            Integer no = materialNo(item, nos);
            String situation = InterviewResponseParser.string(item.path("situation"));
            String task = InterviewResponseParser.string(item.path("task"));
            if (no != null && situation != null && task != null && starred.add(no)) {
                star.add(
                        new Star(
                                no,
                                LlmJsonCall.cut(situation, MAX_DETAIL_CHARS),
                                LlmJsonCall.cut(task, MAX_DETAIL_CHARS)));
            }
        }
        return CoverLetterResult.material(materials, blanks, star);
    }

    private static Integer materialNo(JsonNode item, Set<Integer> nos) {
        if (item == null || !item.isObject()) {
            return null;
        }
        JsonNode no = item.get("materialNo");
        if (no == null || !no.isIntegralNumber() || !no.canConvertToInt()) {
            return null;
        }
        return nos.contains(no.asInt()) ? no.asInt() : null;
    }

    private static String upper(JsonNode node) {
        String value = InterviewResponseParser.string(node);
        return value == null ? null : value.toUpperCase(Locale.ROOT);
    }
}
