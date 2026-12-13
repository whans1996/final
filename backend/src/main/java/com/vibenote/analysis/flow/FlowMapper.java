package com.vibenote.analysis.flow;

import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.flow.web.WebConcept;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/analysis/FlowMapper.xml */
@Mapper
public interface FlowMapper {

    /**
     * 본인의 미삭제 분석 + overview를 {@code FOR UPDATE}로 잠근다. 같은 분석의 동시 흐름 요청이 개수 상한을 함께 통과하지 못하게 한다 (AC7).
     * 파일 수는 채우지 않는다.
     */
    Optional<AnalysisDetail> lockOwnedAnalysis(@Param("id") long id, @Param("userId") long userId);

    /** 분석 + overview (삭제 여부와 상관없음). 생성기 내부용. */
    Optional<AnalysisDetail> findAnalysis(long id);

    /** 이름이 같은 공개(PUBLISHED) 개념 카드 (W-1 AC8, 웹 단계 카드 연결). */
    List<WebConcept> findPublishedConcepts(@Param("names") List<String> names);

    /** 분석의 흐름 전체, id 오름차순. */
    List<AnalysisFlow> findByAnalysis(long analysisId);

    Optional<AnalysisFlow> findById(long id);

    /** 생성된 id를 {@code flow.id}에 채운다. */
    void insert(AnalysisFlow flow);

    /** #458 접수 기록 (흐름마다 하나). 다시 시도면 기록 시각을 지금으로 옮긴다 (V62, 날짜를 넘긴 다시 시도도 오늘 센다). */
    void recordRequest(
            @Param("userId") long userId,
            @Param("analysisId") long analysisId,
            @Param("flowId") long flowId,
            @Param("now") LocalDateTime now);

    /** #458 하루 사용량: since 이후 기록 중 흐름이 지금 FAILED가 아닌 것 (지운 흐름 포함). */
    long countRequestsSince(@Param("userId") long userId, @Param("since") LocalDateTime since);

    /** 흐름의 다른 수준 설명 (WP-5 AC27). */
    int deleteLevelExplanations(@Param("analysisId") long analysisId, @Param("flowId") long flowId);

    /** 지운 흐름의 고친 글·메모 (WP-5 AC27). 신고는 지표용으로 남긴다. */
    int deleteExplanationNotes(@Param("analysisId") long analysisId, @Param("flowId") long flowId);

    /** PENDING이 아닌 흐름 하나를 지운다 (WP-5 AC27). 지운 수. */
    int deleteFinished(@Param("analysisId") long analysisId, @Param("flowId") long flowId);

    /** FAILED 흐름을 PENDING으로 되돌리고 결과·실패 코드를 비운다 (AC6). */
    int resetFailed(@Param("id") long id, @Param("max") int max, @Param("now") LocalDateTime now);

    /** PENDING 흐름을 DONE으로. 이미 끝났으면 0. */
    int complete(
            @Param("id") long id,
            @Param("summary") String summary,
            @Param("steps") FlowStep[] steps,
            @Param("now") LocalDateTime now,
            @Param("attempt") Integer attempt);

    /** PENDING 흐름을 FAILED로. 이미 끝났으면 0. */
    int markFailed(
            @Param("id") long id,
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now,
            @Param("attempt") Integer attempt);

    /**
     * PENDING 흐름을 모두 FAILED로 (서버 재시작, AC11). {@code before}가 있으면 그 시각보다 오래 멈춘 것만 (WP-2 AC25 감시).
     */
    int failAllPending(
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now,
            @Param("before") LocalDateTime before);

    /** 실행기에서 시작한 시각 (UC-1 S2). 감시는 이 시각부터 재고, 시작 전 대기는 세지 않는다. 바꾼 행 수. */
    int markStarted(@Param("id") long id, @Param("now") LocalDateTime now);
}
