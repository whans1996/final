package com.vibenote.coverletter;

import java.time.LocalDateTime;

/**
 * 자소서 면접 질문 만들기를 접수했다 (FR-1f AC67). 커밋 뒤 {@link CoverLetterQuestionLauncher}가 받는다.
 *
 * @param requestedAt 접수 시각. 늦게 끝난 옛 시도가 새 시도의 결과를 덮지 않게 저장할 때 대조한다
 */
record CoverLetterQuestionsRequestedEvent(long checkId, LocalDateTime requestedAt) {}
