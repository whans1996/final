package com.vibenote.analysis.qa;

import com.vibenote.llm.LlmChatModel;
import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SyncTaskExecutor;

/**
 * 코드 Q&A 챗봇의 Spring AI 조립 (WP-15 6절). {@code ChatClient}({@link LlmChatModel} 위) advisor 순서:
 *
 * <ol>
 *   <li>{@link MessageChatMemoryAdvisor}: 같은 대화 직전 3턴을 앞에 붙인다 ({@link
 *       CodeQuestionChatMemoryRepository})
 *   <li>{@link RetrievalAugmentationAdvisor}: {@link CodeChunkDocumentRetriever}로 조각을 찾고 {@link
 *       QaQueryAugmenter}로 QA 프롬프트를 채운다. 검색은 요청 스레드에서 돌고({@link SyncTaskExecutor}), 조각 순서는 검색기 순서
 *       그대로다
 *   <li>{@link QaAnswerAdvisor}: 후보가 없으면 모델을 부르지 않고, 형식 오류면 1회 다시 부른다
 * </ol>
 */
@Configuration(proxyBeanMethods = false)
class QaChatConfig {

    /** 메시지 6개 = 3턴 (spec 1.2절 기본값). */
    static final int MEMORY_MESSAGES = CodeQuestionChatMemoryRepository.TURNS * 2;

    @Bean
    ChatMemory qaChatMemory(CodeQuestionChatMemoryRepository repository) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(repository)
                .maxMessages(MEMORY_MESSAGES)
                .build();
    }

    @Bean
    ChatClient qaChatClient(
            LlmChatModel chatModel,
            @Qualifier("qaChatMemory") ChatMemory memory,
            CodeChunkDocumentRetriever retriever,
            QaQueryAugmenter augmenter) {
        return ChatClient.builder(chatModel)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(memory).build(),
                        RetrievalAugmentationAdvisor.builder()
                                .documentRetriever(retriever)
                                .queryAugmenter(augmenter)
                                // 기본 joiner는 점수로 다시 정렬해 WP-11 순서(붙인 줄 → 재정렬 순)를 잃는다. 질의가 하나라 그대로
                                // 잇는다
                                .documentJoiner(
                                        byQuery ->
                                                byQuery.values().stream()
                                                        .flatMap(List::stream)
                                                        .flatMap(List::stream)
                                                        .toList())
                                .taskExecutor(new SyncTaskExecutor())
                                .build(),
                        new QaAnswerAdvisor())
                .build();
    }
}
