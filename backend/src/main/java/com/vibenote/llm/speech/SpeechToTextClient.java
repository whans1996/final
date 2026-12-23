package com.vibenote.llm.speech;

/**
 * 음성을 글로 받아쓴다 (FR-1e AC59·AC63, docs/specs/FR-1-flow-redesign.md 0.3절 끝). LLM 단계가 아니라 {@link
 * com.vibenote.llm.EmbeddingClient}처럼 따로 둔다. 빈은 {@link SpeechConfig}가 하나만 만든다: {@code
 * llm.provider}가 mock이면 {@link MockSpeechToTextClient}, OpenAI 키가 있으면 {@link
 * OpenAiSpeechToTextClient}, 아니면 {@link DisabledSpeechToTextClient}.
 *
 * <p>호출마다 {@code llm_usage_logs}에 단계 {@link #USAGE_STAGE} 1행을 남긴다. 성공 행이 받아쓰기 하루 한도({@code
 * ai-limits.speech})가 되고, 유료 공급자 행의 토큰은 서비스 하루 토큰 예산({@link com.vibenote.llm.LlmBudget})에 들어간다
 * (AC66). 음성 바이트는 메모리에서만 다루고 디스크·로그에 남기지 않는다. {@code @Transactional} 안에서 부르지 않는다.
 */
public interface SpeechToTextClient {

    /** {@code llm_usage_logs.stage}. 생성 단계({@link com.vibenote.llm.LlmStage})와 따로 센다. */
    String USAGE_STAGE = "transcription";

    /** 실제로 부를 수 있는지. false면 {@link #transcribe}를 부르지 않는다. */
    boolean enabled();

    /** 실제로 듣지 않고 정해진 예시 글을 주는지 (mock). 화면이 "예시 글"이라고 알린다. */
    default boolean sample() {
        return false;
    }

    /**
     * @param audio 녹음 바이트 (10MB 이하, 호출부가 검사)
     * @param format 확장자 ({@code webm|ogg|mp4|m4a}). 공급자에 보내는 파일 이름이 된다
     * @param hint 받아쓰기를 돕는 글 (질문·나올 만한 코드 이름). 없으면 null
     * @param userId 사용량 기록용
     * @return 받아쓴 글. 실패하면 {@link com.vibenote.llm.LlmUnavailableException}
     */
    Transcription transcribe(byte[] audio, String format, String hint, long userId);
}
