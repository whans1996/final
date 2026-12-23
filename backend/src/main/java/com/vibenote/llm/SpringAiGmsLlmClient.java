package com.vibenote.llm;

import com.openai.errors.OpenAIException;
import com.openai.errors.OpenAIServiceException;
import java.time.Duration;
import java.util.Map;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;

/**
 * Spring AI 2.0 {@link OpenAiChatModel}로 SSAFY GMS(OpenAI 호환)를 부르는 공급자 (WP-15 AC2·AC3). 빈이 아니라
 * {@link LlmConfig}가 {@code llm.gms.client=spring-ai}(기본)일 때 만든다. {@code rest}면 같은 자리에 {@link
 * GmsLlmClient}가 들어간다 (spec 1.2절 1, 되돌리기).
 *
 * <p>동작은 {@link GmsLlmClient}와 같다: 단계 모델, user 메시지 하나, 단계 스키마를 {@code response_format:
 * json_schema}(strict)로 보내고 {@code temperature}·{@code max_tokens}는 보내지 않는다. SDK 재시도는 0이라 실패하면 바로
 * {@link LlmUnavailableException}이고 {@link FallbackLlmClient}가 Ollama로 넘긴다. 예외 메시지에는 상태 코드나 예외 종류만
 * 넣는다 (키·프롬프트·거부 문장이 원인 메시지에 들어 있을 수 있다).
 */
public class SpringAiGmsLlmClient implements LlmClient {

    static final String PROVIDER = GmsLlmClient.PROVIDER;

    private final String provider;
    private final String baseUrl;
    private final OpenAiChatModel chatModel;
    private final OpenAiChatOptions defaults;
    private final Map<String, String> stageModels;
    private final LlmSchemas schemas;

    public SpringAiGmsLlmClient(LlmProperties.Gms props, LlmSchemas schemas) {
        this(PROVIDER, props, schemas);
    }

    /**
     * @param provider 예외 메시지 접두어 ({@code GMS}·{@code OpenAI}, O-1c AC4). OpenAI 직접 호출도 같은 클래스로 부른다
     */
    public SpringAiGmsLlmClient(String provider, LlmProperties.Gms props, LlmSchemas schemas) {
        this.provider = provider;
        this.baseUrl = props.baseUrl();
        this.defaults =
                OpenAiChatOptions.builder()
                        .baseUrl(props.baseUrl())
                        .apiKey(props.apiKey())
                        .model(props.model())
                        .timeout(props.timeout())
                        .maxRetries(0)
                        .build();
        this.chatModel = OpenAiChatModel.builder().options(defaults).build();
        this.stageModels = props.stageModels();
        this.schemas = schemas;
    }

    @Override
    public LlmResponse complete(LlmRequest request) {
        String stageModel = modelFor(request.stage());
        OpenAiChatOptions options =
                defaults.mutate()
                        .model(stageModel)
                        .responseFormat(
                                OpenAiChatModel.ResponseFormat.builder()
                                        .jsonSchema(schemas.of(request.stage()).toString())
                                        .strict(true)
                                        .build())
                        .build();
        ChatResponse response;
        try {
            response = chatModel.call(new Prompt(new UserMessage(request.prompt()), options));
        } catch (OpenAIServiceException e) {
            if (e.statusCode() == 429) {
                throw LlmUnavailableException.rateLimited(provider, retryAfter(e));
            }
            throw new LlmUnavailableException(provider + " " + e.statusCode());
        } catch (OpenAIException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new LlmUnavailableException(provider + " " + cause.getClass().getSimpleName());
        }
        Generation generation = response.getResult();
        if (generation == null) {
            throw LlmUnavailableException.malformed(provider);
        }
        AssistantMessage message = generation.getOutput();
        // 거부 문장에는 프롬프트 일부가 들어 있을 수 있어 메시지에 넣지 않는다
        if (message.getMetadata().get("refusal") instanceof String refusal && !refusal.isBlank()) {
            throw new LlmUnavailableException(provider + " 응답 거부");
        }
        // 길이 초과로 잘린 JSON은 스키마를 지키지 못한다
        if ("LENGTH".equalsIgnoreCase(generation.getMetadata().getFinishReason())) {
            throw new LlmUnavailableException(provider + " 응답 잘림");
        }
        String content = message.getText();
        if (content == null || content.isBlank()) {
            throw LlmUnavailableException.malformed(provider);
        }
        String responded = response.getMetadata().getModel();
        Usage usage = response.getMetadata().getUsage();
        return new LlmResponse(
                content,
                responded != null && !responded.isBlank() ? responded : stageModel,
                tokens(usage == null ? null : usage.getPromptTokens()),
                tokens(usage == null ? null : usage.getCompletionTokens()));
    }

    /** 그 단계에 보낼 모델. {@code stage-models}에 없으면 기본 모델 (F-27 AC4). */
    String modelFor(LlmStage stage) {
        return stageModels.getOrDefault(stage.key(), defaults.getModel());
    }

    /** 429 응답의 Retry-After(초). 없거나 날짜 형식이면 null이라 부르는 쪽이 지수 백오프로 기다린다 (AX-1 AC16). */
    private static Duration retryAfter(OpenAIServiceException e) {
        return e.headers().values("Retry-After").stream()
                .findFirst()
                .map(LlmUnavailableException::parseRetryAfter)
                .orElse(null);
    }

    private static int tokens(Integer value) {
        return value == null ? 0 : value;
    }

    /** 이 자리가 부르는 주소 (O-1c: OpenAI 자리에 GMS 주소가 섞이지 않았는지 테스트가 본다). */
    String baseUrl() {
        return baseUrl;
    }
}
