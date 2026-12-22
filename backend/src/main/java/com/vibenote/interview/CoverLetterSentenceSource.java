package com.vibenote.interview;

import java.util.Optional;

/**
 * 자소서 질문이 나온 문장 글을 읽는다 (FR-1f AC68). 구현은 자소서 패키지에 있다 ({@code cover_letter_checks}는 그 패키지의 Mapper만
 * 읽는다, WP-9 R5).
 */
public interface CoverLetterSentenceSource {

    /**
     * @return 원문을 저장했으면 그 문장, 아니면 AI가 줄인 주장 요약. 기록이나 문장이 없으면 empty
     */
    Optional<String> sentence(long coverLetterId, int sentenceNo);
}
