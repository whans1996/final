package com.vibenote.llm.speech;

/**
 * 받아쓰기 결과.
 *
 * @param text 받아쓴 글 (앞뒤 공백 제거)
 * @param durationSeconds 공급자가 알려 준 음성 길이(초). 모르면 null이고 호출부가 브라우저가 잰 값을 쓴다
 */
public record Transcription(String text, Double durationSeconds) {}
