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

    /**
     * 샘플의 흐름 하나의 확인 문항 (UX-17 AC41, 단계 순). 단계 파일이 모두 보이는 파일(선별 파일과 openFileIds)인 흐름만 주고(UX-8a
     * AC11), 글에 보이지 않는 파일 이름이 든 문항은 뺀다.
     *
     * @param openFileIds 선별 밖이지만 여는 파일 ({@link SampleFlowFiles}). 비어도 된다
     */
    List<SampleQuestion> findFlowQuestions(
            @Param("analysisId") long analysisId,
            @Param("unitId") long unitId,
            @Param("openFileIds") Collection<Long> openFileIds);

    /** 조건을 만족하는 샘플에서 코드가 고른 다 만든 흐름이 지나는 파일 ID (UX-17 AC42). 분석이 공개·DONE이 아니면 빈 목록. */
    List<Long> findFlowFileIds(long analysisId);
}
