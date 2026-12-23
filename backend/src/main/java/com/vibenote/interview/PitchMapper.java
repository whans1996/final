package com.vibenote.interview;

import java.time.LocalDateTime;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/interview/PitchMapper.xml (I-2). */
@Mapper
public interface PitchMapper {

    Optional<AnalysisPitch> findByAnalysis(long analysisId);

    Optional<AnalysisPitch> findById(long id);

    /** 생성된 id를 {@code pitch.id}에 채운다. */
    void insert(AnalysisPitch pitch);

    /** FAILED를 PENDING으로 되돌리고 실패 코드를 비운다. 횟수는 바꾸지 않는다 (AC5). */
    int resetFailed(@Param("id") long id, @Param("max") int max, @Param("now") LocalDateTime now);

    /** DONE이고 횟수가 남았으면 PENDING으로 바꾸고 횟수를 1 늘린다. 내용은 남긴다 (AC6). 0이면 바꾸지 않았다. */
    int startRegeneration(
            @Param("id") long id, @Param("max") int max, @Param("now") LocalDateTime now);

    /** PENDING을 DONE으로 (내용 교체, generated_at = now). 이미 끝났으면 0. */
    int complete(
            @Param("id") long id,
            @Param("content") PitchContent content,
            @Param("now") LocalDateTime now,
            @Param("attempt") Integer attempt);

    /** PENDING을 FAILED로 (내용을 지운다). 이미 끝났으면 0. */
    int markFailed(
            @Param("id") long id,
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now,
            @Param("attempt") Integer attempt);

    /** PENDING을 모두 FAILED로 (서버 재시작, AC10). {@code before}가 있으면 그 시각보다 오래 멈춘 것만 (WP-2 AC25 감시). */
    int failAllPending(
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now,
            @Param("before") LocalDateTime before);

    /** 분석의 소개 자료 행을 지운다 (AC11). */
    int deleteByAnalysis(long analysisId);

    /** 내가 고친 소개 글을 저장한다 (WP-9 AC32). DONE일 때만 바꾸고, 아니면 0행. AI 원본({@code content})은 그대로 둔다. */
    int saveScript(
            @Param("analysisId") long analysisId,
            @Param("shortScript") String shortScript,
            @Param("longScript") String longScript,
            @Param("now") LocalDateTime now);

    /** 고친 글을 지운다 (AC32). DONE일 때만, 아니면 0행. */
    int clearScript(@Param("analysisId") long analysisId);

    /** 실행기에서 시작한 시각 (UC-1 S2). 감시는 이 시각부터 재고, 시작 전 대기는 세지 않는다. 바꾼 행 수. */
    int markStarted(@Param("id") long id, @Param("now") LocalDateTime now);
}
