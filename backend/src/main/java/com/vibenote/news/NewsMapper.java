package com.vibenote.news;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface NewsMapper {

    /** 같은 링크가 이미 있으면 넣지 않는다 (AC74). 넣은 행 수. */
    int insertIgnore(@Param("n") FetchedNews news);

    /** 개념을 아직 안 붙인 글, 최신순. */
    List<NewsItem> findUntagged(@Param("limit") int limit);

    int updateConceptKeys(@Param("id") long id, @Param("keys") List<String> keys);

    /** 최신순(발행 시각, 없으면 수집 시각). */
    List<NewsItem> findLatest(@Param("limit") int limit);

    /** 회원의 지우지 않은 완료 분석에 나온 개념 카드와 그 카드가 나온 가장 최근 분석. */
    List<MyConcept> findMyConcepts(@Param("userId") long userId);

    /** 내 분석에 나온 개념 하나. */
    record MyConcept(long conceptId, long analysisId) {}
}
