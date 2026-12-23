package com.vibenote.interview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

/**
 * FR-1e AC62 받아쓰기 공급자 실패·공급자 없음은 SPEECH_502, 같은 회원의 겹친 요청은 SPEECH_409, 길이는 공급자 값이 우선 (단위, 가짜
 * 클라이언트).
 */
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
        when(client.transcribe(any(), eq("webm"), any(), eq(3L)))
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
        verify(client, never()).transcribe(any(), any(), any(), anyLong());
        verify(aiUsageService, never()).checkAvailable(any(), any());
    }

    @Test
    void AC62_같은_회원의_받아쓰기가_진행_중이면_기다리지_않고_SPEECH_409이고_끝나면_다시_받는다() throws Exception {
        // 하루 한도 직전(성공 19회)에 두 요청이 겹쳐도 공급자에는 하나만 간다: 한도 확인과 성공 행 사이에 다른 요청이 끼지 못한다
        CountDownLatch calling = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        when(client.transcribe(any(), eq("webm"), any(), eq(3L)))
                .thenAnswer(
                        invocation -> {
                            calling.countDown();
                            release.await(5, TimeUnit.SECONDS);
                            return new Transcription("글", 4.2);
                        });
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<TranscriptionResponse> first =
                    pool.submit(() -> service.transcribe(3L, 5L, audio, 4.0));
            assertThat(calling.await(5, TimeUnit.SECONDS)).isTrue();

            assertThatThrownBy(() -> service.transcribe(3L, 5L, audio, 4.0))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SPEECH_409));
            verify(client, times(1)).transcribe(any(), any(), any(), anyLong());
            verify(aiUsageService, times(1)).checkAvailable(user, AiLimitKind.SPEECH);

            release.countDown();
            assertThat(first.get(5, TimeUnit.SECONDS).text()).isEqualTo("글");
        } finally {
            release.countDown();
            pool.shutdownNow();
        }

        // 끝난 뒤에는 진행 중 표시가 지워져 다시 받는다
        assertThat(service.transcribe(3L, 5L, audio, 4.0).text()).isEqualTo("글");
    }

    @Test
    void AC62_다른_회원의_받아쓰기는_서로_막지_않는다() throws Exception {
        when(mapper.findQuestionTarget(8L, 4L)).thenReturn(Optional.of(new AnswerTarget(8, 6, 7)));
        when(userService.getActiveMember(4L)).thenReturn(user);
        CountDownLatch calling = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        when(client.transcribe(any(), eq("webm"), any(), eq(3L)))
                .thenAnswer(
                        invocation -> {
                            calling.countDown();
                            release.await(5, TimeUnit.SECONDS);
                            return new Transcription("앞", 4.2);
                        });
        when(client.transcribe(any(), eq("webm"), any(), eq(4L)))
                .thenReturn(new Transcription("뒤", 4.2));
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<TranscriptionResponse> first =
                    pool.submit(() -> service.transcribe(3L, 5L, audio, 4.0));
            assertThat(calling.await(5, TimeUnit.SECONDS)).isTrue();

            assertThat(service.transcribe(4L, 8L, audio, 4.0).text()).isEqualTo("뒤");

            release.countDown();
            assertThat(first.get(5, TimeUnit.SECONDS).text()).isEqualTo("앞");
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void AC62_실패로_끝나도_진행_중_표시를_지워_다음_요청을_받는다() {
        when(client.transcribe(any(), eq("webm"), any(), eq(3L)))
                .thenThrow(new LlmUnavailableException("OpenAI 받아쓰기 500"))
                .thenReturn(new Transcription("글", 4.2));

        assertThatThrownBy(() -> service.transcribe(3L, 5L, audio, 4.0))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SPEECH_502));
        assertThat(service.transcribe(3L, 5L, audio, 4.0).text()).isEqualTo("글");
    }

    @Test
    void AC66_비상_스위치나_하루_토큰_상한이면_공급자를_부르지_않고_LLM_001을_그대로_낸다() {
        doThrow(new BusinessException(ErrorCode.LLM_001))
                .when(aiUsageService)
                .checkAvailable(user, AiLimitKind.SPEECH);

        assertThatThrownBy(() -> service.transcribe(3L, 5L, audio, 4.0))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.LLM_001));
        verify(client, never()).transcribe(any(), any(), any(), anyLong());
    }

    @Test
    void AC59_공급자가_길이를_알려_주면_그_값을_쓰고_없으면_서버가_잰_길이를_쓴다() {
        when(client.transcribe(any(), eq("webm"), any(), eq(3L)))
                .thenReturn(new Transcription("글", 9.0));
        assertThat(service.transcribe(3L, 5L, audio, 4.0).durationSeconds()).isEqualTo(9.0);

        when(client.transcribe(any(), eq("webm"), any(), eq(3L)))
                .thenReturn(new Transcription("글", null));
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
        verify(client, never()).transcribe(any(), any(), any(), anyLong());
        verify(aiUsageService, never()).checkAvailable(any(), any());
    }

    @Test
    void UX17_코드_이름이나_질문의_일부로_짧게_답한_말은_지우지_않는다() {
        String hint =
                "개발자 면접 질문에 한국어로 답하는 녹음입니다. 코드 이름은 영어로 적습니다.\n"
                        + "질문: 토큰은 AuthController에서 만드나요?\n"
                        + "나올 수 있는 이름: AuthController, JwtTokenProvider";

        assertThat(TranscriptionHint.echoed(hint, "AuthController")).isFalse();
        assertThat(TranscriptionHint.echoed(hint, "AuthController에서")).isFalse();
        assertThat(TranscriptionHint.echoed(hint, "토큰은 AuthController에서 만드나요?")).isTrue();
        assertThat(TranscriptionHint.echoed(hint, "AuthController, JwtTokenProvider")).isTrue();
        assertThat(TranscriptionHint.echoed(hint, "개발자 면접 질문에 한국어로 답하는 녹음입니다.")).isTrue();
    }

    @Test
    void UX17_질문과_코드_이름을_도움_글로_보내고_도움_글을_그대로_돌려주면_빈_글로_본다() {
        InterviewQuestionRow question = new InterviewQuestionRow();
        question.setQuestion("로그인은 왜 AuthService에 두었나요?");
        question.setKeyPoints(new String[] {"BCrypt로 비밀번호를 비교한다"});
        question.setEvidence(
                new InterviewEvidence[] {
                    new InterviewEvidence(1, "src/main/java/a/AuthController.java", 1, 9)
                });
        when(mapper.findQuestion(5L)).thenReturn(Optional.of(question));
        when(client.transcribe(any(), any(), any(), anyLong()))
                .thenReturn(new Transcription("로그인은 왜 AuthService에 두었나요?", null))
                .thenReturn(new Transcription("책임을 나누려고요", null));

        assertThat(service.transcribe(3L, 5L, audio, 4.0).text()).isEmpty();
        assertThat(service.transcribe(3L, 5L, audio, 4.0).text()).isEqualTo("책임을 나누려고요");

        ArgumentCaptor<String> hint = ArgumentCaptor.forClass(String.class);
        verify(client, times(2)).transcribe(any(), any(), hint.capture(), anyLong());
        assertThat(hint.getValue())
                .contains("AuthController, AuthService, BCrypt")
                .doesNotContain("비밀번호를 비교");
    }
}
