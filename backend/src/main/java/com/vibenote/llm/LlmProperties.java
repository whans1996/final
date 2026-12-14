package com.vibenote.llm;

import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * LLM 설정 ({@code llm.*}). 기본값은 {@code application.yml}에 있고 환경변수로 바꾼다. 키는 환경변수 {@code
 * OPENAI_API_KEY}·{@code GMS_API_KEY}·{@code GEMINI_API_KEY}로만 받는다.
 *
 * @param provider {@code mock}(기본) | {@code gms} | {@code ollama} | {@code gemini}(평가 비교용, 폴백 없음) |
 *     {@code openai}(OpenAI 직접 호출, GMS·Ollama로 폴백, O-1c)
 * @param gms SSAFY GMS(OpenAI 호환) 설정. provider=gms일 때 쓴다 (F-27)
 * @param gemini Gemini 설정. provider=gemini일 때만 쓴다
 * @param ollama Ollama 설정. provider=ollama이거나 GMS 폴백 대상일 때 쓴다
 * @param openai OpenAI 직접 호출 설정. provider=openai일 때 쓴다 (O-1c)
 */
@ConfigurationProperties("llm")
public record LlmProperties(
        @DefaultValue("mock") String provider,
        @DefaultValue Gms gms,
        @DefaultValue Gemini gemini,
        @DefaultValue Ollama ollama,
        @DefaultValue OpenAi openai) {

    @ConstructorBinding
    public LlmProperties {
        openai = openai == null ? OpenAi.defaults() : openai;
    }

    /** {@code openai}를 기본값으로 채운다. 테스트·평가 러너용 (O-1c 전 생성자). */
    public LlmProperties(String provider, Gms gms, Gemini gemini, Ollama ollama) {
        this(provider, gms, gemini, ollama, OpenAi.defaults());
    }

    /**
     * @param apiKey GMS 키. {@code Authorization: Bearer} 헤더로만 보낸다
     * @param baseUrl OpenAI 호환 경로 (예: {@code https://gms.ssafy.io/gmsapi/api.openai.com/v1})
     * @param model 기본 모델 (예: {@code gpt-4.1-mini})
     * @param stageModels 단계별 모델 ({@link LlmStage#key()} → 모델). 없는 단계는 {@code model}을 쓴다 (AC4)
     * @param timeout 응답 대기 시간. 넘으면 Ollama로 폴백한다
     * @param client GMS를 부르는 방식. {@code spring-ai}(기본, Spring AI {@code OpenAiChatModel}) | {@code
     *     rest}(되돌리기용 {@code RestClient} 직접 호출). 환경변수 {@code GMS_CLIENT} (WP-15 AC1)
     */
    public record Gms(
            String apiKey,
            @DefaultValue("https://gms.ssafy.io/gmsapi/api.openai.com/v1") String baseUrl,
            String model,
            Map<String, String> stageModels,
            @DefaultValue("60s") Duration timeout,
            @DefaultValue(CLIENT_SPRING_AI) String client) {

        public static final String CLIENT_SPRING_AI = "spring-ai";
        public static final String CLIENT_REST = "rest";

        @ConstructorBinding
        public Gms {
            stageModels = stageModels == null ? Map.of() : Map.copyOf(stageModels);
            client = client == null ? CLIENT_SPRING_AI : client;
        }

        /** {@code client} 기본값(Spring AI)으로. 테스트·평가 러너용. */
        public Gms(
                String apiKey,
                String baseUrl,
                String model,
                Map<String, String> stageModels,
                Duration timeout) {
            this(apiKey, baseUrl, model, stageModels, timeout, CLIENT_SPRING_AI);
        }

        /** 설정을 로그로 찍어도 키가 남지 않게 가린다 (AC2). */
        @Override
        public String toString() {
            return "Gms[apiKey=***, baseUrl=%s, model=%s, stageModels=%s, timeout=%s, client=%s]"
                    .formatted(baseUrl, model, stageModels, timeout, client);
        }
    }

    /**
     * @param apiKey Gemini API 키. {@code x-goog-api-key} 헤더로만 보낸다
     * @param model 모델 이름 (예: {@code gemini-3.5-flash-lite})
     * @param baseUrl {@code https://generativelanguage.googleapis.com}
     * @param timeout 응답 대기 시간
     */
    public record Gemini(
            String apiKey,
            String model,
            @DefaultValue("https://generativelanguage.googleapis.com") String baseUrl,
            @DefaultValue("60s") Duration timeout) {

        /** 설정을 로그로 찍어도 키가 남지 않게 가린다. */
        @Override
        public String toString() {
            return "Gemini[apiKey=***, model=%s, baseUrl=%s, timeout=%s]"
                    .formatted(model, baseUrl, timeout);
        }
    }

    /**
     * @param baseUrl Ollama 서버 주소 (예: {@code http://localhost:11434})
     * @param model 모델 이름 (예: {@code qwen2.5-coder:7b})
     * @param timeout 응답 대기 시간. 로컬 모델은 느리므로 GMS보다 길게 둔다
     * @param numCtx 컨텍스트 길이(토큰). 기본값(약 4K)으로는 F-06 개요·묶음 프롬프트가 잘린다 (F-06 AC12)
     */
    public record Ollama(
            @DefaultValue("http://localhost:11434") String baseUrl,
            String model,
            @DefaultValue("120s") Duration timeout,
            @DefaultValue("16384") int numCtx) {}

    /**
     * OpenAI API 직접 호출 (O-1c, 결정로그 12-14). GMS는 OpenAI 중계라 같은 형식·모델을 쓰고, 클라이언트에는 {@link
     * #compatible()}로 넘긴다. 기본값을 따로 두는 것은 {@code base-url}이 빠졌을 때 OpenAI 키가 GMS 주소로 가지 않게 하려는 것이다.
     *
     * @param apiKey OpenAI 키 (환경변수 {@code OPENAI_API_KEY}). {@code Authorization: Bearer} 헤더로만 보낸다
     * @param baseUrl 기본 {@code https://api.openai.com/v1}
     * @param model 기본 {@code gpt-4.1-mini} (GMS 기본과 같은 모델, EV-1~3 평가 모델)
     * @param stageModels 단계별 모델. 없는 단계는 {@code model}
     * @param timeout 응답 대기 시간. 넘으면 다음 공급자로 넘어간다
     * @param client {@code spring-ai}(기본) | {@code rest}
     */
    public record OpenAi(
            String apiKey,
            @DefaultValue(OpenAi.BASE_URL) String baseUrl,
            @DefaultValue(OpenAi.MODEL) String model,
            Map<String, String> stageModels,
            @DefaultValue("60s") Duration timeout,
            @DefaultValue(Gms.CLIENT_SPRING_AI) String client) {

        public static final String BASE_URL = "https://api.openai.com/v1";
        public static final String MODEL = "gpt-4.1-mini";

        @ConstructorBinding
        public OpenAi {
            stageModels = stageModels == null ? Map.of() : Map.copyOf(stageModels);
            client = client == null ? Gms.CLIENT_SPRING_AI : client;
        }

        static OpenAi defaults() {
            return new OpenAi(null, BASE_URL, MODEL, Map.of(), Duration.ofSeconds(60), null);
        }

        /** OpenAI 호환 클라이언트({@link SpringAiGmsLlmClient}·{@link GmsLlmClient})가 받는 형태. */
        public Gms compatible() {
            return new Gms(apiKey, baseUrl, model, stageModels, timeout, client);
        }

        /** 설정을 로그로 찍어도 키가 남지 않게 가린다. */
        @Override
        public String toString() {
            return "OpenAi[apiKey=***, baseUrl=%s, model=%s, stageModels=%s, timeout=%s, client=%s]"
                    .formatted(baseUrl, model, stageModels, timeout, client);
        }
    }
}
