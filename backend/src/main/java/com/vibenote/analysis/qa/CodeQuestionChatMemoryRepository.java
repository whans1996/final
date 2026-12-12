package com.vibenote.analysis.qa;

import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

/**
 * {@code code_questions}를 읽는 Spring AI {@link ChatMemoryRepository} (WP-15 AC9). 대화 id(= 그 대화 첫 질문
 * id)의 직전 DONE 턴 {@value #TURNS}개를 오래된 순으로 질문 → user 메시지, 답(앞 {@value #ANSWER_CHARS}자) → assistant
 * 메시지로 준다. {@code found:false} 턴은 저장된 안내 문구 그대로다. PENDING·FAILED 턴은 들어가지 않는다.
 *
 * <p>저장은 {@link CodeQuestionSaveService}가 질문 행으로 하므로 {@link #saveAll}·{@link
 * #deleteByConversationId}는 아무것도 하지 않는다. 대화가 그 회원·그 분석의 것인지는 접수 때(begin) 확인한다.
 */
@Component
public class CodeQuestionChatMemoryRepository implements ChatMemoryRepository {

    static final int TURNS = 3;
    static final int ANSWER_CHARS = 600;

    private final CodeQuestionMapper mapper;

    public CodeQuestionChatMemoryRepository(CodeQuestionMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<String> findConversationIds() {
        // 대화 목록은 회원·분석별 API(AC13)가 준다. 전체 목록은 쓰지 않는다
        return List.of();
    }

    @Override
    public List<Message> findByConversationId(String conversationId) {
        long threadId;
        try {
            threadId = Long.parseLong(conversationId);
        } catch (NumberFormatException e) {
            return List.of();
        }
        List<CodeQuestion> recent = new ArrayList<>(mapper.findRecentTurns(threadId, TURNS));
        java.util.Collections.reverse(recent);
        List<Message> messages = new ArrayList<>();
        for (CodeQuestion q : recent) {
            messages.add(new UserMessage(q.getQuestion()));
            String answer = q.getAnswer() == null ? "" : q.getAnswer();
            messages.add(
                    new AssistantMessage(
                            answer.length() > ANSWER_CHARS
                                    ? answer.substring(0, ANSWER_CHARS)
                                    : answer));
        }
        return messages;
    }

    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        // 턴은 CodeQuestionSaveService가 저장한다
    }

    @Override
    public void deleteByConversationId(String conversationId) {
        // 대화 삭제는 CodeQuestionService.deleteConversation (AC14)
    }
}
