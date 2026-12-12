package com.vibenote.quiz;

import com.vibenote.quiz.dto.QuizMoreRequest;

/**
 * 퀴즈 재생성 요청이 커밋되면 실행기에 넘긴다 (L-1a AC5, {@link QuizRegenerationLauncher}). {@code count}·{@code
 * difficulty}는 READY 퀴즈에 문항을 덧붙일 때 쓴다 (WP-7 AC20).
 */
public record QuizRegenerationRequestedEvent(
        long analysisId, int count, QuizDifficulty difficulty) {

    public QuizRegenerationRequestedEvent(long analysisId) {
        this(analysisId, QuizMoreRequest.DEFAULT_COUNT, QuizDifficulty.NORMAL);
    }
}
