package com.vibenote.interview;

import com.vibenote.analysis.flow.unit.FlowUnitService;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmUnavailableException;
import com.vibenote.llm.speech.SpeechProperties;
import com.vibenote.llm.speech.SpeechToTextClient;
import com.vibenote.llm.speech.Transcription;
import com.vibenote.user.UserService;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 면접 음성 답 받아쓰기 (FR-1e AC59·AC62·AC63). 판단 순서: 400(파일·형식·보낸 길이) → 413(크기) → 404(질문) → 502(공급자 없음) →
 * 409(같은 회원의 받아쓰기가 진행 중) → 400(실제 길이) → 503·429(비상 스위치·하루 한도) → 받아쓰기 → 502(공급자 실패, 횟수 차감 없음).
 *
 * <p>음성은 요청 메모리에서만 읽어 공급자에 넘기고 저장·로그하지 않는다 (multipart 파트도 {@code
 * spring.servlet.multipart.file-size-threshold}로 디스크에 쓰지 않는다). 공급자 호출은 트랜잭션 밖에서 한다.
 *
 * <p>하루 한도는 성공 행이 공급자 호출 뒤에 남으므로, 같은 회원의 받아쓰기는 한 번에 하나만 받아 동시에 한도를 넘지 못하게 한다. 겹친 요청은 기다리게 하지 않고 바로
 * {@code SPEECH_409}로 돌려보낸다 (기다리면 요청마다 스레드와 음성 버퍼를 공급자 타임아웃까지 잡는다, #594). 진행 중 표시는 이 JVM 안에만 있다:
 * {@code AiUsageService}의 회원 행 잠금과 달리 서버가 여러 대면 서버마다 하나씩 통과한다 (지금 배포는 서버 1대).
 */
@Service
public class TranscriptionService {

    private static final Logger log = LoggerFactory.getLogger(TranscriptionService.class);

    /** 받는 형식 (MIME 기본형 → 공급자에 보낼 확장자). 브라우저 MediaRecorder: 크롬 webm, 파이어폭스 ogg, 사파리 mp4. */
    static final Map<String, String> FORMATS =
            Map.of(
                    "audio/webm", "webm",
                    "audio/ogg", "ogg",
                    "audio/mp4", "mp4",
                    "audio/m4a", "m4a",
                    "audio/x-m4a", "m4a");

    private final InterviewMapper mapper;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final SpeechToTextClient client;
    private final SpeechProperties properties;
    private final FlowUnitService flowUnitService;

    /** 받아쓰기가 진행 중인 회원. 끝나면(성공·실패 모두) 지워 항목이 쌓이지 않는다. */
    private final Set<Long> inFlight = ConcurrentHashMap.newKeySet();

    public TranscriptionService(
            InterviewMapper mapper,
            UserService userService,
            AiUsageService aiUsageService,
            SpeechToTextClient client,
            SpeechProperties properties,
            FlowUnitService flowUnitService) {
        this.mapper = mapper;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.client = client;
        this.properties = properties;
        this.flowUnitService = flowUnitService;
    }

    /**
     * @param durationSeconds 브라우저가 잰 녹음 길이(초). 필수, 0 초과·{@code speech.max-seconds} 이하. 상한을 지키는 것은 이
     *     값이 아니라 서버가 파일에서 잰 실제 길이({@link AudioDuration})다
     */
    public TranscriptionResponse transcribe(
            long userId, long questionId, MultipartFile audio, Double durationSeconds) {
        return transcribe(
                userId,
                audio,
                durationSeconds,
                () -> {
                    mapper.findQuestionTarget(questionId, userId)
                            .orElseThrow(() -> new BusinessException(ErrorCode.INTERVIEW_404));
                    return mapper.findQuestion(questionId).map(TranscriptionHint::of).orElse(null);
                });
    }

    /** 흐름 "내 말로" 단계의 녹음 (UX-17 AC32). 한도·형식·길이 규칙은 면접 답과 같다. */
    public TranscriptionResponse transcribeFlow(
            long userId,
            long analysisId,
            long unitId,
            MultipartFile audio,
            Double durationSeconds) {
        return transcribe(
                userId,
                audio,
                durationSeconds,
                () ->
                        TranscriptionHint.of(
                                flowUnitService.explainablePaths(userId, analysisId, unitId),
                                null));
    }

    /**
     * @param target 받아쓸 대상이 내 것인지 확인하고 도움 글을 준다 (없으면 null)
     */
    private TranscriptionResponse transcribe(
            long userId, MultipartFile audio, Double durationSeconds, Supplier<String> target) {
        if (audio == null || audio.isEmpty()) {
            throw new BusinessException(ErrorCode.SPEECH_400);
        }
        String format = format(audio.getContentType());
        if (durationSeconds == null
                || !(durationSeconds > 0)
                || durationSeconds > properties.maxSeconds()) {
            throw new BusinessException(ErrorCode.SPEECH_400);
        }
        if (audio.getSize() > properties.maxSize().toBytes()) {
            throw new BusinessException(ErrorCode.SPEECH_413);
        }
        String hint = target.get();
        if (!client.enabled()) {
            throw new BusinessException(ErrorCode.SPEECH_502);
        }
        if (!inFlight.add(userId)) {
            throw new BusinessException(ErrorCode.SPEECH_409);
        }
        try {
            byte[] bytes = read(audio);
            // AC59: 브라우저 값은 믿을 수 없어 공급자에 보내기 전에 실제 길이를 잰다 (Codex 리뷰)
            double measured =
                    AudioDuration.seconds(bytes, format)
                            .orElseThrow(() -> new BusinessException(ErrorCode.SPEECH_400));
            if (measured > properties.maxSeconds() + LENGTH_TOLERANCE_SECONDS) {
                throw new BusinessException(ErrorCode.SPEECH_400);
            }
            aiUsageService.checkAvailable(userService.getActiveMember(userId), AiLimitKind.SPEECH);
            Transcription result = client.transcribe(bytes, format, hint, userId);
            Double duration =
                    result.durationSeconds() != null ? result.durationSeconds() : round1(measured);
            // 말소리가 없으면 모델이 도움 글을 그대로 돌려주기도 한다. 하지 않은 말을 답으로 넣지 않는다
            String text = TranscriptionHint.echoed(hint, result.text()) ? "" : result.text();
            return new TranscriptionResponse(text, duration, client.sample());
        } catch (LlmUnavailableException e) {
            log.warn("받아쓰기 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.SPEECH_502);
        } finally {
            inFlight.remove(userId);
        }
    }

    /** {@code audio/webm;codecs=opus}처럼 매개변수가 붙어도 기본형으로 본다. 모르는 형식은 {@code SPEECH_400}. */
    static String format(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            throw new BusinessException(ErrorCode.SPEECH_400);
        }
        try {
            MediaType type = MediaType.parseMediaType(contentType);
            String base = (type.getType() + "/" + type.getSubtype()).toLowerCase(Locale.ROOT);
            String format = FORMATS.get(base);
            if (format == null) {
                throw new BusinessException(ErrorCode.SPEECH_400);
            }
            return format;
        } catch (InvalidMediaTypeException e) {
            throw new BusinessException(ErrorCode.SPEECH_400);
        }
    }

    /** 브라우저가 3분에 멈춰도 마지막 패킷이 조금 넘칠 수 있어 1초까지 봐준다. */
    static final double LENGTH_TOLERANCE_SECONDS = 1.0;

    private static double round1(double seconds) {
        return Math.round(seconds * 10) / 10.0;
    }

    private static byte[] read(MultipartFile audio) {
        try {
            return audio.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.SPEECH_400);
        }
    }
}
