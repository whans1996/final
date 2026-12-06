package com.vibenote.concept.note;

import com.vibenote.concept.note.domain.ConceptNote;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/concept/ConceptNoteMapper.xml (WP-13a I8). */
@Mapper
public interface ConceptNoteMapper {

    /** 없으면 null. */
    ConceptNote find(@Param("userId") long userId, @Param("conceptId") long conceptId);

    /** 없으면 만들고 있으면 내용·updated_at을 바꾼다 (created_at은 처음 값 그대로). */
    void upsert(
            @Param("userId") long userId,
            @Param("conceptId") long conceptId,
            @Param("content") String content,
            @Param("now") LocalDateTime now);

    void delete(@Param("userId") long userId, @Param("conceptId") long conceptId);

    /** 회원의 메모를 모두 지운다 (탈퇴, AC7). */
    void deleteAllOf(@Param("userId") long userId);
}
