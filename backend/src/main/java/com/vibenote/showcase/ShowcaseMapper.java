package com.vibenote.showcase;

import com.vibenote.showcase.domain.PublicAnalysisRow;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/showcase/ShowcaseMapper.xml (WP-13a U8·P14, B). */
@Mapper
public interface ShowcaseMapper {

    /** 공개 분석 최신순. keyword는 {@code !}로 이스케이프된 값이고, null인 조건은 걸지 않는다. */
    List<PublicAnalysisRow> findPublic(
            @Param("userId") Long userId,
            @Param("keyword") String keyword,
            @Param("size") int size,
            @Param("offset") long offset);

    long countPublic(@Param("userId") Long userId, @Param("keyword") String keyword);
}
