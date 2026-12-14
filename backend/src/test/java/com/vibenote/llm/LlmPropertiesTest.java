package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LlmPropertiesTest {

    final LlmProperties props =
            new LlmProperties(
                    "gms",
                    new LlmProperties.Gms(
                            "gms-secret-key-456",
                            "https://gms.ssafy.io/gmsapi/api.openai.com/v1",
                            "gpt-4.1-mini",
                            Map.of("quiz", "gpt-4.1"),
                            Duration.ofSeconds(60)),
                    new LlmProperties.Gemini(
                            "secret-key-123",
                            "gemini-3.5-flash-lite",
                            "https://generativelanguage.googleapis.com",
                            Duration.ofSeconds(60)),
                    new LlmProperties.Ollama(
                            "http://localhost:11434",
                            "qwen2.5-coder:7b",
                            Duration.ofSeconds(120),
                            16384));

    @Test
    void 설정을_문자열로_찍어도_Gemini_키가_나오지_않는다() {
        assertThat(props.toString())
                .doesNotContain("secret-key-123")
                .contains("apiKey=***")
                .contains("gemini-3.5-flash-lite");
    }

    @Test
    void AC2_설정을_문자열로_찍어도_GMS_키가_나오지_않는다() {
        assertThat(props.gms().toString())
                .doesNotContain("gms-secret-key-456")
                .contains("apiKey=***")
                .contains("gpt-4.1-mini")
                .contains("quiz=gpt-4.1");
        assertThat(props.toString()).doesNotContain("gms-secret-key-456");
    }

    @Test
    void AC6_O1c_openai_기본값은_OpenAI_주소와_gpt_4_1_mini이고_키를_가린다() {
        LlmProperties bound =
                new org.springframework.boot.context.properties.bind.Binder(
                                new org.springframework.boot.context.properties.source
                                        .MapConfigurationPropertySource(
                                        Map.of(
                                                "llm.provider", "openai",
                                                "llm.openai.api-key", "openai-secret-789")))
                        .bind("llm", LlmProperties.class)
                        .get();

        LlmProperties.OpenAi openai = bound.openai();
        assertThat(openai.baseUrl()).isEqualTo("https://api.openai.com/v1");
        assertThat(openai.model()).isEqualTo("gpt-4.1-mini");
        assertThat(openai.timeout()).isEqualTo(Duration.ofSeconds(60));
        assertThat(openai.client()).isEqualTo(LlmProperties.Gms.CLIENT_SPRING_AI);
        assertThat(openai.stageModels()).isEmpty();
        assertThat(openai.toString()).doesNotContain("openai-secret-789").contains("apiKey=***");
        assertThat(bound.toString()).doesNotContain("openai-secret-789");
        // 클라이언트에 넘기는 OpenAI 호환 설정도 같은 값이다
        assertThat(openai.compatible().baseUrl()).isEqualTo("https://api.openai.com/v1");
        assertThat(openai.compatible().apiKey()).isEqualTo("openai-secret-789");
    }

    @Test
    void AC6_O1c_네_인자_생성자는_openai_기본값을_채운다() {
        assertThat(props.openai().baseUrl()).isEqualTo("https://api.openai.com/v1");
        assertThat(props.openai().apiKey()).isNull();
    }

    @Test
    void stage_models가_없으면_빈_맵이다() {
        LlmProperties.Gms gms = new LlmProperties.Gms("k", "u", "m", null, Duration.ofSeconds(1));

        assertThat(gms.stageModels()).isEmpty();
    }
}
