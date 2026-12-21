package com.vibenote.analysis.flow.unit;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 흐름 대상 {@code self_explanations} (UX-8a AC15·AC16). SQL:
 * resources/mapper/analysis/FlowSelfExplanationMapper.xml. 하루 한도 세기·실패 기록·시작 시각·지우기·분석 삭제 정리는 카드·파일
 * 단위 매퍼가 표 전체로 한다.
 */
@Mapper
public interface FlowSelfExplanationMapper {

    void insert(FlowSelfExplanation explanation);

    Optional<FlowSelfExplanation> findById(@Param("id") long id);

    /** 그 흐름의 내 설명, 지운 것 빼고 최근 순. */
    List<FlowSelfExplanation> findByUnit(
            @Param("unitId") long unitId, @Param("userId") long userId, @Param("limit") int limit);

    /** 첨삭에 쓸 단계 파일 원문. */
    List<FileContent> findContents(
            @Param("analysisId") long analysisId, @Param("fileIds") Collection<Long> fileIds);

    int complete(
            @Param("id") long id,
            @Param("result") FlowSelfExplanationResult result,
            @Param("passed") boolean passed,
            @Param("now") LocalDateTime now);

    record FileContent(long id, String path, String content) {}
}
