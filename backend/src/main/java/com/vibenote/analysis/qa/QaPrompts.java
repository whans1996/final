package com.vibenote.analysis.qa;

import com.vibenote.analysis.explain.ExplainPrompts;
import java.util.List;

/**
 * 코드 질문 프롬프트의 값 (WP-11 6절 "입력"). 조각마다 {@code <<<CHUNK n path=… lines=s-e>>>} 머리와 줄 번호 붙은 원문을 넣는다.
 * 원문·경로·질문 안의 구분자 흉내({@code <<<})는 {@link ExplainPrompts#escapeDelimiters}로 바꾼다.
 */
final class QaPrompts {

    private QaPrompts() {}

    static String chunks(List<CodeChunk> chunks) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            CodeChunk c = chunks.get(i);
            int no = i + 1;
            out.append("<<<CHUNK ")
                    .append(no)
                    .append(" path=")
                    .append(ExplainPrompts.escapeDelimiters(c.path().replace('\n', ' ')))
                    .append(" lines=")
                    .append(c.startLine())
                    .append('-')
                    .append(c.endLine())
                    .append(">>>\n");
            String[] lines = c.text().split("\n", -1);
            for (int k = 0; k < lines.length; k++) {
                out.append(c.startLine() + k)
                        .append("| ")
                        .append(ExplainPrompts.escapeDelimiters(lines[k]))
                        .append('\n');
            }
            out.append("<<<END CHUNK ").append(no).append(">>>\n\n");
        }
        return out.toString().strip();
    }

    static String text(String value) {
        return ExplainPrompts.escapeDelimiters(value);
    }
}
