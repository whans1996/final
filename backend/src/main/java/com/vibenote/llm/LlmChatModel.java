package com.vibenote.llm;

import com.vibenote.common.Level;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/**
 * 공급자 체인({@link LlmClient} 빈 = {@code Guarded(Fallback(Logging(...)))})을 감싼 Spring AI {@link
 * ChatModel} (WP-15 AC5). {@code ChatClient}가 이 모델 위에서 advisor(기억·RAG)를 돌려도 호출은 지금처럼 비상 스위치·하루
 * 상한·사용량 기록·폴백을 지난다.
 *
 * <p>{@code ChatModel}은 advisor 문맥을 받지 못하므로 단계·수준·회원·분석은 <b>마지막 사용자 메시지의 메타데이터</b>로 받는다 ({@link
 * #metadata}). 보내는 글은 시스템 메시지와 마지막 사용자 메시지를 합친 것이다. 이전 대화 메시지는 RAG 쿼리 증강이 프롬프트 안 {@code
 * {{history}}} 자리에 구분자로 감싸 넣으므로 여기서 다시 붙이지 않는다. 공급자 예외({@link LlmBudgetExceededException}·{@code
 * BusinessException})는 바꾸지 않고 그대로 던진다.
 */
public class LlmChatModel implements ChatModel {

    public static final String STAGE = "vibenote.llm.stage";
    public static final String LEVEL = "vibenote.llm.level";
    public static final String USER_ID = "vibenote.llm.userId";
    public static final String ANALYSIS_ID = "vibenote.llm.analysisId";

    private final LlmClient llm;

    public LlmChatModel(LlmClient llm) {
        this.llm = llm;
    }

    /** 사용자 메시지에 붙일 호출 정보. 회원·분석을 모르면 null (사용량 기록에 null로 남는다). */
    public static Map<String, Object> metadata(
            LlmStage stage, Level level, Long userId, Long analysisId) {
        Map<String, Object> meta = new HashMap<>();
        meta.put(STAGE, stage);
        meta.put(LEVEL, level);
        if (userId != null) meta.put(USER_ID, userId);
        if (analysisId != null) meta.put(ANALYSIS_ID, analysisId);
        return meta;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        UserMessage user = prompt.getUserMessage();
        Map<String, Object> meta = user.getMetadata();
        if (!(meta.get(STAGE) instanceof LlmStage stage)
                || !(meta.get(LEVEL) instanceof Level level)) {
            throw new IllegalStateException("사용자 메시지에 LLM 단계·수준 메타데이터가 없습니다");
        }
        LlmResponse response =
                llm.complete(
                        new LlmRequest(
                                stage,
                                level,
                                text(prompt, user),
                                meta.get(USER_ID) instanceof Long id ? id : null,
                                meta.get(ANALYSIS_ID) instanceof Long id ? id : null));
        return new ChatResponse(
                List.of(new Generation(new AssistantMessage(response.content()))),
                ChatResponseMetadata.builder()
                        .model(response.model())
                        .usage(new DefaultUsage(response.inputTokens(), response.outputTokens()))
                        .build());
    }

    private static String text(Prompt prompt, UserMessage user) {
        List<String> parts = new ArrayList<>();
        prompt.getInstructions().stream()
                .filter(SystemMessage.class::isInstance)
                .map(m -> m.getText())
                .filter(t -> t != null && !t.isBlank())
                .forEach(parts::add);
        parts.add(user.getText() == null ? "" : user.getText());
        return String.join("\n\n", parts);
    }
}
