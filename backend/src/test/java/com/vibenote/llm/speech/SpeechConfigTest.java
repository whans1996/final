package com.vibenote.llm.speech;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.llm.LlmProperties;
import com.vibenote.llm.LlmUsageLog;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;
import org.springframework.web.client.RestClient;

/** FR-1e AC63 받아쓰기 클라이언트 고르기: mock이 기본이고 실제 호출은 OpenAI 키가 있을 때만. */
class SpeechConfigTest {

    final SpeechProperties speech =
            new SpeechProperties(
                    "gpt-4o-mini-transcribe",
                    "ko",
                    Duration.ofSeconds(5),
                    180,
                    DataSize.ofMegabytes(10));
    final List<LlmUsageLog> logs = new ArrayList<>();

    private static LlmProperties llm(String provider, String openAiKey) {
        return new LlmProperties(
                provider,
                null,
                null,
                null,
                new LlmProperties.OpenAi(
                        openAiKey,
                        "https://openai.test/v1",
                        "gpt-4.1-mini",
                        Map.of(),
                        Duration.ofSeconds(5),
                        null));
    }

    private SpeechToTextClient create(String provider, String key) {
        return SpeechConfig.create(llm(provider, key), speech, RestClient.builder(), logs::add);
    }

    @Test
    void AC63_mock이면_키가_있어도_MockSpeechToTextClient이고_fixture_글을_준다() {
        SpeechToTextClient client = create("mock", "real-key");

        assertThat(client).isInstanceOf(MockSpeechToTextClient.class);
        assertThat(client.enabled()).isTrue();
        assertThat(client.transcribe(new byte[] {1}, "webm", null, 3L).text())
                .isEqualTo(MockSpeechToTextClient.FIXTURE_TEXT);
        assertThat(logs)
                .singleElement()
                .satisfies(
                        log -> {
                            assertThat(log.provider()).isEqualTo("mock");
                            assertThat(log.stage()).isEqualTo("transcription");
                            assertThat(log.success()).isTrue();
                        });
    }

    @Test
    void AC63_mock이_아니고_OpenAI_키가_있으면_OpenAI_없으면_쓸_수_없음() {
        assertThat(create("openai", "k")).isInstanceOf(OpenAiSpeechToTextClient.class);
        assertThat(create("gms", "k")).isInstanceOf(OpenAiSpeechToTextClient.class);
        SpeechToTextClient disabled = create("gms", " ");
        assertThat(disabled).isInstanceOf(DisabledSpeechToTextClient.class);
        assertThat(disabled.enabled()).isFalse();
    }
}
