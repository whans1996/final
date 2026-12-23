package com.vibenote.quiz;

import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.quiz.domain.QuestionType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;

/**
 * QUIZ 응답(6.3절)을 검증하고 저장할 문항으로 정리한다 (F-14 AC3·AC4). 형식이 틀리면({@code questions}가 배열이 아니거나 유효 문항이 최소
 * 개수 미만) {@link InvalidResponseException}을 던져 재시도하게 하고, 문항 단위의 오류는 그 문항만 버린다. 순수 함수다.
 */
public final class QuizResponseParser {

    static final int MAX_QUESTION = 1000;
    static final int MAX_CHOICE = 300;
    static final int MAX_EXPLANATION = 1000;
    static final int CHOICES = 4;

    /** OX 문항 선지 (WP-7 AC18). 섞지 않는다. */
    static final List<String> OX_CHOICES = List.of("맞다", "아니다");

    static final String BLANK = "____";
    static final int MAX_CODE_LINES = 30;
    static final int MAX_CODE = 3000;

    /**
     * 정답 길이가 가장 긴 오답의 1.3배(13/10)를 넘으면 긴 정답으로 센다 (UC-2 Q12 → AU-1 AC3 버리지 않음). 소수 오차가 없게 정수로 비교한다.
     */
    static final int MAX_CORRECT_TENTHS = 13;

    private QuizResponseParser() {}

    /**
     * 근거 인용을 검사하지 않는다 (UC-2 전 형식 응답을 쓰는 단위 테스트용). 서비스 경로는 {@link #parse(JsonNode, Set, Map, long,
     * int, int)}를 쓴다.
     */
    static List<GeneratedQuestion> parse(
            JsonNode root, Set<Long> conceptIds, long analysisId, int min, int max) {
        return parse(root, conceptIds, null, analysisId, min, max);
    }

    /**
     * @param conceptIds 이번 개념 목록에 넣은 카드 id. 밖의 {@code conceptId}는 null로 바꾼다
     * @param sources 코드 구획의 파일 번호 → 모델이 본 원문 ({@link QuizPrompts.Input#sources()}). 근거 인용이 이 원문에
     *     없으면 그 문항을 버린다 (UC-2 Q9). null이면 근거를 검사하지 않는다
     * @param analysisId 선택지 셔플 seed ({@code analysisId * 31 + k})
     * @param min 유효 문항이 이보다 적으면 형식 오류
     * @param max 앞에서부터 이만큼만 쓴다
     */
    public static List<GeneratedQuestion> parse(
            JsonNode root,
            Set<Long> conceptIds,
            Map<Integer, QuizEvidence.Source> sources,
            long analysisId,
            int min,
            int max) {
        Parsed parsed = parseAll(root, conceptIds, sources, analysisId, max);
        if (parsed.questions().size() < min) {
            throw new InvalidResponseException(
                    "유효 문항 " + parsed.questions().size() + "개 (" + parsed.summary() + ")");
        }
        return parsed.questions();
    }

    /** 문항을 버린 이유 (AU-1 AC1). */
    public enum Drop {
        /** 객체가 아니거나 질문·해설·정답 번호가 없거나 길이를 넘음 */
        FORMAT,
        /** 모르는 유형, OX 정답 번호, CODE_BLANK 코드 */
        TYPE,
        /** 선택지가 4개가 아니거나 비었거나 겹치거나 정답 번호가 밖 */
        CHOICES,
        /** 근거 인용이 없거나 원문에 없음 */
        EVIDENCE,
        /** 같은 근거 파일 상한을 넘음 */
        PER_FILE,
        /** 정답이 코드 이름 하나뿐인 객관식 (이름 맞히기, AC11) */
        NAME_ONLY
    }

    /**
     * 파싱 결과 (AU-1 AC1·AC3).
     *
     * @param questions 규칙을 지킨 문항 (앞에서부터 max개까지)
     * @param dropped 버린 문항 수 (이유별, 0은 넣지 않음)
     * @param lengthWarnings 정답이 가장 긴 오답의 1.3배를 넘지만 남긴 문항 수
     * @param longestAnswers 정답이 홀로 가장 긴 보기인 객관식·빈칸 문항 수 (#559, 길이 요령으로 맞힐 수 있는 문항)
     */
    public record Parsed(
            List<GeneratedQuestion> questions,
            Map<Drop, Integer> dropped,
            int lengthWarnings,
            int longestAnswers) {

        /** 로그용 한 줄: {@code 남김 4, EVIDENCE=2 PER_FILE=1, 긴 정답 1}. */
        public String summary() {
            StringBuilder out = new StringBuilder("남김 ").append(questions.size());
            dropped.forEach((drop, n) -> out.append(", ").append(drop).append('=').append(n));
            if (lengthWarnings > 0) {
                out.append(", 긴 정답 ").append(lengthWarnings);
            }
            if (longestAnswers > 0) {
                out.append(", 가장 긴 보기가 정답 ").append(longestAnswers);
            }
            return out.toString();
        }
    }

    /**
     * 규칙을 지킨 문항을 모두 남기고 버린 이유를 센다 (AU-1 AC1). {@code questions}가 배열이 아닐 때만 형식 오류다 — 개수가 모자라도 던지지
     * 않는다 (모자란 수를 채우는 것은 {@link QuizGenerator}).
     */
    public static Parsed parseAll(
            JsonNode root,
            Set<Long> conceptIds,
            Map<Integer, QuizEvidence.Source> sources,
            long analysisId,
            int max) {
        JsonNode items = root.get("questions");
        if (!root.isObject() || items == null || !items.isArray()) {
            throw new InvalidResponseException("questions가 배열이 아님");
        }
        List<GeneratedQuestion> result = new ArrayList<>();
        Map<Drop, Integer> dropped = new EnumMap<>(Drop.class);
        int[] lengthWarnings = {0};
        int longestAnswers = 0;
        int perFileCap = perFileCap(sources, max);
        Map<String, Integer> perFile = new HashMap<>();
        for (JsonNode item : items) {
            if (result.size() >= max) {
                break;
            }
            Checked checked = question(item, conceptIds, sources, analysisId, result.size() + 1);
            if (checked.drop() != null) {
                dropped.merge(checked.drop(), 1, Integer::sum);
                continue;
            }
            GeneratedQuestion q = checked.question();
            // UC-3 Q3: 한 파일에 문항이 몰리지 않게 근거 파일당 상한
            if (q.evidence() != null
                    && perFile.merge(q.evidence().path(), 1, Integer::sum) > perFileCap) {
                dropped.merge(Drop.PER_FILE, 1, Integer::sum);
                continue;
            }
            if (checked.longAnswer()) {
                lengthWarnings[0]++;
            }
            if (longestOnly(q)) {
                longestAnswers++;
            }
            result.add(q);
        }
        return new Parsed(
                List.copyOf(result), Map.copyOf(dropped), lengthWarnings[0], longestAnswers);
    }

    /** 문항 하나의 검사 결과: 남길 문항 또는 버린 이유. */
    private record Checked(GeneratedQuestion question, Drop drop, boolean longAnswer) {
        static Checked drop(Drop drop) {
            return new Checked(null, drop, false);
        }
    }

    /**
     * 코드 이름 하나인지: 식별자(점·호출 괄호 포함) 꼴이고 낙타 표기·점·괄호·밑줄 중 하나가 있다 ({@code createArticle}, {@code
     * mapper.insert()}, {@code MAX_SIZE}). 한 글자 보기나 {@code Spring} 같은 낱말은 이름 맞히기로 보지 않는다 (AU-1
     * AC11).
     */
    static boolean nameOnly(String choice) {
        return IDENTIFIER.matcher(choice).matches()
                && (choice.contains(".")
                        || choice.endsWith("()")
                        || choice.contains("_")
                        || choice.substring(1).chars().anyMatch(Character::isUpperCase));
    }

    /** 식별자 꼴 (점으로 이은 이름, 끝 호출 괄호 허용). */
    private static final Pattern IDENTIFIER =
            Pattern.compile("^[A-Za-z_$][\\w$]*(\\.[A-Za-z_$][\\w$]*)*(\\(\\))?$");

    /** 근거 파일 하나에 둘 수 있는 문항 수 (UC-3 Q3). */
    static final int MAX_PER_FILE = 2;

    /**
     * 근거 파일당 문항 상한: 기본 {@value #MAX_PER_FILE}개. 코드에 넣은 파일이 적어 그대로면 최대 개수를 채울 수 없을 때는 {@code ⌈max /
     * 파일 수⌉}로 늘린다 (파일 1~4개짜리 저장소·문항 더 만들기에서 문항 수를 줄이지 않게).
     */
    static int perFileCap(Map<Integer, QuizEvidence.Source> sources, int max) {
        if (sources == null || sources.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        return Math.max(MAX_PER_FILE, (max + sources.size() - 1) / sources.size());
    }

    /** 규칙을 어기면 버린 이유. {@code k}는 저장될 문항 순번(1..n). */
    private static Checked question(
            JsonNode item,
            Set<Long> conceptIds,
            Map<Integer, QuizEvidence.Source> sources,
            long analysisId,
            int k) {
        if (!item.isObject()) {
            return Checked.drop(Drop.FORMAT);
        }
        QuestionType type = type(item.get("type"));
        if (type == null) {
            return Checked.drop(Drop.TYPE);
        }
        String question = text(item.get("question"), MAX_QUESTION);
        String explanation = text(item.get("explanation"), MAX_EXPLANATION);
        JsonNode answer = item.get("answerIndex");
        if (question == null
                || explanation == null
                || answer == null
                || !answer.isIntegralNumber()
                || !answer.canConvertToInt()) {
            return Checked.drop(Drop.FORMAT);
        }
        QuizEvidence evidence = null;
        if (sources != null) {
            evidence = QuizEvidence.check(item.get("evidence"), sources);
            if (evidence == null) {
                return Checked.drop(Drop.EVIDENCE);
            }
        }
        Long conceptId = conceptId(item.get("conceptId"), conceptIds);
        if (type == QuestionType.OX) {
            // 선지는 늘 ["맞다","아니다"]로 두고 섞지 않는다 (LLM이 쓴 선지 문구는 쓰지 않는다)
            int index = answer.asInt();
            return index == 0 || index == 1
                    ? new Checked(
                            new GeneratedQuestion(
                                    conceptId,
                                    question,
                                    OX_CHOICES,
                                    index,
                                    explanation,
                                    type,
                                    null,
                                    evidence),
                            null,
                            false)
                    : Checked.drop(Drop.TYPE);
        }
        String code = null;
        if (type == QuestionType.CODE_BLANK) {
            code = code(item.get("code"));
            if (code == null) {
                return Checked.drop(Drop.TYPE);
            }
        }
        List<String> choices = choices(item.get("choices"));
        if (choices == null || answer.asInt() < 0 || answer.asInt() >= CHOICES) {
            return Checked.drop(Drop.CHOICES);
        }
        String correct = choices.get(answer.asInt());
        // AU-1 AC11: 메서드·변수 이름 맞히기(암기) 객관식은 버린다. 빈칸 채우기는 코드 조각이 정답이라 그대로 둔다
        if (type == QuestionType.MCQ && nameOnly(correct)) {
            return Checked.drop(Drop.NAME_ONLY);
        }
        // AU-1 AC3: 정답이 눈에 띄게 길어도 버리지 않는다 (문항이 없는 것보다 낫다). 세기만 한다
        boolean longAnswer = !balanced(choices, answer.asInt());
        // LLM이 정답을 한 위치에 몰아 두는 경향을 없애고, 같은 입력이면 같은 결과가 나오게 한다
        Collections.shuffle(choices, new Random(analysisId * 31 + k));
        return new Checked(
                new GeneratedQuestion(
                        conceptId,
                        question,
                        List.copyOf(choices),
                        choices.indexOf(correct),
                        explanation,
                        type,
                        code,
                        evidence),
                null,
                longAnswer);
    }

    /** 정답이 다른 어느 보기보다 긴지 (같은 길이 오답이 있으면 아님). O/X는 세지 않는다. */
    static boolean longestOnly(GeneratedQuestion q) {
        if (q.type() == QuestionType.OX) {
            return false;
        }
        int answer = length(q.choices().get(q.answerIndex()));
        for (int i = 0; i < q.choices().size(); i++) {
            if (i != q.answerIndex() && length(q.choices().get(i)) >= answer) {
                return false;
            }
        }
        return true;
    }

    /** 정답 길이가 가장 긴 오답의 1.3배 이하인지 (UC-2 Q12, 글자 수). */
    private static boolean balanced(List<String> choices, int answer) {
        int longestWrong = 0;
        for (int i = 0; i < choices.size(); i++) {
            if (i != answer) {
                longestWrong = Math.max(longestWrong, length(choices.get(i)));
            }
        }
        return length(choices.get(answer)) * 10 <= longestWrong * MAX_CORRECT_TENTHS;
    }

    private static int length(String text) {
        return text.codePointCount(0, text.length());
    }

    /** 없거나 null이면 MCQ (옛 응답), 목록 밖이면 null (WP-7 AC18). */
    private static QuestionType type(JsonNode value) {
        if (value == null || value.isNull()) {
            return QuestionType.MCQ;
        }
        if (!value.isString()) {
            return null;
        }
        try {
            return QuestionType.valueOf(value.asString().strip());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** CODE_BLANK 코드: 빈칸 {@code ____}이 정확히 1번, 30줄 이하, 3,000자 이하. 아니면 null. */
    private static String code(JsonNode value) {
        if (value == null || !value.isString()) {
            return null;
        }
        String code = value.asString().strip();
        int first = code.indexOf(BLANK);
        if (code.isEmpty()
                || code.length() > MAX_CODE
                || first < 0
                || code.indexOf(BLANK, first + BLANK.length()) >= 0
                || code.lines().count() > MAX_CODE_LINES) {
            return null;
        }
        return code;
    }

    /** 문자열이면 앞뒤 공백을 뗀 값. 없거나, 비거나, {@code max}를 넘으면 null. */
    private static String text(JsonNode value, int max) {
        if (value == null || !value.isString()) {
            return null;
        }
        String text = value.asString().strip();
        return text.isEmpty() || text.length() > max ? null : text;
    }

    /** 정확히 4개, 각각 유효한 문자열이고 서로 다르면 변경 가능한 목록. 아니면 null. */
    private static List<String> choices(JsonNode node) {
        if (node == null || !node.isArray() || node.size() != CHOICES) {
            return null;
        }
        List<String> choices = new ArrayList<>(CHOICES);
        Set<String> seen = new HashSet<>();
        for (JsonNode c : node) {
            String text = text(c, MAX_CHOICE);
            if (text == null || !seen.add(text)) {
                return null;
            }
            choices.add(text);
        }
        return choices;
    }

    private static Long conceptId(JsonNode value, Set<Long> conceptIds) {
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()) {
            return null;
        }
        long id = value.asLong();
        return conceptIds.contains(id) ? id : null;
    }
}
