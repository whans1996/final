package com.vibenote.concept.track;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 개념 카드 트랙 (UX-7 AC74). SQL: resources/mapper/concept/ConceptTrackMapper.xml */
@Mapper
public interface ConceptTrackMapper {

    /** 트랙 목록 (sort_order 순). userId가 null이면 readCount는 0 */
    List<ConceptTrackRow> findAll(@Param("userId") Long userId);

    Optional<ConceptTrackRow> findByKey(@Param("key") String key, @Param("userId") Long userId);

    /** 트랙의 공개 카드 (읽는 순서). userId가 null이면 read는 모두 false */
    List<ConceptTrackCardRow> findCards(@Param("key") String key, @Param("userId") Long userId);
}
