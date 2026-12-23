package com.vibenote.analysis.qa;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 배우기 방에서 풀고 있는 문항 (FR-1c AC33·AC34). 프롬프트에는 문항·보기·문제에 보이는 코드만 넣고 정답·해설은 넣지 않는다. 정답 보기 문장과 해설은 응답
 * 검사({@link CoachAnswerGuard})에만 쓴다.
 */
public record QaQuiz(
        Long id,
        String question,
        String choices,
        Integer answerIndex,
        String explanation,
        String code,
        Long flowUnitId,
        Integer stepOrder,
        String evidencePath,
        String evidenceQuote) {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    List<String> choiceList() {
        List<String> out = new ArrayList<>();
        if (choices == null || choices.isBlank()) return out;
        JsonNode node = JSON.readTree(choices);
        node.forEach(c -> out.add(c.asString("")));
        return out;
    }

    /** 정답 보기 문장. 번호가 범위 밖이면 빈 문자열. */
    String answerText() {
        List<String> list = choiceList();
        return answerIndex == null || answerIndex < 0 || answerIndex >= list.size()
                ? ""
                : list.get(answerIndex);
    }

    /** 프롬프트용: 문항과 보기, 코드형 문항이면 문제에 보이는 코드 (정답·해설 없음, Codex 리뷰). */
    String prompt() {
        StringBuilder out = new StringBuilder(QaPrompts.text(question == null ? "" : question));
        List<String> list = choiceList();
        for (int i = 0; i < list.size(); i++) {
            out.append('\n').append(i + 1).append(") ").append(QaPrompts.text(list.get(i)));
        }
        if (code != null && !code.isBlank()) {
            out.append("\n문제 코드:\n").append(QaPrompts.text(code));
        }
        return out.toString();
    }
}
