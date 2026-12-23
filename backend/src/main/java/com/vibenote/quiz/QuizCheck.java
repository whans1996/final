package com.vibenote.quiz;

import static com.vibenote.analysis.explain.ExplainPrompts.escapeDelimiters;

import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.quiz.domain.QuestionType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/** 퀴즈 정답 유일 2차 점검(QUIZ_CHECK)의 입력 조각과 응답 해석 (F-27b AC8, spec 6.4절). 판정 결과는 저장하지 않는다. */
public final class QuizCheck {

    /** 판정. {@code UNIQUE}만 남긴다. */
    public enum Verdict {
        /** 표시된 정답만 코드로 맞다. */
        UNIQUE,
        /** 코드로 맞는 보기가 둘 이상이다. */
        AMBIGUOUS,
        /** 표시된 정답이 코드로 틀리다. */
        WRONG
    }

    private QuizCheck() {}

    /**
     * 문항 목록 조각. 번호는 1부터(목록 순서), 보기는 {@code 1)~4)}, 표시된 정답은 1~4로 적는다.
     *
     * @param questions 검증·셔플을 마친 문항 (저장 순서)
     */
    public static String questions(List<GeneratedQuestion> questions) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < questions.size(); i++) {
            GeneratedQuestion q = questions.get(i);
            if (!out.isEmpty()) {
                out.append("\n\n");
            }
            out.append("<<<QUESTION no=").append(i + 1).append(">>>\n");
            StringBuilder body = new StringBuilder("질문: ").append(q.question()).append('\n');
            // #464 AC4: O/X는 보기가 2개라 프롬프트의 O/X 판정 규칙을 쓰도록 유형을 알린다
            if (q.type() == QuestionType.OX) {
                body.append("유형: OX (보기 2개)\n");
            }
            // WP-7 AC18: 코드 빈칸은 코드 없이는 정답 유일을 판정할 수 없다 (Codex P2)
            if (q.code() != null) {
                body.append("코드:\n").append(q.code()).append('\n');
            }
            for (int c = 0; c < q.choices().size(); c++) {
                body.append(c + 1).append(") ").append(q.choices().get(c)).append('\n');
            }
            body.append("표시된 정답: ").append(q.answerIndex() + 1).append('\n');
            // UC-2 Q10: 해설이 코드와 맞는지도 보도록 해설과 근거 인용을 넘긴다
            body.append("해설: ").append(q.explanation()).append('\n');
            if (q.evidence() != null) {
                body.append("근거: ")
                        .append(q.evidence().path())
                        .append(" — ")
                        .append(q.evidence().quote().replaceAll("\\R", " / "))
                        .append('\n');
            }
            out.append(escapeDelimiters(body.toString())).append("<<<END QUESTION>>>");
        }
        return out.toString();
    }

    /**
     * 응답에서 뺄 문항 번호(1부터)를 고른다. 범위 밖 번호의 판정은 무시한다. 두 번 이상 나온 번호와 판정이 없는 번호는 정답이 하나인지 확인하지 못한 것이라 뺀다
     * (#464 AC3, fail-closed).
     *
     * @param count 점검에 넣은 문항 수
     * @return {@code UNIQUE}가 아닌 판정을 받은 번호 → 판정 이유 (로그용)
     * @throws InvalidResponseException {@code checks}가 배열이 아니거나 항목의 {@code no}·{@code verdict} 형식이
     *     틀림
     */
    public static Map<Integer, String> rejected(JsonNode root, int count) {
        JsonNode checks = root.get("checks");
        if (!root.isObject() || checks == null || !checks.isArray()) {
            throw new InvalidResponseException("checks가 배열이 아님");
        }
        Map<Integer, String> verdicts = new HashMap<>();
        Set<Integer> duplicated = new HashSet<>();
        for (JsonNode item : checks) {
            JsonNode no = item.get("no");
            JsonNode verdict = item.get("verdict");
            if (!item.isObject() || no == null || !no.isIntegralNumber()) {
                throw new InvalidResponseException("checks[].no가 정수가 아님");
            }
            Verdict v = verdict(verdict);
            int n = no.asInt();
            if (n < 1 || n > count) {
                continue;
            }
            JsonNode reason = item.get("reason");
            String line = v + (reason != null && reason.isString() ? " " + reason.asString() : "");
            if (verdicts.putIfAbsent(n, line) != null) {
                duplicated.add(n);
            }
        }
        // 범위 안 판정이 하나도 없으면 점검이 문항을 보지 못한 것이다. 모든 문항을 빼지 않고 형식 오류로 다뤄 재시도·실패(문항 유지) 경로를 탄다
        // (#464 AC3 리뷰)
        if (count > 0 && verdicts.isEmpty()) {
            throw new InvalidResponseException("checks에 문항 판정이 없음");
        }
        Map<Integer, String> rejected = new HashMap<>();
        for (int n = 1; n <= count; n++) {
            String line = verdicts.get(n);
            if (line == null) {
                rejected.put(n, "MISSING 판정 없음");
            } else if (duplicated.contains(n)) {
                rejected.put(n, "DUPLICATE 판정이 둘 이상");
            } else if (!line.startsWith(Verdict.UNIQUE.name())) {
                rejected.put(n, line);
            }
        }
        return rejected;
    }

    private static Verdict verdict(JsonNode node) {
        if (node == null || !node.isString()) {
            throw new InvalidResponseException("checks[].verdict가 문자열이 아님");
        }
        try {
            return Verdict.valueOf(node.asString());
        } catch (IllegalArgumentException e) {
            throw new InvalidResponseException("checks[].verdict가 UNIQUE·AMBIGUOUS·WRONG이 아님");
        }
    }

    /** 뺄 번호를 뺀 문항 (순서 유지). */
    static List<GeneratedQuestion> keep(List<GeneratedQuestion> questions, Set<Integer> rejected) {
        List<GeneratedQuestion> kept = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            if (!rejected.contains(i + 1)) {
                kept.add(questions.get(i));
            }
        }
        return kept;
    }
}
