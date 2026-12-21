package com.vibenote.analysis.flow.unit;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 흐름 단원 저장·진행 조회 (UX-8a). SQL은 {@code mapper/analysis/FlowUnitMapper.xml}. */
@Mapper
public interface FlowUnitMapper {

    List<FlowUnitRow> findUnits(long analysisId);

    Optional<FlowUnitRow> findUnit(
            @Param("analysisId") long analysisId, @Param("unitId") long unitId);

    void insertUnit(@Param("u") NewFlowUnit unit);

    int deleteUnits(long analysisId);

    /** 분석 삭제(soft delete) 때 단계·한 줄 설명을 비운다. 행은 흐름 문항의 풀이 기록(FK)을 지키려고 남긴다. */
    int clearUnits(long analysisId);

    int markRead(
            @Param("userId") long userId,
            @Param("unitId") long unitId,
            @Param("now") LocalDateTime now);

    int unmarkRead(@Param("userId") long userId, @Param("unitId") long unitId);

    List<Long> findReadUnitIds(@Param("analysisId") long analysisId, @Param("userId") long userId);

    /** unitId가 null이면 분석의 모든 흐름 문항. userId가 null이면 마지막 결과 없이. */
    List<FlowCheckRow> findChecks(
            @Param("analysisId") long analysisId,
            @Param("unitId") Long unitId,
            @Param("userId") Long userId);

    /** unitId가 null이면 분석의 모든 흐름 면접 질문. userId가 null이면 답 없이. */
    List<FlowInterviewRow> findInterview(
            @Param("analysisId") long analysisId,
            @Param("unitId") Long unitId,
            @Param("userId") Long userId);

    Optional<String> findProjectName(long analysisId);

    List<Long> findExplainedUnitIds(
            @Param("analysisId") long analysisId, @Param("userId") long userId);
}
