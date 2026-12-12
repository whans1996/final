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
        String prompt =
                templates.render(
                        LlmStage.QA,
                        (Level) ctx.get(QaChat.LEVEL),
                        Map.of(
                                "title", QaPrompts.text((String) ctx.get(QaChat.TITLE)),
                                "history", QaPrompts.history(earlier),
                                "question", QaPrompts.text(query.text()),
                                "chunks",
                                        QaPrompts.chunks(
                                                documents.stream().map(QaChat::chunk).toList())));
        return query.mutate().text(prompt).build();
    }
}
