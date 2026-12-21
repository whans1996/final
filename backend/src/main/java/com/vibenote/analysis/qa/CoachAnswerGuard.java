package com.vibenote.analysis.qa;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 배우기 방 응답 검사 (FR-1c AC34, 규칙 기반·LLM 없음): 코치 답(답·힌트·되묻기)이 풀고 있는 문항의 정답 보기 문장이나 해설과 공백·문장부호를 뺀
 * {@value #OVERLAP}자 이상 이어서 겹치면 정답을 흘린 것으로 본다.
 */
final class CoachAnswerGuard {

    static final int OVERLAP = 15;

    /** 두 번 다 걸렸을 때 내보내는 고정 문구. */
    static final String HINT_ONLY =
            "힌트만 드릴게요. 문항이 가리키는 코드 줄을 다시 읽고, 그 줄이 왜 그렇게 동작하는지 내 말로 먼저 설명해 보세요.";

    private static final Pattern NOISE = Pattern.compile("[\\s\\p{Punct}·…“”‘’「」]");

    private CoachAnswerGuard() {}

    static boolean leaks(String text, QaQuiz quiz) {
        if (quiz == null || text == null) return false;
        String answer = norm(text);
        List<String> secrets = new ArrayList<>();
        secrets.add(norm(quiz.answerText()));
        secrets.add(norm(quiz.explanation()));
        for (String secret : secrets) {
            if (secret.length() < OVERLAP) continue;
            for (int i = 0; i + OVERLAP <= secret.length(); i++) {
                if (answer.contains(secret.substring(i, i + OVERLAP))) return true;
            }
        }
        return false;
    }

    static String norm(String s) {
        return s == null ? "" : NOISE.matcher(s).replaceAll("");
    }
}
