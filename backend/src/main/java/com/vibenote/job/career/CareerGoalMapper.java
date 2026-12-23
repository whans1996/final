package com.vibenote.job.career;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/job/CareerGoalMapper.xml. 취업 목표·직무 준비도 (UX-7 AC81~AC86). */
@Mapper
public interface CareerGoalMapper {

    Optional<CareerGoal> findByUserId(@Param("userId") long userId);

    /** 없으면 넣고 있으면 바꾼다. */
    void upsert(
            @Param("userId") long userId,
            @Param("jobRole") String jobRole,
            @Param("company") String company,
            @Param("postingText") String postingText);

    /** 목표 회사·공고 본문만 지운다 (직무는 남는다). */
    int clearPosting(@Param("userId") long userId);

    int deleteByUserId(@Param("userId") long userId);

    /** 공개 카드 전부의 id·이름 (공고 키워드 사전). */
    List<ConceptNameRow> findPublishedConceptNames();

    /** 트랙들의 공개 카드 (트랙 키 → 트랙 안 순서). */
    List<TrackCardRow> findTrackCards(@Param("trackKeys") Collection<String> trackKeys);

    /** 이 카드들 중 삭제하지 않은 내 DONE 분석에 숨기지 않은 개념으로 걸린 것 (내 코드에 있음). */
    List<Long> findProvenConceptIds(
            @Param("userId") long userId, @Param("conceptIds") Collection<Long> conceptIds);

    /** 이 카드들 중 내가 읽은 것 (learning_reads). */
    List<Long> findReadConceptIds(
            @Param("userId") long userId, @Param("conceptIds") Collection<Long> conceptIds);
}
