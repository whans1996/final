package com.vibenote.llm;

import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * 단계마다 처음 시도할 공급자의 모델 이름 (AX-1 AC15 캐시 키). 폴백으로 다른 모델이 답하면 그 응답은 그 모델 이름으로 저장되므로, 이 이름의 캐시에 섞이지
 * 않는다.
 */
@Component
public class LlmModelNames {

    /** 공급자가 모델 이름 뒤에 붙이는 버전 날짜 ({@code -2025-04-14}, {@code -20250414}). 없어도 맞는다. */
    private static final Pattern DATE_SUFFIX = Pattern.compile("(-\\d{4}-\\d{2}-\\d{2}|-\\d{8})?");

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

    /**
     * 캐시에 저장할 모델 이름 (AX-1 AC15, PR 리뷰). 공급자는 날짜가 붙은 이름(예: {@code gpt-4.1-mini-2025-04-14})으로 답하므로
     * 응답 이름이 요청한 이름 + 날짜 접미사(없어도 됨)이면 요청한 이름으로 저장해 다음 조회({@link #modelFor})와 맞춘다. 폴백으로 다른 모델이 답했으면
     * 그 응답 이름을 남겨 이 이름의 캐시에 섞이지 않게 한다.
     */
    public static String cacheModel(String requested, String responded) {
        if (responded == null || responded.isBlank()) {
            return requested;
        }
        if (requested != null
                && !requested.isBlank()
                && responded.startsWith(requested)
                && DATE_SUFFIX.matcher(responded.substring(requested.length())).matches()) {
            return requested;
        }
        return responded;
    }
}
