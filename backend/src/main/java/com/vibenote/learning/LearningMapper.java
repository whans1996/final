package com.vibenote.learning;

import com.vibenote.learning.domain.ConceptLearningState;
import com.vibenote.learning.domain.ConceptLearningTime;
import com.vibenote.learning.domain.LearningCounts;
import com.vibenote.learning.domain.NcsProgressRow;
import com.vibenote.learning.domain.UnsolvedQuizRow;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/learning/LearningMapper.xml. "학습함" 정의 (L-1c). 읽기만 한다. */
@Mapper
public interface LearningMapper {

    /** 그 개념들 중 내가 손댄 개념의 상태. 손대지 않은 개념은 행이 없다. {@code conceptIds}는 비어 있으면 안 된다. */
    List<ConceptLearningState> findStates(
            @Param("userId") long userId, @Param("conceptIds") Collection<Long> conceptIds);

    /** 그 개념들의 학습함 시각·TODO 날짜 (WP-7 AC8). 없는 개념은 행이 없다. {@code conceptIds}는 비어 있으면 안 된다. */
    List<ConceptLearningTime> findLearningTimes(
            @Param("userId") long userId, @Param("conceptIds") Collection<Long> conceptIds);

    /** 학습함인 개념 id (카드 상태 무관). */
    List<Long> findLearnedConceptIds(@Param("userId") long userId);

    /** 공개 카드 중 학습함·읽음 수. */
    LearningCounts countPublished(@Param("userId") long userId);

    /** 내가 만난 능력단위마다 공개 카드의 학습함·읽음·오답 노트 문항 수 (K-2b AC1). 정렬하지 않는다. */
    List<NcsProgressRow> findNcsProgress(@Param("userId") long userId);

    /** 그 개념들 중 지금 열 수 있는 퀴즈에 문항이 있는 것. {@code conceptIds}는 비어 있으면 안 된다. */
    List<Long> findQuizRequiredConceptIds(
            @Param("userId") long userId, @Param("conceptIds") Collection<Long> conceptIds);

    /** 이어서 학습할 퀴즈 (L-1c AC11), 분석 생성 최신순 최대 {@code limit}개. 제목은 분석 제목 → 프로젝트 이름, 둘 다 비면 null. */
    List<UnsolvedQuizRow> findUnsolvedQuizzes(
            @Param("userId") long userId, @Param("limit") int limit);

    int countUnsolvedQuizzes(@Param("userId") long userId);

    /** 분석을 한 번이라도 요청했는지, 지운 분석 포함 (WP-7 AC26). */
    boolean hasAnalysis(@Param("userId") long userId);

    /** 퀴즈를 한 번이라도 풀었는지 (WP-7 AC26). */
    boolean hasQuizAttempt(@Param("userId") long userId);

    /** 복습 계획이 한 번이라도 생겼는지, 지금 남은 행 기준 (WP-7 AC26). */
    boolean hasReviewPlan(@Param("userId") long userId);

    /** 퀴즈 정답률(%, 정수). 풀이가 없으면 null (F-03과 같은 식). */
    Integer findQuizAccuracy(@Param("userId") long userId);

    /**
     * {@code since} 뒤 퀴즈 정답률(%, 정수). 숨긴 문항을 빼는 식은 {@link #findQuizAccuracy}와 같다. 풀이가 없으면 null
     * (FR-1g AC80).
     */
    Integer findQuizAccuracySince(
            @Param("userId") long userId, @Param("since") LocalDateTime since);

    /** {@code since} 뒤 평가한 복습 중 "다시"가 아닌 비율(%, 정수). 평가가 없으면 null (FR-1g AC80). */
    Integer findReviewRetentionSince(
            @Param("userId") long userId, @Param("since") LocalDateTime since);

    /** 설명 통과한 흐름 단원 수, 같은 단원 한 번. 지운 분석의 단원은 빼고 지운 설명은 센다 (FR-1g AC78). */
    int countExplainedFlowUnits(@Param("userId") long userId);

    /**
     * 흐름을 하나라도 설명해 통과했는지 (FR-1g AC84). 주 지표와 달리 지운 분석·다시 만든 단원도 센다: 한 번 채운 첫 여정 칸이 다시 비지 않게 (이슈
     * 466과 같은 원칙).
     */
    boolean hasFlowExplained(@Param("userId") long userId);

    /** 흐름 단원을 하나라도 따라 읽었는지 (FR-1g AC84). */
    boolean hasFlowRead(@Param("userId") long userId);

    /** 복습을 하나라도 끝냈는지 (FR-1g AC84 "오늘의 길 복습 하나"). */
    boolean hasReviewDone(@Param("userId") long userId);
}
