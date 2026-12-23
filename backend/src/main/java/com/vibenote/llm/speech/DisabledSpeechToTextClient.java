package com.vibenote.llm.speech;

import com.vibenote.llm.LlmUnavailableException;

/** mock이 아닌데 OpenAI 키가 없을 때. 호출부는 {@link #enabled()}를 보고 {@code SPEECH_502}로 답한다. */
public class DisabledSpeechToTextClient implements SpeechToTextClient {

    @Override
    public boolean enabled() {
        return false;
    }

    @Override
    public Transcription transcribe(byte[] audio, String format, String hint, long userId) {
        throw new LlmUnavailableException("받아쓰기 공급자 없음");
    }
}
