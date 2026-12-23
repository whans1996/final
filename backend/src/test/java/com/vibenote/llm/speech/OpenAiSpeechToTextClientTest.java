package com.vibenote.llm.speech;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.vibenote.llm.LlmUnavailableException;
import com.vibenote.llm.LlmUsageLog;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** FR-1e AC59·AC66 OpenAI 받아쓰기 호출 (MockRestServiceServer, 실제 호출 없음). */
class OpenAiSpeechToTextClientTest {

    static final String KEY = "test-openai-key-SECRET";

    final RestClient.Builder builder = RestClient.builder();
    final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    final List<LlmUsageLog> logs = new ArrayList<>();
    final OpenAiSpeechToTextClient client =
            new OpenAiSpeechToTextClient(
                    builder, "https://openai.test/v1", KEY, "stt-test", "ko", logs::add);

    @Test
    void AC59_AC66_음성을_multipart로_보내고_글과_토큰을_사용량에_남긴다() {
        server.expect(requestTo("https://openai.test/v1/audio/transcriptions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + KEY))
                .andExpect(
                        header(
                                HttpHeaders.CONTENT_TYPE,
                                startsWith(MediaType.MULTIPART_FORM_DATA_VALUE)))
                .andExpect(content().string(containsString("filename=\"audio.webm\"")))
                .andExpect(content().string(containsString("stt-test")))
                .andExpect(content().string(containsString("AuthController")))
                .andExpect(content().string(containsString("name=\"chunking_strategy\"")))
                .andExpect(content().string(not(containsString("answer.webm"))))
                .andRespond(
                        withSuccess(
                                "{\"text\":\"  받아쓴 글  \",\"usage\":{\"type\":\"tokens\","
                                        + "\"input_tokens\":120,\"output_tokens\":30}}",
                                MediaType.APPLICATION_JSON));

        Transcription result =
                client.transcribe(new byte[] {1, 2, 3}, "webm", "나올 이름: AuthController", 7L);

        server.verify();
        assertThat(result.text()).isEqualTo("받아쓴 글");
        assertThat(result.durationSeconds()).isNull();
        assertThat(logs)
                .singleElement()
                .satisfies(
                        log -> {
                            assertThat(log.userId()).isEqualTo(7L);
                            assertThat(log.stage()).isEqualTo("transcription");
                            assertThat(log.provider()).isEqualTo("openai");
                            assertThat(log.model()).isEqualTo("stt-test");
                            assertThat(log.inputTokens()).isEqualTo(120);
                            assertThat(log.outputTokens()).isEqualTo(30);
                            assertThat(log.success()).isTrue();
                        });
    }

    @Test
    void AC59_길이_단위_사용량이면_그_초를_돌려준다() {
        server.expect(requestTo("https://openai.test/v1/audio/transcriptions"))
                .andRespond(
                        withSuccess(
                                "{\"text\":\"글\",\"usage\":{\"type\":\"duration\",\"seconds\":42}}",
                                MediaType.APPLICATION_JSON));

        assertThat(
                        client.transcribe(new byte[] {1}, "ogg", "나올 이름: AuthController", 7L)
                                .durationSeconds())
                .isEqualTo(42.0);
    }

    @Test
    void AC62_공급자_실패는_LlmUnavailableException이고_실패_행에_키를_남기지_않는다() {
        server.expect(requestTo("https://openai.test/v1/audio/transcriptions"))
                .andRespond(withServerError().body("{\"error\":\"" + KEY + "\"}"));

        assertThatThrownBy(
                        () ->
                                client.transcribe(
                                        new byte[] {1}, "webm", "나올 이름: AuthController", 7L))
                .isInstanceOf(LlmUnavailableException.class)
                .hasMessageNotContaining(KEY);
        assertThat(logs).singleElement().satisfies(log -> assertThat(log.success()).isFalse());
        assertThat(logs.get(0).errorMessage()).doesNotContain(KEY);
    }

    @Test
    void AC62_글이_없는_응답은_형식_오류_실패_행이다() {
        server.expect(requestTo("https://openai.test/v1/audio/transcriptions"))
                .andRespond(withSuccess("{\"usage\":{}}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(
                        () ->
                                client.transcribe(
                                        new byte[] {1}, "webm", "나올 이름: AuthController", 7L))
                .isInstanceOf(LlmUnavailableException.class);
        assertThat(logs).singleElement().satisfies(log -> assertThat(log.success()).isFalse());
    }

    @Test
    void UX17_모델이_도움_글을_받지_않아_400이면_빼고_한_번_더_부른다() {
        server.expect(requestTo("https://openai.test/v1/audio/transcriptions"))
                .andRespond(withBadRequest());
        server.expect(requestTo("https://openai.test/v1/audio/transcriptions"))
                .andExpect(content().string(not(containsString("AuthController"))))
                .andExpect(content().string(not(containsString("chunking_strategy"))))
                .andRespond(withSuccess("{\"text\":\"글\"}", MediaType.APPLICATION_JSON));

        assertThat(client.transcribe(new byte[] {1}, "webm", "나올 이름: AuthController", 7L).text())
                .isEqualTo("글");
        server.verify();
        assertThat(logs).singleElement().satisfies(log -> assertThat(log.success()).isTrue());
    }
}
