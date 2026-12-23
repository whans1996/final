package com.vibenote.quiz.report;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 퀴즈 문항 신고 (UC-2 R1). SQL은 mapper/quiz/QuizReportMapper.xml. */
@Mapper
public interface QuizReportMapper {

    /** 삭제하지 않은 분석의 문항이면 그 분석과 주인. */
    Optional<QuestionAccess> findQuestionAccess(@Param("questionId") long questionId);

    Optional<QuizReport> findMine(
            @Param("userId") long userId, @Param("questionId") long questionId);

    /** {@link #findMine}의 잠금 읽기. 동시 요청이 넣은 행을 볼 때 쓴다. */
    Optional<QuizReport> lockMine(
            @Param("userId") long userId, @Param("questionId") long questionId);

    int insert(
            @Param("userId") long userId,
            @Param("questionId") long questionId,
            @Param("reason") QuizReportReason reason,
            @Param("comment") String comment,
            @Param("now") LocalDateTime now);

    /** 처리 전 신고의 사유·설명을 바꾼다. 처리된 신고는 바꾸지 않는다. */
    int updateOpen(
            @Param("id") long id,
            @Param("reason") QuizReportReason reason,
            @Param("comment") String comment,
            @Param("now") LocalDateTime now);

    /** 그 상태의 신고가 있는 문항 (최근 신고 순). */
    List<ReportedQuestion> findReportedQuestions(
            @Param("status") QuizReportStatus status,
            @Param("size") int size,
            @Param("offset") long offset);

    long countReportedQuestions(@Param("status") QuizReportStatus status);

    /** 문항들의 그 상태 신고 (최근 순). */
    List<QuizReport> findReports(
            @Param("status") QuizReportStatus status,
            @Param("questionIds") Collection<Long> questionIds);

    /** 그 문항의 열린 신고를 처리한다. @return 바꾼 행 수 */
    int resolveOpen(
            @Param("questionId") long questionId,
            @Param("status") QuizReportStatus status,
            @Param("now") LocalDateTime now);

    /** 문항을 무효로 하고 숨긴다 (이미 숨겼으면 숨긴 시각 유지). */
    int invalidateQuestion(@Param("questionId") long questionId, @Param("now") LocalDateTime now);
}
