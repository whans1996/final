package com.vibenote.analysis.qa;

import com.vibenote.analysis.explain.ExplainPrompts;
import java.util.List;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

/**
 * 코드 질문 프롬프트의 값 (WP-11 6절 "입력"). 조각마다 {@code <<<CHUNK n path=… lines=s-e>>>} 머리와 줄 번호 붙은 원문을 넣는다.
 * 원문·경로·질문 안의 구분자 흉내({@code <<<})는 {@link ExplainPrompts#escapeDelimiters}로 바꾼다.
 */
final class QaPrompts {

    private QaPrompts() {}

    static String chunks(List<CodeChunk> chunks) {
        return chunks(chunks, false);
    }

    /** 코치 프롬프트(FR-1c AC33)는 출처를 파일 번호로 받으므로 머리에 {@code file=<id>}를 더한다. */
    static String chunks(List<CodeChunk> chunks, boolean withFileId) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            CodeChunk c = chunks.get(i);
            int no = i + 1;
            out.append("<<<CHUNK ")
                    .append(no)
                    .append(" path=")
                    .append(ExplainPrompts.escapeDelimiters(c.path().replace('\n', ' ')))
                    .append(withFileId ? " file=" + c.fileId() : "")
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

    /**
     * 같은 대화의 이전 턴 (WP-15 AC9, {@code {{history}}}). 오래된 순 {@code [질문 n]}·{@code [답 n]}. 없으면 {@code
     * (없음)}. 이전 질문·답도 사용자·LLM이 쓴 글이라 구분자 흉내를 막는다.
     */
    static String history(List<Message> messages) {
        StringBuilder out = new StringBuilder();
        int turn = 0;
        for (Message m : messages) {
            String body = text(m.getText() == null ? "" : m.getText().strip());
            if (m instanceof UserMessage) {
                turn++;
                out.append("[질문 ").append(turn).append("] ").append(body).append('\n');
            } else if (m instanceof AssistantMessage && turn > 0) {
                out.append("[답 ").append(turn).append("] ").append(body).append("\n\n");
            }
        }
        String history = out.toString().strip();
        return history.isEmpty() ? "(없음)" : history;
    }

    static String text(String value) {
        return ExplainPrompts.escapeDelimiters(value);
    }
}
