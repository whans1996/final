package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vibenote.llm.speech.MockSpeechToTextClient;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/** FR-1e AC59·AC62·AC63 면접 음성 답 받아쓰기 (기본 mock, 실제 호출 없음). */
class TranscriptionControllerTest extends InterviewAnswerTestSupport {

    static final byte[] AUDIO = AudioSamples.webmOpus(3);

    private ResultActions send(
            long questionId, Long userId, MockMultipartFile audio, String duration)
            throws Exception {
        MockMultipartHttpServletRequestBuilder request =
                multipart("/api/interview-questions/" + questionId + "/transcriptions");
        if (audio != null) {
            request.file(audio);
        }
        if (duration != null) {
            request.param("durationSeconds", duration);
        }
        if (userId != null) {
            request.header("Authorization", bearer(userId));
        }
        return mockMvc.perform(request);
    }

    private static MockMultipartFile audio(String contentType, byte[] bytes) {
        return new MockMultipartFile("audio", "answer.webm", contentType, bytes);
    }

    private Map<String, Object> lastUsage(long userId) {
        return jdbc.queryForMap(
                "SELECT stage, provider, success FROM llm_usage_logs WHERE user_id = ? ORDER BY id"
                        + " DESC LIMIT 1",
                userId);
    }

    private void usageRows(long userId, int count, boolean success, String stage) {
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Seoul")).withNano(0);
        for (int i = 0; i < count; i++) {
            jdbc.update(
                    "INSERT INTO llm_usage_logs (user_id, stage, provider, model, success,"
                            + " created_at) VALUES (?, ?, 'mock', 'mock', ?, ?)",
                    userId,
                    stage,
                    success,
                    now);
        }
    }

    @Test
    void AC59_AC63_녹음을_보내면_mock이_fixture_글과_서버가_잰_길이를_돌려주고_사용량_1행을_남긴다() throws Exception {
        Fixture f = done("tr1");

        // 브라우저 값(12.5)이 아니라 파일에서 잰 3초 (Codex 리뷰)
        send(f.questionId(), f.userId(), audio("audio/webm;codecs=opus", AUDIO), "12.5")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value(MockSpeechToTextClient.FIXTURE_TEXT))
                .andExpect(jsonPath("$.durationSeconds").value(3.0))
                .andExpect(jsonPath("$.sample").value(true));

        Map<String, Object> usage = lastUsage(f.userId());
        assertThat(usage.get("stage")).isEqualTo("transcription");
        assertThat(usage.get("provider")).isEqualTo("mock");
        assertThat(usage.get("success")).isEqualTo(true);
    }

    @Test
    void AC59_ogg_mp4_m4a도_받는다() throws Exception {
        Fixture f = done("tr2");

        send(f.questionId(), f.userId(), audio("audio/ogg", AudioSamples.oggOpus(3)), "3")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationSeconds").value(3.0));
        for (String type : new String[] {"audio/mp4", "audio/x-m4a", "audio/m4a"}) {
            send(f.questionId(), f.userId(), audio(type, AudioSamples.mp4Aac(3)), "3")
                    .andExpect(status().isOk());
        }
    }

    @Test
    void AC62_형식이_틀리거나_비었거나_길이가_범위_밖이면_SPEECH_400이고_사용량을_남기지_않는다() throws Exception {
        Fixture f = done("tr3");

        send(f.questionId(), f.userId(), audio("text/plain", AUDIO), "3")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SPEECH_400"));
        send(f.questionId(), f.userId(), audio("audio/webm", new byte[0]), "3")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SPEECH_400"));
        send(f.questionId(), f.userId(), null, "3")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SPEECH_400"));
        send(f.questionId(), f.userId(), audio("audio/webm", AUDIO), "180.5")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SPEECH_400"));
        send(f.questionId(), f.userId(), audio("audio/webm", AUDIO), "0")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SPEECH_400"));
        // 리뷰: 길이를 빼면 3분 검사를 건너뛰므로 필수다
        send(f.questionId(), f.userId(), audio("audio/webm", AUDIO), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SPEECH_400"));
        // 경계: 정확히 180초는 받는다
        send(f.questionId(), f.userId(), audio("audio/webm", AUDIO), "180")
                .andExpect(status().isOk());

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM llm_usage_logs WHERE user_id = ?",
                                Integer.class,
                                f.userId()))
                .isEqualTo(1);
    }

    @Test
    void AC62_10MB를_넘으면_SPEECH_413() throws Exception {
        Fixture f = done("tr4");

        send(f.questionId(), f.userId(), audio("audio/webm", new byte[10 * 1024 * 1024 + 1]), "3")
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.code").value("SPEECH_413"));
        send(
                        f.questionId(),
                        f.userId(),
                        audio("audio/webm", AudioSamples.padWebm(AUDIO, 10 * 1024 * 1024)),
                        "3")
                .andExpect(status().isOk());
    }

    @Test
    void AC62_오늘_성공_20회를_쓰면_SPEECH_429이고_실패와_다른_단계는_세지_않는다() throws Exception {
        Fixture f = done("tr5");
        usageRows(f.userId(), 19, true, "transcription");
        usageRows(f.userId(), 5, false, "transcription");
        usageRows(f.userId(), 5, true, "interview_feedback");

        send(f.questionId(), f.userId(), audio("audio/webm", AUDIO), "3")
                .andExpect(status().isOk());
        send(f.questionId(), f.userId(), audio("audio/webm", AUDIO), "3")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("SPEECH_429"))
                .andExpect(jsonPath("$.message").value(containsString("20회")));
    }

    @Test
    void AC66_서비스_하루_토큰_예산에_닿으면_503_LLM_001이고_받아쓰기_사용량을_남기지_않는다() throws Exception {
        Fixture f = done("tr9");
        // 오늘 유료 공급자 토큰 합이 예산(llm.budget.daily-tokens 기본 20,000,000)에 닿은 상태. 다른 테스트의 예산까지 막지 않게 끝나면
        // 지운다
        jdbc.update(
                "INSERT INTO llm_usage_logs (stage, provider, model, success, input_tokens,"
                        + " output_tokens, created_at) VALUES ('overview', 'openai',"
                        + " 'fr1e-budget', TRUE, 20000000, 0, ?)",
                LocalDateTime.now(ZoneId.of("Asia/Seoul")).withNano(0));
        try {
            send(f.questionId(), f.userId(), audio("audio/webm", AUDIO), "3")
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.code").value("LLM_001"));
        } finally {
            jdbc.update("DELETE FROM llm_usage_logs WHERE model = 'fr1e-budget'");
        }

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM llm_usage_logs WHERE user_id = ? AND stage ="
                                        + " 'transcription'",
                                Integer.class,
                                f.userId()))
                .isZero();
        // 예산이 풀리면 다시 받는다
        send(f.questionId(), f.userId(), audio("audio/webm", AUDIO), "3")
                .andExpect(status().isOk());
    }

    @Test
    void AC62_남의_질문_없는_질문_삭제된_분석은_404_토큰_없으면_401() throws Exception {
        Fixture f = done("tr6");
        long other = createUser("tr6o");

        send(f.questionId(), other, audio("audio/webm", AUDIO), "3")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INTERVIEW_404"));
        send(999_999_999L, f.userId(), audio("audio/webm", AUDIO), "3")
                .andExpect(status().isNotFound());
        jdbc.update("UPDATE analyses SET deleted_at = NOW() WHERE id = ?", f.analysisId());
        send(f.questionId(), f.userId(), audio("audio/webm", AUDIO), "3")
                .andExpect(status().isNotFound());
        send(f.questionId(), null, audio("audio/webm", AUDIO), "3")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void AC59_AC62_브라우저가_짧다고_보내도_실제_음성이_3분을_넘거나_읽을_수_없으면_SPEECH_400이고_공급자에_보내지_않는다()
            throws Exception {
        Fixture f = done("tr7");

        // Codex 리뷰: durationSeconds=1로 10MB 안의 긴 음성을 보내면 상한을 넘겨 공급자에 갔다
        send(f.questionId(), f.userId(), audio("audio/webm", AudioSamples.webmOpus(185)), "1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SPEECH_400"));
        send(f.questionId(), f.userId(), audio("audio/ogg", AudioSamples.oggOpus(200)), "1")
                .andExpect(status().isBadRequest());
        send(f.questionId(), f.userId(), audio("audio/mp4", AudioSamples.mp4Aac(200)), "1")
                .andExpect(status().isBadRequest());
        send(f.questionId(), f.userId(), audio("audio/webm", new byte[] {1, 2, 3}), "1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SPEECH_400"));
        // 3분에 멈춘 녹음의 마지막 패킷이 조금 넘치는 것은 받는다
        send(f.questionId(), f.userId(), audio("audio/webm", AudioSamples.webmOpus(180.5)), "180")
                .andExpect(status().isOk());

        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM llm_usage_logs WHERE user_id = ?",
                                Integer.class,
                                f.userId()))
                .isEqualTo(1);
    }
}
