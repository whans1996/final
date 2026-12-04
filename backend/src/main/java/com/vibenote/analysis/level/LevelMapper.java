package com.vibenote.analysis.level;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.flow.AnalysisFlow;
import com.vibenote.common.Level;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 수준 전환 작업·수준별 설명 (WP-6 F3, V33). */
@Mapper
public interface LevelMapper {

    /** 분석의 수준 전환 작업 전체. */
    List<LevelRun> findRuns(long analysisId);

    Optional<LevelRun> findRun(@Param("analysisId") long analysisId, @Param("level") Level level);

    Optional<LevelRun> findRunById(long id);

    void insertRun(LevelRun run);

    /** 다시 요청 (AC9): 같은 행을 PENDING으로 되돌리고 요청 시각·단위 수를 새로 쓴다. */
    int resetRun(LevelRun run);

    /** PENDING → RUNNING. 바꾼 행 수 (취소됐으면 0). */
    int startRun(long id);

    /** 단위 하나를 만들었다: done_units·made_units +1. */
    void addDone(long id);

    void addFailed(long id);

    /** RUNNING이면 끝낸다 (DONE·FAILED). 그사이 취소됐으면 0. */
    int finishRun(
            @Param("id") long id,
            @Param("status") LevelRunStatus status,
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now);

    /** PENDING·RUNNING이면 CANCELED (AC8). 바꾼 행 수. */
    int cancelRun(@Param("id") long id, @Param("now") LocalDateTime now);

    /** PENDING·RUNNING이면 FAILED (AC11 거절). 바꾼 행 수. */
    int failRun(
            @Param("id") long id,
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now);

    /** PENDING·RUNNING인 작업을 모두 FAILED로 (재시작 복구, AC11). 바꾼 행 수. */
    int failInterrupted(@Param("errorCode") String errorCode, @Param("now") LocalDateTime now);

    /**
     * 회원이 since 이후 요청한 수준 전환 중 한도에 세는 수 (AC12): PENDING·RUNNING·DONE과 이번 요청에서 만든 단위가 있는 CANCELED.
     */
    long countChargedSince(@Param("userId") long userId, @Param("since") LocalDateTime since);

    /** 원래 수준 설명이 있는 파일 (선별 밖 포함, content 포함, id 순). 수준 전환의 파일 단위다. */
    List<AnalysisFile> findExplainedFiles(long analysisId);

    /** {@link #findExplainedFiles}와 같은 파일, content 없이 (조회·단위 세기용). */
    List<AnalysisFile> findExplainedFileTexts(long analysisId);

    /** DONE 흐름 (id 순). 수준 전환의 흐름 단위다. */
    List<AnalysisFlow> findDoneFlows(long analysisId);

    /** 그 수준에서 만든 설명 전체. */
    List<LevelExplanation> findExplanations(
            @Param("analysisId") long analysisId, @Param("level") Level level);

    /** 단위 하나를 저장한다. 이미 있으면 내용을 바꾼다. */
    void upsertExplanation(
            @Param("analysisId") long analysisId,
            @Param("level") Level level,
            @Param("targetType") ExplanationTarget targetType,
            @Param("targetId") long targetId,
            @Param("content") LevelContent content,
            @Param("now") LocalDateTime now);
}
