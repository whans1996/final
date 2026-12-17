package com.vibenote.llm;

import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * 단계마다 처음 시도할 공급자의 모델 이름 (AX-1 AC15 캐시 키). 폴백으로 다른 모델이 답하면 그 응답은 그 모델 이름으로 저장되므로, 이 이름의 캐시에 섞이지
 * 않는다.
 */
@Component
public class LlmModelNames {

    private final LlmProperties properties;

    public LlmModelNames(LlmProperties properties) {
        this.properties = properties;
    }

    public String modelFor(LlmStage stage) {
        String provider = properties.provider().trim().toLowerCase(Locale.ROOT);
        return switch (provider) {
            case "openai" ->
                    properties
                            .openai()
                            .stageModels()
                            .getOrDefault(stage.key(), properties.openai().model());
            case "gms" ->
                    properties
                            .gms()
                            .stageModels()
                            .getOrDefault(stage.key(), properties.gms().model());
            case "ollama" -> properties.ollama().model();
            case "gemini" -> properties.gemini().model();
            default -> MockLlmClient.MODEL;
        };
    }
}
