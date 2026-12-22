package com.vibenote.coverletter;

import com.vibenote.interview.CoverLetterSentenceSource;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 자소서 질문이 나온 문장 글 (FR-1f AC68). 면접 답 대조가 쓴다. {@code cover_letter_checks}는 이 패키지의 Mapper로만 읽는다 (R5).
 */
@Component
class CoverLetterSentenceReader implements CoverLetterSentenceSource {

    private final CoverLetterMapper mapper;

    CoverLetterSentenceReader(CoverLetterMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> sentence(long coverLetterId, int sentenceNo) {
        return mapper.findById(coverLetterId)
                .filter(c -> c.getResult() != null && c.getResult().sentences() != null)
                .flatMap(
                        c ->
                                c.getResult().sentences().stream()
                                        .filter(s -> s.no() == sentenceNo)
                                        .findFirst()
                                        .map(s -> CoverLetterQuestionPrompts.text(c, s)))
                .filter(text -> text != null && !text.isBlank());
    }
}
