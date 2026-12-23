package com.vibenote.job;

import com.vibenote.job.domain.ConceptUnitLink;
import com.vibenote.job.domain.LearnedLink;
import com.vibenote.job.domain.StationRow;
import com.vibenote.job.domain.SubClassCount;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/job/JobMapper.xml. 직무 (WP-8). 읽기만 한다. */
@Mapper
public interface JobMapper {

    /** 세분류별 능력단위 수. */
    List<SubClassCount> countUnitsBySubClass();

    /**
     * 그 세분류의 능력단위 전부와 {@code related} 능력단위마다 연결 공개 카드 수와 내 학습 집계 (AC5). 만나지 않은 능력단위도 행이 있다. 정렬하지
     * 않는다.
     */
    List<StationRow> findStations(
            @Param("userId") long userId,
            @Param("subClass") String subClass,
            @Param("related") Collection<String> related);

    /** 내가 만난 공개 카드 × 연결 능력단위 (AC12). */
    List<LearnedLink> findLearnedLinks(@Param("userId") long userId);

    /** 내 DONE·미삭제 분석들의 공개 카드 × 연결 능력단위 (AC12). 같은 행은 한 번. */
    List<ConceptUnitLink> findMyAnalysisConceptLinks(@Param("userId") long userId);

    /** 그 분석들의 공개 카드 × 연결 능력단위 (AC14). 같은 행은 한 번. {@code analysisIds}는 비어 있으면 안 된다. */
    List<ConceptUnitLink> findAnalysisConceptLinks(
            @Param("analysisIds") Collection<Long> analysisIds);

    /** 그 카드들의 연결 능력단위 (AC9). {@code conceptIds}는 비어 있으면 안 된다. */
    List<ConceptUnitLink> findConceptLinks(@Param("conceptIds") Collection<Long> conceptIds);
}
