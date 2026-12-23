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

    /** 단위 수 세기용 (#465 PR 리뷰): 원래 수준 설명이 있는 파일 id (글은 읽지 않는다). */
    List<Long> findExplainedFileIds(@Param("analysisId") long analysisId);

    /** 단위 수 세기용: 단계가 있는 DONE 흐름 id (steps JSON을 파싱하지 않는다). */
    List<Long> findDoneFlowIdsWithSteps(@Param("analysisId") long analysisId);

    /** 단위 수 세기용: 모든 수준의 만든 단위 (content를 읽지 않는다). */
    List<ExplanationKey> findExplanationKeys(@Param("analysisId") long analysisId);

    /** #457 분석 삭제: 그 분석의 수준별 설명 전부. */
    int deleteExplanationsOf(@Param("analysisId") long analysisId);

    /** #457 분석 삭제: 그 분석에 주인이 단 고친 글·메모 전부. */
    int deleteNotesOf(@Param("analysisId") long analysisId);

    void insertRun(LevelRun run);

    /** 다시 요청 (AC9): 같은 행을 PENDING으로 되돌리고 요청 시각·단위 수를 새로 쓰며 attempt를 +1 한다. */
    int resetRun(LevelRun run);

    /** PENDING → RUNNING. 바꾼 행 수 (취소됐거나 다시 요청됐으면 0). */
    int startRun(
            @Param("id") long id, @Param("attempt") int attempt, @Param("now") LocalDateTime now);

    /** 단위 하나를 만들었다: done_units·made_units +1. 그 attempt가 RUNNING이 아니면 0. */
    int addDone(@Param("id") long id, @Param("attempt") int attempt);

    int addFailed(@Param("id") long id, @Param("attempt") int attempt);

    /** 분석 행 공유 잠금. 단위 저장이 취소·삭제와 같은 순서(분석 → 작업)로 잠그게 한다. */
    Optional<Long> lockAnalysisShared(long analysisId);

    /** 그 분석에 흐름이 아직 있는가. 수준 전환 중 지운 흐름(WP-5 AC27)의 설명을 다시 넣지 않게 한다. */
    boolean existsFlow(@Param("analysisId") long analysisId, @Param("flowId") long flowId);

    /** 그 attempt가 아직 RUNNING인가. 아니면 작업은 멈춘다 (AC8). */
    boolean isCurrent(@Param("id") long id, @Param("attempt") int attempt);

    /** 그 attempt가 RUNNING이면 끝낸다 (DONE·FAILED). 그사이 취소·다시 요청됐으면 0. */
    int finishRun(
            @Param("id") long id,
            @Param("attempt") int attempt,
            @Param("status") LevelRunStatus status,
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now);

    /** PENDING·RUNNING이면 CANCELED (AC8). 바꾼 행 수. */
    int cancelRun(@Param("id") long id, @Param("now") LocalDateTime now);

    /** PENDING·RUNNING이면 FAILED (AC11 거절). attempt가 있으면 그 attempt일 때만. 바꾼 행 수. */
    int failRun(
            @Param("id") long id,
            @Param("attempt") Integer attempt,
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now);

    /** 분석을 지울 때 그 분석의 PENDING·RUNNING 작업을 CANCELED로. 바꾼 행 수. */
    int cancelRunsOf(@Param("analysisId") long analysisId, @Param("now") LocalDateTime now);

    /**
     * PENDING·RUNNING인 작업을 모두 FAILED로 (재시작 복구, AC11). 바꾼 행 수. {@code before}가 있으면 그 시각보다 먼저 요청한 것만
     * (WP-2 AC25 감시).
     */
    int failInterrupted(
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now,
            @Param("before") LocalDateTime before);

    /**
     * 회원이 since 이후 요청한 수준 전환 중 한도에 세는 수 (AC12): PENDING·RUNNING과 이번 요청에서 만든 단위가 있는 DONE·CANCELED.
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
