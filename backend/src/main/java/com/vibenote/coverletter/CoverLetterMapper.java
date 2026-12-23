package com.vibenote.coverletter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** {@code cover_letter_checks}를 읽고 쓰는 유일한 Mapper (R5, AC17). 관리자·팀·피드·알림·통계 쿼리에서 이 테이블을 쓰지 않는다. */
@Mapper
public interface CoverLetterMapper {

    void insert(CoverLetterCheck check);

    /** 하루 한도 사용 기록 (V55). 검증을 지워도 남는다. 검증 insert와 같은 트랜잭션에서 부른다. */
    void insertUsage(CoverLetterCheck check);

    int deleteFailedUsage(@Param("id") long id, @Param("userId") long userId);

    int deleteFailedUsagesByAnalysis(@Param("analysisId") long analysisId);

    Optional<CoverLetterCheck> findById(@Param("id") long id);

    /** 본인 것만 (남의 것은 empty, AC10). */
    Optional<CoverLetterCheck> findOwned(@Param("id") long id, @Param("userId") long userId);

    /** 그 분석의 내 검증, 최근 요청 순 (AC9). */
    List<CoverLetterCheck> findByAnalysis(
            @Param("analysisId") long analysisId,
            @Param("userId") long userId,
            @Param("limit") int limit);

    int countPending(@Param("analysisId") long analysisId, @Param("userId") long userId);

    /** 하루 한도: {@code since} 이후 요청 중 FAILED가 아닌 것 (AC8). */
    long countSince(@Param("userId") long userId, @Param("since") LocalDateTime since);

    /** PENDING일 때만 DONE으로. {@code save_original}이 거짓이면 원문을 같은 문장에서 지운다. */
    int complete(
            @Param("id") long id,
            @Param("result") CoverLetterResult result,
            @Param("ownedPaths") List<String> ownedPaths,
            @Param("now") LocalDateTime now);

    /** PENDING일 때만 FAILED로. 원문 처리는 {@link #complete}와 같다. */
    int markFailed(
            @Param("id") long id,
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now);

    /** PENDING을 모두(또는 {@code before}보다 오래된 것만) FAILED로 (AC5, WP-2 AC25 감시). */
    int failAllPending(
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now,
            @Param("before") LocalDateTime before);

    int deleteOwned(@Param("id") long id, @Param("userId") long userId);

    /** 원문을 지우고 저장 표시를 끈다 (AC3). 처리 중(PENDING)이면 원문이 필요하므로 표시만 끈다. */
    int deleteOriginal(@Param("id") long id, @Param("userId") long userId);

    int deleteByAnalysis(@Param("analysisId") long analysisId);

    /** 실행기에서 시작한 시각 (UC-1 S2). 감시는 이 시각부터 재고, 시작 전 대기는 세지 않는다. 바꾼 행 수. */
    int markStarted(@Param("id") long id, @Param("now") LocalDateTime now);

    /**
     * 자소서 면접 질문 만들기를 접수한다 (FR-1f AC67). 내 DONE CHECK 검증이고 만든 적 없거나 실패했거나 {@code staleBefore}보다 오래
     * 멈춘 PENDING일 때만 1.
     */
    int startQuestions(
            @Param("id") long id,
            @Param("userId") long userId,
            @Param("now") LocalDateTime now,
            @Param("staleBefore") LocalDateTime staleBefore);

    /** 그 접수가 아직 PENDING일 때만 상태를 바꾼다 (FR-1f AC67). 바꿨으면 1. */
    int finishQuestions(
            @Param("id") long id,
            @Param("requestedAt") LocalDateTime requestedAt,
            @Param("status") CoverLetterQuestionStatus status);

    int failInterruptedQuestions();
}
