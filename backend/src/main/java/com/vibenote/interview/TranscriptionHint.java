package com.vibenote.interview;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 받아쓰기 도움 글. 면접 답에는 클래스 이름이 영어로 섞여 나와 그냥 받아쓰면 소리 나는 대로 적히기 쉬워, 질문 화면에 이미 보이는 이름(근거 파일·질문 속 영문 이름)만
 * 쉼표로 알려 준다.
 *
 * <p>질문 문장이나 "질문에 답하는 녹음"이라는 설명은 보내지 않는다. 받아쓰기 모델도 언어 모델이라 소리가 흐리면 들은 말 대신 질문의 정답을 지어 적었다 (UX-17
 * AC31 실측: "잘 모르겠습니다"가 정답 전문으로 바뀜). 핵심 포인트에만 나오는 이름도 정답의 일부라 보내지 않는다.
 */
final class TranscriptionHint {

    private static final Pattern NAME = Pattern.compile("[A-Za-z][A-Za-z0-9_]{2,59}");
    private static final int MAX_NAMES = 20;

    private TranscriptionHint() {}

    /** 알려 줄 이름이 없으면 null (도움 글 없이 받아쓴다). */
    static String of(InterviewQuestionRow question) {
        List<String> paths =
                question.getEvidence() == null
                        ? List.of()
                        : Arrays.stream(question.getEvidence())
                                .map(InterviewEvidence::path)
                                .toList();
        return of(paths, question.getQuestion());
    }

    /**
     * @param paths 화면에 보이는 파일 경로 (파일 이름만 쓴다)
     * @param shown 화면에 보이는 글 (그 안의 영문 이름만 쓴다), 없으면 null
     */
    static String of(List<String> paths, String shown) {
        Set<String> names = new LinkedHashSet<>();
        for (String path : paths) {
            if (path != null) {
                String file = path.substring(path.lastIndexOf('/') + 1);
                addNames(names, file.replaceFirst("\\.[^.]+$", ""));
            }
        }
        addNames(names, shown);
        return names.isEmpty() ? null : String.join(", ", names);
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

    /** 이름 목록을 통째로 되돌려준 글인지. 이름 하나만 적힌 것은 짧게 답한 말일 수 있어 남긴다. */
    static boolean echoed(String hint, String text) {
        return hint != null && hint.contains(", ") && hint.equals(text.strip());
    }
}
