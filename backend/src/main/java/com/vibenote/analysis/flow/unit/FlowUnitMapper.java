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

    /** ROUTE 단원을 지운다. {@code keepIds}는 남긴다 (문항 풀이·면접 답이 CASCADE로 사라지지 않게). */
    int deleteUnits(
            @Param("analysisId") long analysisId, @Param("keepIds") Collection<Long> keepIds);

    /** 초안까지 저장된 ROUTE 단원 (번호순). */
    List<CompletedUnit> findCompletedRouteUnits(long analysisId);

    /**
     * 이 분석의 ROUTE 단원에 달린 흐름 설명과 그 단원의 method·path (이슈 581). 다시 만들기 전에 읽어 둔다: 단원을 지우면 {@code
     * flow_unit_id}가 SET NULL이 되어 어느 경로의 설명이었는지 알 수 없다.
     */
    List<ExplanationLink> findRouteExplanationLinks(long analysisId);

    /** 다시 만들기로 끊긴(NULL) 흐름 설명을 새 단원에 잇는다 (이슈 581). */
    int relinkExplanations(@Param("unitId") long unitId, @Param("ids") Collection<Long> ids);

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

    int failInterruptedCustom();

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

    /** 흐름 설명 행(id)과 그 설명이 달린 ROUTE 단원의 method·path (이슈 581). */
    record ExplanationLink(long id, String method, String path) {}

    /**
     * 다 만든 ROUTE 단원.
     *
     * @param used 회원이 남긴 문항 풀이나 면접 답이 있다
     */
    record CompletedUnit(long id, int no, String method, String path, boolean used) {}

    /** 선택 단원에 고른 파일 (FR-1d). content는 키를 가린 원문. */
    record CustomFile(long id, String path, String layer, String content) {}
}
