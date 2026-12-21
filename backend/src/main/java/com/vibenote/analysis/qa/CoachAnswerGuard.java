package com.vibenote.analysis.qa;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 배우기 방 응답 검사 (FR-1c AC34, 규칙 기반·LLM 없음): 코치 답(답·힌트·되묻기)이 풀고 있는 문항의 정답 보기 문장이나 해설과 공백·문장부호를 뺀
 * {@value #OVERLAP}자 이상 이어서 겹치면 정답을 흘린 것으로 본다. 리뷰 보강: {@value #OVERLAP}자보다 짧은 정답 보기({@code
 * REQUIRES_NEW} 같은 코드 퀴즈 보기)는 {@value #SHORT_MIN}자 이상이면 통째로 들어 있을 때, 그리고 정답 번호를 "2번"·"보기 2"·"정답은
 * 2"처럼 말할 때도 흘린 것으로 본다. "2번 줄"·"2번 단계" 같은 코드 위치 안내는 보기 번호가 아니라서 통과시킨다.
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

    /** 코드 위치를 가리키는 말 ("3번 줄"·"3번 단계"). 보기 번호가 아니라 힌트가 가리키는 곳이다. */
    private static final String PLACE = "(?:줄|라인|행|단계|스텝|line|step)";

    /** 번호 뒤가 위치 안내인지: "번째", "번 줄", "번~5번 줄"·"번부터 5번 줄"(범위의 앞 번호). */
    private static final String PLACE_AFTER =
            "(?:째|\\s*(?:(?:에서|부터|[~\\-–])\\s*\\d+\\s*번?\\s*)?" + PLACE + ")";

    /**
     * 정답 번호(1부터)를 "n번"·"보기 n"·"정답은 n"으로 말하는지. 코드 위치 안내("n번째"·"n번 줄"·"n번 라인"·"n번 단계"·"줄 n번")는 보기 번호가
     * 아니라서 뺀다 (Codex 리뷰: 코치 프롬프트가 파일·줄을 가리키는 힌트를 요구하므로 정답 번호와 줄 번호가 같을 수 있다).
     */
    private static boolean saysNumber(String text, Integer answerIndex) {
        if (answerIndex == null || answerIndex < 0) return false;
        int n = answerIndex + 1;
        Pattern number =
                Pattern.compile(
                        "(?<!\\d)(?<!"
                                + PLACE
                                + "\\s{0,2})"
                                + n
                                + "\\s*번(?!"
                                + PLACE_AFTER
                                + ")|보기\\s*"
                                + n
                                + "(?!\\d)|정답(?:은|이)?\\s*"
                                + n
                                + "(?!\\d)(?!\\s*번"
                                + PLACE_AFTER
                                + ")",
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        return number.matcher(text).find();
    }

    static String norm(String s) {
        return s == null ? "" : NOISE.matcher(s).replaceAll("");
    }
}
