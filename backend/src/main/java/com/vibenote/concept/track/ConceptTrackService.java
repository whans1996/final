package com.vibenote.concept.track;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.track.dto.ConceptTrackCardResponse;
import com.vibenote.concept.track.dto.ConceptTrackDetailResponse;
import com.vibenote.concept.track.dto.ConceptTrackSummaryResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 개념 카드 트랙 목록·상세 (UX-7 AC74). 트랙 정의는 시드(R__seed_tracks.sql)만 만들고, 공개(PUBLISHED) 카드만 센다. 내 진행은 학습 기록
 * {@code learning_reads}에 한 번이라도 읽은 카드 수다.
 */
@Service
@Transactional(readOnly = true)
public class ConceptTrackService {

    private final ConceptTrackMapper mapper;

    public ConceptTrackService(ConceptTrackMapper mapper) {
        this.mapper = mapper;
    }

    public List<ConceptTrackSummaryResponse> list(Long userId) {
        return mapper.findAll(userId).stream().map(ConceptTrackSummaryResponse::from).toList();
    }

    public ConceptTrackDetailResponse get(String key, Long userId) {
        ConceptTrackRow track =
                mapper.findByKey(key, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.CONCEPT_007));
        List<ConceptTrackCardResponse> cards =
                mapper.findCards(key, userId).stream().map(ConceptTrackCardResponse::from).toList();
        Long nextConceptId =
                cards.stream()
                        .filter(c -> !c.read())
                        .map(ConceptTrackCardResponse::id)
                        .findFirst()
                        .orElse(null);
        return ConceptTrackDetailResponse.of(track, cards, nextConceptId);
    }
}
