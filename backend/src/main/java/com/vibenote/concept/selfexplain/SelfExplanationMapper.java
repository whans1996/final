package com.vibenote.concept.selfexplain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** {@code self_explanations}를 읽고 쓰는 유일한 Mapper (WP-7 AC32·AC33). 지운 행은 조회에서 빼고 하루 한도에는 센다. */
@Mapper
public interface SelfExplanationMapper {

    void insert(SelfExplanation explanation);

    Optional<SelfExplanation> findById(@Param("id") long id);

    /** 본인 것이고 지우지 않은 것만. */
    Optional<SelfExplanation> findOwned(@Param("id") long id, @Param("userId") long userId);

    /** 그 카드의 내 설명, 지운 것 빼고 최근 요청 순. */
    List<SelfExplanation> findByConcept(
            @Param("conceptId") long conceptId,
            @Param("userId") long userId,
            @Param("limit") int limit);

    /** 하루 한도: {@code since} 이후 요청 중 FAILED가 아닌 것 (지운 것 포함, AC33). */
    long countSince(@Param("userId") long userId, @Param("since") LocalDateTime since);

    /** PENDING일 때만 DONE으로. 처리 중에 지운 행은 결과를 남기지 않는다. */
    int complete(
            @Param("id") long id,
            @Param("result") SelfExplanationResult result,
            @Param("now") LocalDateTime now);

    /** PENDING일 때만 FAILED로. */
    int markFailed(
            @Param("id") long id,
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now);

    /** PENDING을 모두(또는 {@code before}보다 오래된 것만) FAILED로 (AC33 재시작, WP-2 AC25 감시). */
    int failAllPending(
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now,
            @Param("before") LocalDateTime before);

    /** 글·결과를 비우고 지운 시각을 남긴다. 본인 것이고 아직 지우지 않았을 때만. */
    int softDelete(
            @Param("id") long id, @Param("userId") long userId, @Param("now") LocalDateTime now);

    /** 회원 탈퇴: 그 회원의 설명 행을 모두 지운다. */
    int deleteAllOf(@Param("userId") long userId);

    /** 실행기에서 시작한 시각 (UC-1 S2). 감시는 이 시각부터 재고, 시작 전 대기는 세지 않는다. 바꾼 행 수. */
    int markStarted(@Param("id") long id, @Param("now") LocalDateTime now);
}
