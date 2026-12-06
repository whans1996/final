package com.vibenote.concept.note;

import com.vibenote.concept.ConceptQueryService;
import com.vibenote.concept.note.dto.ConceptNoteResponse;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 카드별 내 메모 (WP-13a I8). 본인 메모만 다루고, 공개(PUBLISHED) 카드가 아니면 CONCEPT_404다 (AC6). */
@Service
@Transactional
public class ConceptNoteService {

    private final ConceptNoteMapper noteMapper;
    private final ConceptQueryService conceptQueryService;
    private final Clock clock;

    public ConceptNoteService(
            ConceptNoteMapper noteMapper, ConceptQueryService conceptQueryService, Clock clock) {
        this.noteMapper = noteMapper;
        this.conceptQueryService = conceptQueryService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ConceptNoteResponse get(long conceptId, long userId) {
        conceptQueryService.getPublished(conceptId);
        return ConceptNoteResponse.from(noteMapper.find(userId, conceptId));
    }

    /** content는 앞뒤 공백을 뺀 1~2,000자다 (요청 검증). */
    public ConceptNoteResponse save(long conceptId, long userId, String content) {
        conceptQueryService.getPublished(conceptId);
        noteMapper.upsert(userId, conceptId, content, LocalDateTime.now(clock));
        return ConceptNoteResponse.from(noteMapper.find(userId, conceptId));
    }

    /** 메모가 없어도 성공이다 (AC5). */
    public void delete(long conceptId, long userId) {
        conceptQueryService.getPublished(conceptId);
        noteMapper.delete(userId, conceptId);
    }

    /** 탈퇴한 회원의 메모를 모두 지운다. 탈퇴 트랜잭션에 참여한다 (AC7). */
    public void removeAllOf(long userId) {
        noteMapper.deleteAllOf(userId);
    }
}
