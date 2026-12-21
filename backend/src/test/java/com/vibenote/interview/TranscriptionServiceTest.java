package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmUnavailableException;
import com.vibenote.llm.speech.SpeechProperties;
import com.vibenote.llm.speech.SpeechToTextClient;
import com.vibenote.llm.speech.Transcription;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

/** FR-1e AC62 받아쓰기 공급자 실패·공급자 없음은 SPEECH_502, 길이는 공급자 값이 우선 (단위, 가짜 클라이언트). */
class TranscriptionServiceTest {

    final InterviewMapper mapper = mock(InterviewMapper.class);
    final UserService userService = mock(UserService.class);
    final AiUsageService aiUsageService = mock(AiUsageService.class);
    final SpeechToTextClient client = mock(SpeechToTextClient.class);
    final User user = mock(User.class);
    final TranscriptionService service =
            new TranscriptionService(
                    mapper,
                    userService,
                    aiUsageService,
                    client,
                    new SpeechProperties(
                            "m", "ko", Duration.ofSeconds(5), 180, DataSize.ofMegabytes(10)));

    final MockMultipartFile audio =
            new MockMultipartFile("audio", "a.webm", "audio/webm", AudioSamples.webmOpus(4.2));

    @BeforeEach
    void setUp() {
        when(mapper.findQuestionTarget(5L, 3L)).thenReturn(Optional.of(new AnswerTarget(5, 6, 7)));
        when(userService.getActiveMember(3L)).thenReturn(user);
        when(client.enabled()).thenReturn(true);
    }

    @Test
    void AC62_공급자가_실패하면_SPEECH_502() {
        when(client.transcribe(any(), eq("webm"), eq(3L)))
                .thenThrow(new LlmUnavailableException("OpenAI 받아쓰기 500"));

        assertThatThrownBy(() -> service.transcribe(3L, 5L, audio, 4.0))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SPEECH_502));
        verify(aiUsageService).checkAvailable(user, AiLimitKind.SPEECH);
    }

    @Test
    void AC62_공급자가_없으면_한도를_보지_않고_SPEECH_502() {
        when(client.enabled()).thenReturn(false);

        assertThatThrownBy(() -> service.transcribe(3L, 5L, audio, 4.0))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SPEECH_502));
        verify(client, never()).transcribe(any(), any(), anyLong());
        verify(aiUsageService, never()).checkAvailable(any(), any());
    }

    @Test
    void AC59_공급자가_길이를_알려_주면_그_값을_쓰고_없으면_서버가_잰_길이를_쓴다() {
        when(client.transcribe(any(), eq("webm"), eq(3L))).thenReturn(new Transcription("글", 9.0));
        assertThat(service.transcribe(3L, 5L, audio, 4.0).durationSeconds()).isEqualTo(9.0);

        when(client.transcribe(any(), eq("webm"), eq(3L))).thenReturn(new Transcription("글", null));
        assertThat(service.transcribe(3L, 5L, audio, 99.0).durationSeconds()).isEqualTo(4.2);
    }

    @Test
    void AC59_실제_길이가_상한에_1초를_더한_값을_넘으면_공급자를_부르지_않고_SPEECH_400() {
        MockMultipartFile tooLong =
                new MockMultipartFile(
                        "audio", "a.webm", "audio/webm", AudioSamples.webmOpus(181.2));

        assertThatThrownBy(() -> service.transcribe(3L, 5L, tooLong, 1.0))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SPEECH_400));
        verify(client, never()).transcribe(any(), any(), anyLong());
        verify(aiUsageService, never()).checkAvailable(any(), any());
    }
}
