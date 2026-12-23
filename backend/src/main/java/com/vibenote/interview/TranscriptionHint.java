package com.vibenote.interview;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 받아쓰기 도움 글. 면접 답에는 클래스·메서드 이름이 영어로 섞여 나와 그냥 받아쓰면 소리 나는 대로 적히기 쉽다. 질문과, 질문·핵심 포인트·근거 파일에서 뽑은 이름만 알려
 * 준다. 핵심 포인트 문장은 넣지 않는다 (하지 않은 말이 답에 섞이지 않게).
 */
final class TranscriptionHint {

    private static final Pattern NAME = Pattern.compile("[A-Za-z][A-Za-z0-9_]{2,59}");
    private static final int MAX_NAMES = 40;
    private static final int MAX_QUESTION = 300;

    /** 이보다 짧은 글은 우연히 겹칠 수 있어 되돌려준 글로 보지 않는다. */
    private static final int MIN_ECHO = 10;

    private TranscriptionHint() {}

    static String of(InterviewQuestionRow question) {
        Set<String> names = new LinkedHashSet<>();
        if (question.getEvidence() != null) {
            for (InterviewEvidence e : question.getEvidence()) {
                String file = e.path().substring(e.path().lastIndexOf('/') + 1);
                addNames(names, file.replaceFirst("\\.[^.]+$", ""));
            }
        }
        addNames(names, question.getQuestion());
        if (question.getKeyPoints() != null) {
            for (String point : question.getKeyPoints()) {
                addNames(names, point);
            }
        }
        String asked = question.getQuestion() == null ? "" : question.getQuestion().strip();
        if (asked.length() > MAX_QUESTION) {
            asked = asked.substring(0, MAX_QUESTION);
        }
        StringBuilder hint = new StringBuilder("개발자 면접 질문에 한국어로 답하는 녹음입니다. 코드 이름은 영어로 적습니다.");
        hint.append("\n질문: ").append(asked);
        if (!names.isEmpty()) {
            hint.append("\n나올 수 있는 이름: ").append(String.join(", ", names));
        }
        return hint.toString();
    }

    private static void addNames(Set<String> names, String text) {
        if (text == null) {
            return;
        }
        Matcher m = NAME.matcher(text);
        while (m.find() && names.size() < MAX_NAMES) {
            names.add(m.group());
        }
    }

    static boolean echoed(String hint, String text) {
        return hint != null && text.length() >= MIN_ECHO && hint.contains(text);
    }
}
