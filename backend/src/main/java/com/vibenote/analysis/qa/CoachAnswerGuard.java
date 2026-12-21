package com.vibenote.analysis.qa;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 배우기 방 응답 검사 (FR-1c AC34, 규칙 기반·LLM 없음): 코치 답(답·힌트·되묻기)이 풀고 있는 문항의 정답 보기 문장이나 해설과 공백·문장부호를 뺀
 * {@value #OVERLAP}자 이상 이어서 겹치면 정답을 흘린 것으로 본다. 리뷰 보강: {@value #OVERLAP}자보다 짧은 정답 보기({@code
 * REQUIRES_NEW} 같은 코드 퀴즈 보기)는 {@value #SHORT_MIN}자 이상이면 통째로 들어 있을 때, 그리고 정답 번호를 "2번"·"보기 2"·"정답은
 * 2"처럼 말할 때도 흘린 것으로 본다.
 */
final class CoachAnswerGuard {

    static final int OVERLAP = 15;

    /** 짧은 정답 보기를 통째로 보는 최소 길이 (그보다 짧으면 흔한 낱말과 겹쳐 오탐이 많다). */
    static final int SHORT_MIN = 4;

    /** 두 번 다 걸렸을 때 내보내는 고정 문구. */
    static final String HINT_ONLY =
            "힌트만 드릴게요. 문항이 가리키는 코드 줄을 다시 읽고, 그 줄이 왜 그렇게 동작하는지 내 말로 먼저 설명해 보세요.";

    private static final Pattern NOISE = Pattern.compile("[\\s\\p{Punct}·…“”‘’「」]");

    private CoachAnswerGuard() {}

    static boolean leaks(String text, QaQuiz quiz) {
        if (quiz == null || text == null) return false;
        String answer = norm(text);
        if (saysNumber(text, quiz.answerIndex())) return true;
        String choice = norm(quiz.answerText());
        if (choice.length() >= SHORT_MIN
                && choice.length() < OVERLAP
                && answer.toLowerCase(Locale.ROOT).contains(choice.toLowerCase(Locale.ROOT))) {
            return true;
        }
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

    /** 정답 번호(1부터)를 "n번"("n번째"는 줄 안내라 제외)·"보기 n"·"정답은 n"으로 말하는지. */
    private static boolean saysNumber(String text, Integer answerIndex) {
        if (answerIndex == null || answerIndex < 0) return false;
        int n = answerIndex + 1;
        Pattern number =
                Pattern.compile(
                        "(?<!\\d)"
                                + n
                                + "\\s*번(?!째)|보기\\s*"
                                + n
                                + "(?!\\d)|정답(?:은|이)?\\s*"
                                + n
                                + "(?!\\d)");
        return number.matcher(text).find();
    }

    static String norm(String s) {
        return s == null ? "" : NOISE.matcher(s).replaceAll("");
    }
}
