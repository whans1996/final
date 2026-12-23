package com.vibenote.prompteval;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * 지표 E 퀴즈 품질 (E-1 AC8). 기계 검사(보기 4개 서로 다름 — O/X는 "맞다"·"아니다" 2개, {@code answerIndex}가 보기 범위 안, 해설에
 * 선지 번호·위치 언급 없음)를 모두 통과한 문항 비율과, 판정 LLM이 정답으로 볼 수 있는 보기를 모두 골랐을 때 정확히 하나이고 {@code answerIndex}와 같은
 * 문항 비율(정답 유일률)을 낸다. 보기를 섞어 보여 주므로(F-14) 해설이 위치를 말하면 틀린 설명이 된다.
 */
final class QuizCheck {

    private static final ObjectMapper JSON = JsonMapper.builder().build();

    /**
     * 해설의 선지 번호·위치 언급 ("2번", "첫 번째 보기", "A)", "위의 보기", "보기 3", "②", "마지막 보기"). 횟수("1번만 실행", "3번씩")와
     * 코드 인자({@code max(a, b)})는 빼고, 영문자 보기 표기는 줄 시작이나 공백 뒤의 대문자만 본다 (#219). 횟수 뒤 동사는 어미까지 맞춰야 뺀다:
     * "2번 생성자 주입", "3번 읽기 전용"처럼 동사로 시작하는 명사 보기 이름은 위치 언급이다.
     */
    static final Pattern POSITION =
            Pattern.compile(
                    "(?<![0-9])[1-4]\\s*번(?!\\s*(?:씩|마다|이상|이하|정도|더)"
                            + "|\\s*(?:만|까지)?\\s*(?:"
                            + "(?:호출|실행|반복|수행|시도|사용|요청|조회|접근|발생|계산|출력|생성|변경|렌더링?)"
                            + "(?:하|되|됩|된|됐|돼|해|했|할|함|합)"
                            + "|읽(?:어|으|었|는|힌|히)|쓰(?:면|고|여|였|이|인|는)|부르(?:면|고|는)|불러"
                            + "|만들(?:어|면|고|었)|만듭|바뀌|일어나|일어난))"
                            + "|(첫|두|세|네)\\s*번?\\s*째"
                            + "|(?<![^\\s])[A-D]\\)"
                            + "|위의?\\s*(보기|선지|선택지)"
                            + "|(보기|선지|선택지)\\s*[1-4A-D①-④]"
                            + "|[①②③④]"
                            + "|(마지막|맨\\s*(위|아래))\\s*(보기|선지|선택지)");

    private QuizCheck() {}

    static boolean mentionsPosition(String text) {
        return text != null && POSITION.matcher(text).find();
    }

    /** O/X 문항(WP-7b)의 보기. 퀴즈 프롬프트가 이 두 개를 그대로 쓰게 한다. */
    private static final List<String> OX_CHOICES = List.of("맞다", "아니다");

    static boolean mechanical(JsonNode question) {
        JsonNode choices = question.path("choices");
        boolean ox = "OX".equals(question.path("type").asString(""));
        if (!choices.isArray() || choices.size() != (ox ? OX_CHOICES.size() : 4)) {
            return false;
        }
        if (ox) {
            for (int i = 0; i < OX_CHOICES.size(); i++) {
                if (!OX_CHOICES.get(i).equals(choices.get(i).asString("").strip())) {
                    return false;
                }
            }
        }
        Set<String> distinct = new HashSet<>();
        for (JsonNode choice : choices) {
            String text = choice.asString("").strip();
            if (text.isEmpty() || !distinct.add(text)) {
                return false;
            }
        }
        JsonNode answer = question.path("answerIndex");
        return answer.isInt()
                && answer.asInt() >= 0
                && answer.asInt() < choices.size()
                && !mentionsPosition(question.path("explanation").asString(null));
    }

    /**
     * @param judge empty면 정답 유일률은 {@value EvalGrader#JUDGE_SKIPPED} (AC9)
     * @param details 정답 판정 실패(수준과 문항 번호, 응답 앞부분 또는 오류)를 {@code quizFailures}에 남긴다 (콘솔에는 쓰지 않는다,
     *     #312)
     */
    static Map<String, Object> grade(
            JsonNode report, Optional<LlmClient> judge, Map<String, Object> details) {
        List<JsonNode> questions = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        for (Map.Entry<String, JsonNode> level : report.path("results").properties()) {
            int no = 0;
            for (JsonNode q : level.getValue().path("quiz")) {
                questions.add(q);
                keys.add(level.getKey() + " " + ++no);
            }
        }
        int passed = (int) questions.stream().filter(QuizCheck::mechanical).count();

        Map<String, Object> e = new LinkedHashMap<>();
        e.put("mechanical", EvalGrader.ratio(passed, questions.size()));
        e.put("longestCorrect", longestCorrect(questions));
        if (judge.isEmpty()) {
            e.put("uniqueAnswer", EvalGrader.JUDGE_SKIPPED);
            e.put("answerIssues", EvalGrader.JUDGE_SKIPPED);
        } else {
            String template = EvalGrader.resource("judge/answer.md");
            int judged = 0;
            int unique = 0;
            int excluded = 0;
            List<Map<String, String>> failures = new ArrayList<>();
            // E-3 AC6: 정답 유일 실패 유형 (정답으로 볼 보기 없음·여럿·하나지만 answerIndex와 다름)
            Map<String, Integer> issues = new LinkedHashMap<>();
            List.of("none", "multiple", "mismatch").forEach(issue -> issues.put(issue, 0));
            List<Map<String, Object>> nonUnique = new ArrayList<>();
            for (int i = 0; i < questions.size(); i++) {
                JsonNode q = questions.get(i);
                List<Integer> correct =
                        ask(
                                judge.get(),
                                prompt(template, q),
                                q.path("choices").size(),
                                keys.get(i),
                                failures);
                if (correct == null) {
                    excluded++;
                    continue;
                }
                judged++;
                int answerIndex = q.path("answerIndex").asInt(-1);
                if (correct.size() == 1 && correct.get(0) == answerIndex) {
                    unique++;
                    continue;
                }
                String issue =
                        correct.isEmpty() ? "none" : correct.size() > 1 ? "multiple" : "mismatch";
                issues.merge(issue, 1, Integer::sum);
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("key", keys.get(i));
                row.put("correct", correct);
                row.put("answerIndex", answerIndex);
                nonUnique.add(row);
            }
            details.put("quizFailures", failures);
            details.put("quizNonUnique", nonUnique);
            e.put("uniqueAnswer", EvalGrader.ratio(unique, judged));
            e.put("excluded", excluded);
            e.put("answerIssues", issues);
        }
        e.put("questions", questions.size());
        return e;
    }

    /**
     * 정답이 유일하게 가장 긴 보기인 MCQ·CODE_BLANK 문항 비율 (UC-2 Q12·AC6). 같은 길이의 오답이 있으면 세지 않는다. 해당 문항이 없으면
     * null. 길이는 글자 수(코드 포인트)다.
     */
    static Double longestCorrect(List<JsonNode> questions) {
        int counted = 0;
        int longest = 0;
        for (JsonNode q : questions) {
            if ("OX".equals(q.path("type").asString(""))) {
                continue;
            }
            JsonNode choices = q.path("choices");
            int answer = q.path("answerIndex").asInt(-1);
            if (!choices.isArray() || answer < 0 || answer >= choices.size()) {
                continue;
            }
            counted++;
            int correct = length(choices.get(answer).asString(""));
            boolean strictlyLongest = true;
            for (int i = 0; i < choices.size(); i++) {
                if (i != answer && length(choices.get(i).asString("")) >= correct) {
                    strictlyLongest = false;
                    break;
                }
            }
            if (strictlyLongest) {
                longest++;
            }
        }
        return EvalGrader.ratio(longest, counted);
    }

    private static int length(String text) {
        return text.codePointCount(0, text.length());
    }

    private static String prompt(String template, JsonNode q) {
        StringBuilder choices = new StringBuilder();
        int i = 0;
        for (JsonNode choice : q.path("choices")) {
            choices.append(i++).append(") ").append(choice.asString("")).append('\n');
        }
        return template.replace("{{concept}}", q.path("conceptName").asString("(없음)"))
                .replace("{{question}}", q.path("question").asString(""))
                .replace("{{choices}}", choices.toString().strip())
                .replace("{{explanation}}", q.path("explanation").asString(""));
    }

    /** 형식이 틀리거나 호출이 실패하면 한 번 더 묻는다. 두 번 다 실패하면 null (그 문항을 빼고 센다). 실패마다 {@code failures}에 남긴다. */
    private static List<Integer> ask(
            LlmClient judge,
            String prompt,
            int choices,
            String key,
            List<Map<String, String>> failures) {
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                String content =
                        judge.complete(new LlmRequest(LlmStage.QUIZ, null, prompt)).content();
                List<Integer> correct = parse(content, choices);
                if (correct != null) {
                    return correct;
                }
                failures.add(RubricJudge.failure(key, content, null));
            } catch (RuntimeException e) {
                failures.add(RubricJudge.failure(key, null, e.getMessage()));
            }
        }
        return null;
    }

    /** {@code {"correct":[0]}}: 0~(보기 수-1)의 서로 다른 정수 목록. 아니면 null. */
    private static List<Integer> parse(String content, int choices) {
        JsonNode root;
        try {
            root = JSON.readTree(LevelJudge.stripFence(content));
        } catch (JacksonException e) {
            return null;
        }
        JsonNode list = root.path("correct");
        if (!list.isArray()) {
            return null;
        }
        List<Integer> correct = new ArrayList<>();
        for (JsonNode n : list) {
            if (!n.isInt()
                    || n.asInt() < 0
                    || n.asInt() >= choices
                    || correct.contains(n.asInt())) {
                return null;
            }
            correct.add(n.asInt());
        }
        return correct;
    }
}
