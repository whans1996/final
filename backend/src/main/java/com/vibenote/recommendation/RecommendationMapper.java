package com.vibenote.recommendation;

import com.vibenote.recommendation.domain.ConceptCount;
import com.vibenote.recommendation.domain.RecommendationReason;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * SQL: resources/mapper/recommendation/RecommendationMapper.xml. 추천 신호(퀴즈 오답·내 분석·복습 계획, 모두 A 테이블)와
 * 이유 캐시 {@code recommendation_reasons} (F-16).
 */
@Mapper
public interface RecommendationMapper {

    /** 오답 노트에 있는 문항 수, 카드별: 지금 열 수 있는 퀴즈에서 내 마지막 답이 틀린 문항 (L-1c AC10). 삭제된 분석의 퀴즈는 세지 않는다. */
    List<ConceptCount> countWrongByConcept(long userId);

    /** 삭제되지 않은 내 분석에 나온 카드 id. */
    List<Long> findMyConceptIds(long userId);

    /** 오늘 복습할 카드: {@code plan_date ≤ today}인 TODO 계획이 있다 (밀린 복습 포함). */
    List<Long> findDueTodoConceptIds(@Param("userId") long userId, @Param("today") LocalDate today);

    /** 저장된 추천 이유. conceptIds가 비면 호출하지 않는다. */
    List<RecommendationReason> findReasons(
            @Param("userId") long userId, @Param("conceptIds") Collection<Long> conceptIds);

    /** 추천 이유 LLM 호출 1회를 남긴다 (WP-4 AC3·AC4). */
    void insertLlmCall(
            @Param("userId") long userId,
            @Param("succeeded") boolean succeeded,
            @Param("createdAt") LocalDateTime createdAt);

    /** since 이후 추천 이유 LLM 호출 수 (WP-4 AC3, 성공·실패 모두). */
    long countLlmCallsSince(@Param("userId") long userId, @Param("since") LocalDateTime since);

    /** 마지막으로 실패한 추천 이유 LLM 호출 시각 (WP-4 AC4). 없으면 null. */
    LocalDateTime findLastFailedLlmCallAt(long userId);

    /** (회원, 카드)마다 이유·신호 키·생성 시각을 덮어쓴다. reasons가 비면 호출하지 않는다. */
    void upsertReasons(
            @Param("userId") long userId,
            @Param("reasons") List<RecommendationReason> reasons,
            @Param("createdAt") LocalDateTime createdAt);
}
