package com.vibenote.analysis.flow.unit;

import java.time.LocalDateTime;
import java.util.Collection;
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

    /**
     * 분석 삭제(soft delete) 때 단계·한 줄 설명을 비우고 만드는 중(PENDING)인 선택 단원을 FAILED로 둔다 (FR-1d). 행은 흐름 문항의 풀이
     * 기록(FK)을 지키려고 남긴다.
     */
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

    // ── FR-1d 선택 단원 ──

    int nextCustomNo(long analysisId);

    int countCustomSince(@Param("userId") long userId, @Param("since") LocalDateTime since);

    int failStaleCustom(@Param("userId") long userId, @Param("before") LocalDateTime before);

    List<CustomFile> findCustomFiles(
            @Param("analysisId") long analysisId, @Param("fileIds") Collection<Long> fileIds);

    List<Long> findModuleFileIds(
            @Param("analysisId") long analysisId,
            @Param("modulePath") String modulePath,
            @Param("prefix") String prefix,
            @Param("limit") int limit);

    int completeCustom(
            @Param("unitId") long unitId,
            @Param("title") String title,
            @Param("oneLine") String oneLine,
            @Param("steps") String steps,
            @Param("grounded") boolean grounded,
            @Param("promptVersion") String promptVersion,
            @Param("model") String model);

    int failCustom(long unitId);

    /** 분석에 퀴즈 행이 있는가 (선택 단원 확인 문항을 담을 곳, FR-1d). */
    boolean hasQuiz(long analysisId);

    /** 분석 행을 잠근다 (선택 단원 완료를 같은 분석의 다른 완료·삭제와 줄 세운다). 없으면 null. */
    Long lockAnalysis(long analysisId);

    /** 선택 단원에 고른 파일 (FR-1d). content는 키를 가린 원문. */
    record CustomFile(long id, String path, String layer, String content) {}
}
