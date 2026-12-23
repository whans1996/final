package com.vibenote.llm.speech;

import com.vibenote.llm.LlmUsageLog;
import com.vibenote.llm.LlmUsageLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 기본 mock (AC63, 규칙 6). 실제 호출 없이 고정 글을 돌려주고, 하루 한도 테스트가 실제와 같게 돌도록 공급자 {@code mock} 사용량 행을 남긴다 (서비스
 * 토큰 예산은 mock 행을 세지 않는다).
 */
public class MockSpeechToTextClient implements SpeechToTextClient {

    private static final Logger log = LoggerFactory.getLogger(MockSpeechToTextClient.class);

    /** fixture 글. 군말("음", "이제")을 넣어 전달력 규칙(AC61)을 mock으로도 볼 수 있게 한다. 평가 데이터가 아니다 (규칙 11). */
    public static final String FIXTURE_TEXT =
            "음 TodoController가 요청을 받으면 이제 TodoService에 넘기고, 서비스가 저장소를 불러 할 일을 저장합니다.";

    /** fixture 음성 길이(초). 브라우저가 잰 값이 있으면 호출부가 그 값을 쓴다. */
    static final Double FIXTURE_DURATION = null;

    private final LlmUsageLogMapper usageLogMapper;

    public MockSpeechToTextClient(LlmUsageLogMapper usageLogMapper) {
        this.usageLogMapper = usageLogMapper;
    }

    @Override
    public boolean enabled() {
        return true;
    }

    @Override
    public boolean sample() {
        return true;
    }

    @Override
    public Transcription transcribe(byte[] audio, String format, String hint, long userId) {
        try {
            usageLogMapper.insert(
                    new LlmUsageLog(
                            userId, null, USAGE_STAGE, "mock", "mock", 0, 0, 0, true, null));
        } catch (RuntimeException e) {
            log.warn("llm_usage_logs 기록 실패 (받아쓰기 mock): {}", e.getClass().getSimpleName());
        }
        return new Transcription(FIXTURE_TEXT, FIXTURE_DURATION);
    }
}
