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

    private static final String GUIDE = "개발자 면접 질문에 한국어로 답하는 녹음입니다.";
    private static final String NAMES = "나올 수 있는 이름: ";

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
        StringBuilder hint = new StringBuilder(GUIDE + " 코드 이름은 영어로 적습니다.");
        hint.append("\n질문: ").append(asked);
        if (!names.isEmpty()) {
            hint.append("\n" + NAMES).append(String.join(", ", names));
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

    /**
     * 도움 글을 되돌려준 글인지. 안내 문장이나 이름표가 들어 있거나, 질문·이름 목록 한 줄과 통째로 같을 때만 그렇게 본다. 코드 이름이나 질문의 일부와 겹치는 것은
     * 짧게 답한 말일 수 있어 남긴다.
     */
    static boolean echoed(String hint, String text) {
        if (hint == null || text.isBlank()) {
            return false;
        }
        String said = text.strip();
        return said.contains(GUIDE)
                || said.contains(NAMES.strip())
                || hint.lines()
                        .map(line -> line.substring(line.indexOf(": ") + 1).strip())
                        .anyMatch(line -> line.contains(" ") && line.equals(said));
    }
}
