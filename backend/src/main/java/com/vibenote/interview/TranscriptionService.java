package com.vibenote.interview;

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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 면접 음성 답 받아쓰기 (FR-1e AC59·AC62·AC63). 판단 순서: 400(파일·형식·길이) → 413(크기) → 404(질문) → 502(공급자 없음) →
 * 503·429(비상 스위치·하루 한도) → 받아쓰기 → 502(공급자 실패, 횟수 차감 없음).
 *
 * <p>음성은 요청 메모리에서만 읽어 공급자에 넘기고 저장·로그하지 않는다 (multipart 파트도 {@code
 * spring.servlet.multipart.file-size-threshold}로 디스크에 쓰지 않는다). 공급자 호출은 트랜잭션 밖에서 한다. 하루 한도는 성공 행이
 * 공급자 호출 뒤에 남으므로, 같은 회원의 받아쓰기는 이 서버 안에서 한 번에 하나씩 돌려 동시에 한도를 넘지 못하게 한다 (서버 1대 배포).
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
    private final Map<Long, ReentrantLock> userLocks = new ConcurrentHashMap<>();

    public TranscriptionService(
            InterviewMapper mapper,
            UserService userService,
            AiUsageService aiUsageService,
            SpeechToTextClient client,
            SpeechProperties properties) {
        this.mapper = mapper;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.client = client;
        this.properties = properties;
    }

    /**
     * @param durationSeconds 브라우저가 잰 녹음 길이(초). 필수, 0 초과·{@code speech.max-seconds} 이하. 상한을 지키는 것은 이
     *     값이 아니라 서버가 파일에서 잰 실제 길이({@link AudioDuration})다
     */
    public TranscriptionResponse transcribe(
            long userId, long questionId, MultipartFile audio, Double durationSeconds) {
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
        mapper.findQuestionTarget(questionId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERVIEW_404));
        if (!client.enabled()) {
            throw new BusinessException(ErrorCode.SPEECH_502);
        }
        byte[] bytes = read(audio);
        // AC59: 브라우저 값은 믿을 수 없어 공급자에 보내기 전에 실제 길이를 잰다 (Codex 리뷰)
        double measured =
                AudioDuration.seconds(bytes, format)
                        .orElseThrow(() -> new BusinessException(ErrorCode.SPEECH_400));
        if (measured > properties.maxSeconds() + LENGTH_TOLERANCE_SECONDS) {
            throw new BusinessException(ErrorCode.SPEECH_400);
        }
        ReentrantLock lock = userLocks.computeIfAbsent(userId, id -> new ReentrantLock());
        lock.lock();
        Transcription result;
        try {
            aiUsageService.checkAvailable(userService.getActiveMember(userId), AiLimitKind.SPEECH);
            result = client.transcribe(bytes, format, userId);
        } catch (LlmUnavailableException e) {
            log.warn("받아쓰기 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.SPEECH_502);
        } finally {
            lock.unlock();
        }
        Double duration =
                result.durationSeconds() != null ? result.durationSeconds() : round1(measured);
        return new TranscriptionResponse(result.text(), duration);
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
