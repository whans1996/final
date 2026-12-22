package com.vibenote.llm.speech;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/**
 * 받아쓰기 설정 ({@code speech.*}, FR-1e AC59·AC62). 공급자 키·주소는 {@code llm.openai.*}를 같이 쓴다.
 *
 * @param model OpenAI 받아쓰기 모델 (기본 {@code gpt-4o-mini-transcribe}. {@code whisper-1}은 종료 예정이라 쓰지
 *     않는다, spec 9절)
 * @param language 받아쓸 언어 (ISO-639-1)
 * @param timeout 응답 대기 시간
 * @param maxSeconds 녹음 길이 상한(초). 넘으면 {@code SPEECH_400}
 * @param maxSize 파일 크기 상한. 넘으면 {@code SPEECH_413} ({@code spring.servlet.multipart.max-file-size}와
 *     같게 둔다)
 */
@ConfigurationProperties("speech")
public record SpeechProperties(
        @DefaultValue("gpt-4o-mini-transcribe") String model,
        @DefaultValue("ko") String language,
        @DefaultValue("60s") Duration timeout,
        @DefaultValue("180") int maxSeconds,
        @DefaultValue("10MB") DataSize maxSize) {}
