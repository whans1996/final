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

    static final byte[] AUDIO = {26, 69, -33, -93, 1, 2, 3, 4};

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
    void AC59_AC63_녹음을_보내면_mock이_fixture_글과_브라우저가_잰_길이를_돌려주고_사용량_1행을_남긴다() throws Exception {
        Fixture f = done("tr1");

        send(f.questionId(), f.userId(), audio("audio/webm;codecs=opus", AUDIO), "12.5")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value(MockSpeechToTextClient.FIXTURE_TEXT))
                .andExpect(jsonPath("$.durationSeconds").value(12.5));

        Map<String, Object> usage = lastUsage(f.userId());
        assertThat(usage.get("stage")).isEqualTo("transcription");
        assertThat(usage.get("provider")).isEqualTo("mock");
        assertThat(usage.get("success")).isEqualTo(true);
    }

    @Test
    void AC59_ogg_mp4_m4a도_받는다() throws Exception {
        Fixture f = done("tr2");

        for (String type : new String[] {"audio/ogg", "audio/mp4", "audio/x-m4a", "audio/m4a"}) {
            send(f.questionId(), f.userId(), audio(type, AUDIO), "3").andExpect(status().isOk());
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
        send(f.questionId(), f.userId(), audio("audio/webm", new byte[10 * 1024 * 1024]), "3")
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
}
