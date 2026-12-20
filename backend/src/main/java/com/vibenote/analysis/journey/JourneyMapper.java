package com.vibenote.analysis.journey;

import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** UX-7 AC49·AC50 학습 길 진행. SQL: resources/mapper/analysis/JourneyMapper.xml */
@Mapper
public interface JourneyMapper {

    /** 투어를 끝낸 시각. 없으면 null */
    LocalDateTime findTourDoneAt(
            @Param("userId") long userId, @Param("analysisId") long analysisId);

    /** 투어 완료를 남긴다. 이미 있으면 처음 시각을 둔다 (멱등) */
    void markTour(
            @Param("userId") long userId,
            @Param("analysisId") long analysisId,
            @Param("now") LocalDateTime now);

    /** 지금 선별된 파일 id (선별 해제한 파일은 읽기 목표에서 뺀다) */
    List<Long> findSelectedFileIds(@Param("analysisId") long analysisId);

    List<Long> findReadFileIds(@Param("userId") long userId, @Param("analysisId") long analysisId);

    /** 읽음 표시 (이미 있으면 그대로, 멱등) */
    void markFileRead(
            @Param("userId") long userId,
            @Param("analysisId") long analysisId,
            @Param("fileId") long fileId,
            @Param("now") LocalDateTime now);

    void unmarkFileRead(@Param("userId") long userId, @Param("fileId") long fileId);

    /** 이 분석에 붙은(숨기지 않은) 공개 개념과 내가 읽은 적 있는지 (카드 id 순) */
    List<ConceptMark> findConcepts(
            @Param("userId") long userId, @Param("analysisId") long analysisId);

    /** 이 분석 퀴즈의 숨기지 않은 문항 수. 퀴즈가 없으면 0 */
    int countQuizQuestions(@Param("analysisId") long analysisId);

    /** 내가 한 번이라도 답한 (숨기지 않은) 문항 수 */
    int countAnsweredQuestions(@Param("userId") long userId, @Param("analysisId") long analysisId);

    /** 전체 문항을 한 번이라도 제출했는지 (일부 다시 풀기 제외) */
    boolean hasFullAttempt(@Param("userId") long userId, @Param("analysisId") long analysisId);

    /** 지금 묶음의 면접 질문 수 */
    int countInterviewQuestions(@Param("analysisId") long analysisId);

    /** 지금 묶음에서 내가 답을 쓴 질문 수 */
    int countAnsweredInterview(@Param("userId") long userId, @Param("analysisId") long analysisId);

    record ConceptMark(long conceptId, String name, boolean read) {}
}
