package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;

/** Spring AI ChatModel 어댑터 (WP-15 AC5). 가짜 공급자 체인으로 요청 값과 예외 전달을 본다. */
class LlmChatModelTest {

    final List<LlmRequest> requests = new ArrayList<>();
    RuntimeException failure;

    final LlmClient fake =
            request -> {
                requests.add(request);
                if (failure != null) throw failure;
                return new LlmResponse("{\"found\":false}", "model-x", 11, 22);
            };

    final ChatClient chatClient = ChatClient.builder(new LlmChatModel(fake)).build();

    @Test
    void AC5_ChatClient_호출이_단계_수준_회원_분석을_담아_공급자_체인을_한_번_부른다() {
        ChatResponse response =
                chatClient
                        .prompt()
                        .system("시스템 규칙")
                        .user(
                                u ->
                                        u.text("질문 본문")
                                                .metadata(
                                                        LlmChatModel.metadata(
                                                                LlmStage.QA,
                                                                Level.JUNIOR,
                                                                7L,
                                                                42L)))
                        .call()
                        .chatResponse();

        assertThat(requests)
                .containsExactly(
                        new LlmRequest(LlmStage.QA, Level.JUNIOR, "시스템 규칙\n\n질문 본문", 7L, 42L));
        assertThat(response.getResult().getOutput().getText()).isEqualTo("{\"found\":false}");
        assertThat(response.getMetadata().getModel()).isEqualTo("model-x");
        assertThat(response.getMetadata().getUsage().getPromptTokens()).isEqualTo(11);
        assertThat(response.getMetadata().getUsage().getCompletionTokens()).isEqualTo(22);
    }

    @Test
    void AC5_회원_분석을_모르면_null로_보낸다() {
        chatClient
                .prompt()
                .user(
                        u ->
                                u.text("q")
                                        .metadata(
                                                LlmChatModel.metadata(
                                                        LlmStage.QA, Level.SENIOR, null, null)))
                .call()
                .content();

        assertThat(requests.getFirst().userId()).isNull();
        assertThat(requests.getFirst().analysisId()).isNull();
    }

    @Test
    void AC5_하루_상한과_공급자_실패는_바꾸지_않고_그대로_던진다() {
        failure = new LlmBudgetExceededException();
        assertThatThrownBy(() -> ask(chatClient)).isInstanceOf(LlmBudgetExceededException.class);

        failure = new BusinessException(ErrorCode.LLM_503);
        assertThatThrownBy(() -> ask(chatClient))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.LLM_503);
    }

    @Test
    void AC5_단계_메타데이터가_없으면_공급자를_부르지_않고_실패한다() {
        assertThatThrownBy(() -> chatClient.prompt().user("q").call().content())
                .isInstanceOf(IllegalStateException.class);
        assertThat(requests).isEmpty();
    }

    private static String ask(ChatClient client) {
        return client.prompt()
                .user(
                        u ->
                                u.text("q")
                                        .metadata(
                                                LlmChatModel.metadata(
                                                        LlmStage.QA, Level.BEGINNER, 1L, 2L)))
                .call()
                .content();
    }
}
