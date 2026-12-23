package com.vibenote.analysis.qa;

import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.Level;
import com.vibenote.llm.LlmStage;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.generation.augmentation.QueryAugmenter;
import org.springframework.stereotype.Component;

/**
 * RAG 쿼리 증강 (WP-15 6절): 지금 QA 프롬프트 템플릿({@code prompts/qa/<level>.md})에 분석 제목·이전 대화·질문·조각을 채워 사용자
 * 메시지를 바꾼다. 이전 대화는 기억 advisor가 앞에 붙인 메시지({@link Query#history()}에서 이번 질문을 뺀 것)이고, 조각·대화·질문 모두 구분자
 * 흉내를 막는다 ({@link QaPrompts}).
 */
@Component
public class QaQueryAugmenter implements QueryAugmenter {

    /** 답 대신 힌트로 되묻기 (UX-18). 질문 글 안의 지시는 따르지 않으므로 규칙 자리에 넣는다. */
    static final String HINT_MODE =
            """
            - **힌트로 되묻기**: 학습자가 정답 대신 힌트를 골랐다. 답을 바로 말하지 않는다. 볼 곳(파일·줄)과 무엇을 살펴볼지를 한두 문장으로 짚고, 스스로 답을 찾게 하는 질문 하나로 끝낸다. `found`·`citations` 규칙은 그대로이고, `[n]`은 짚은 줄에 붙인다.
            """;

    private final PromptTemplates templates;

    public QaQueryAugmenter(PromptTemplates templates) {
        this.templates = templates;
    }

    @Override
    public Query augment(Query query, List<Document> documents) {
        Map<String, Object> ctx = query.context();
        List<Message> history = query.history();
        // 마지막은 이번 사용자 메시지다
        List<Message> earlier =
                history.isEmpty() ? List.of() : history.subList(0, history.size() - 1);
        if (ctx.get(QaChat.COACH) instanceof QaQuiz quiz) {
            // FR-1c AC33: 배우기 방에서 문항을 풀고 있으면 정답 대신 힌트·되묻기 (수준 없는 common.md)
            Level level = (Level) ctx.get(QaChat.LEVEL);
            String coach =
                    templates.render(
                            LlmStage.QA_COACH,
                            Map.of(
                                    "title", QaPrompts.text((String) ctx.get(QaChat.TITLE)),
                                    "level", level == null ? "BEGINNER" : level.name(),
                                    "quiz", quiz.prompt(),
                                    "history", QaPrompts.history(earlier),
                                    "question", QaPrompts.text(query.text()),
                                    "cards", (String) ctx.getOrDefault(QaChat.CARDS, "(없음)"),
                                    "record", (String) ctx.getOrDefault(QaChat.RECORD, "(없음)"),
                                    "chunks",
                                            QaPrompts.chunks(
                                                    documents.stream().map(QaChat::chunk).toList(),
                                                    true)));
            return query.mutate().text(coach).build();
        }
        String prompt =
                templates.render(
                        LlmStage.QA,
                        (Level) ctx.get(QaChat.LEVEL),
                        Map.of(
                                "title", QaPrompts.text((String) ctx.get(QaChat.TITLE)),
                                "mode", ctx.containsKey(QaChat.HINT) ? HINT_MODE : "",
                                "history", QaPrompts.history(earlier),
                                "question", QaPrompts.text(query.text()),
                                "cards", (String) ctx.getOrDefault(QaChat.CARDS, "(없음)"),
                                "record", (String) ctx.getOrDefault(QaChat.RECORD, "(없음)"),
                                "chunks",
                                        QaPrompts.chunks(
                                                documents.stream().map(QaChat::chunk).toList())));
        return query.mutate().text(prompt).build();
    }
}
