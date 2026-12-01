package com.vibenote.prompteval;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 채점기 테스트의 가짜 판정 LLM (E-2). 판정 프롬프트 첫 줄로 종류를 알아내 형식에 맞는 답을 준다. 합성 보고서의 v2 출력에는 "설명:", v1(기준선) 출력에는
 * "요약:"이 들어 있어 쌍 비교 답을 정할 수 있다.
 */
final class FakeJudge {

    static final String LEVEL = "너는 코드 설명의 대상 수준";
    static final String ANSWER = "너는 객관식 퀴즈 문항";
    static final String FORBIDDEN = "너는 코드 설명이 금지";
    static final String RUBRIC_LEVEL = "너는 코드 설명이 의도한 수준";
    static final String RUBRIC_QUIZ = "너는 개발자 학습용 객관식 퀴즈";
    static final String PAIRWISE = "너는 같은 코드에 대한 설명 두 개";

    /** 기준표 점수: 입문 5, 주니어 4, 시니어 3. */
    static final Map<String, Integer> LEVEL_SCORES =
            Map.of("beginner", 5, "junior", 4, "senior", 3);

    private static final Pattern RUBRIC_ITEM = Pattern.compile("^### (\\w+)$", Pattern.MULTILINE);
    private static final Pattern QUIZ_ITEM = Pattern.compile("^문항 (\\d+)$", Pattern.MULTILINE);

    /** 쌍 비교 항목 하나: id(수준)와 A·B 텍스트. */
    record Pair(String id, String a, String b) {
        boolean aIsV2() {
            return a.contains("설명:");
        }

        /** v2를 고르는 답. */
        String v2() {
            return aIsV2() ? "A" : "B";
        }

        String v1() {
            return aIsV2() ? "B" : "A";
        }
    }

    private FakeJudge() {}

    /** 모든 판정에 형식에 맞게 답한다 (쌍 비교는 늘 v2). */
    static LlmClient client(List<String> prompts) {
        return client(prompts, pairs -> pairs.stream().map(Pair::v2).toList());
    }

    /**
     * @param pairwise 쌍 비교 항목 → 항목마다 winner(A·B·tie)
     */
    static LlmClient client(List<String> prompts, Function<List<Pair>, List<String>> pairwise) {
        return request -> {
            prompts.add(request.prompt());
            return new LlmResponse(answer(request.prompt(), pairwise), "gemini-test", 1, 1);
        };
    }

    static String answer(String prompt, Function<List<Pair>, List<String>> pairwise) {
        String p = prompt.replace("\r", "");
        if (p.startsWith(LEVEL)) {
            return LevelJudgeTest.correctAnswer(p);
        }
        if (p.startsWith(ANSWER)) {
            return "{\"correct\":[1]}";
        }
        if (p.startsWith(RUBRIC_LEVEL)) {
            List<String> items = new ArrayList<>();
            Matcher m = RUBRIC_ITEM.matcher(p);
            while (m.find()) {
                items.add(
                        "{\"id\":\""
                                + m.group(1)
                                + "\",\"score\":"
                                + LEVEL_SCORES.get(m.group(1))
                                + "}");
            }
            return "{\"items\":[" + String.join(",", items) + "]}";
        }
        if (p.startsWith(RUBRIC_QUIZ)) {
            List<String> items = new ArrayList<>();
            Matcher m = QUIZ_ITEM.matcher(p);
            while (m.find()) {
                items.add(
                        "{\"no\":"
                                + m.group(1)
                                + ",\"grounding\":4,\"distractors\":3,\"explanation\":5}");
            }
            return "{\"items\":[" + String.join(",", items) + "]}";
        }
        if (p.startsWith(PAIRWISE)) {
            List<Pair> pairs = pairs(p);
            List<String> winners = pairwise.apply(pairs);
            List<String> items = new ArrayList<>();
            for (int i = 0; i < pairs.size(); i++) {
                items.add(
                        "{\"id\":\""
                                + pairs.get(i).id()
                                + "\",\"winner\":\""
                                + winners.get(i)
                                + "\"}");
            }
            return "{\"pairs\":[" + String.join(",", items) + "]}";
        }
        // 금지 사실: 주장한 문장 없음
        return "{\"made\":[]}";
    }

    /** 쌍 비교 프롬프트의 항목들 ({@code ### id} 다음 {@code A:}·{@code B:} 텍스트). */
    static List<Pair> pairs(String prompt) {
        String p = prompt.replace("\r", "");
        String body = p.substring(0, p.lastIndexOf("\n\n출력 형식"));
        List<Pair> pairs = new ArrayList<>();
        String[] blocks = body.split("\n### ");
        for (int i = 1; i < blocks.length; i++) {
            String block = blocks[i];
            String id = block.substring(0, block.indexOf('\n'));
            int a = block.indexOf("\nA:\n");
            int b = block.indexOf("\nB:\n");
            pairs.add(
                    new Pair(
                            id, block.substring(a + 4, b).strip(), block.substring(b + 4).strip()));
        }
        return pairs;
    }
}
