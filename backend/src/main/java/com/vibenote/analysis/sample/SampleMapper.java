package com.vibenote.analysis.sample;

import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * SQL: resources/mapper/analysis/SampleMapper.xml. 샘플은 공개·DONE·미삭제·주인 ACTIVE 분석만 (WP-4 AC14·AC15).
 */
@Mapper
public interface SampleMapper {

    /** 조건을 만족하는 샘플 (순서는 서비스가 설정 순서로 맞춘다). ids가 비면 부르지 않는다. */
    List<SampleSummary> findSamples(@Param("ids") Collection<Long> ids);

    /** 조건을 만족하고 퀴즈가 READY인 샘플의 문항 (문항 id 순). 아니면 빈 목록. */
    List<SampleQuestion> findQuizQuestions(long analysisId);
}
