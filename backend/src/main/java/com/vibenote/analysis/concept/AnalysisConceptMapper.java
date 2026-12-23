package com.vibenote.analysis.concept;

import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/analysis/AnalysisConceptMapper.xml. analysis_concepts를 쓰고 읽는다 (F-08). */
@Mapper
public interface AnalysisConceptMapper {

    /**
     * links 중 지금 concepts에 남아 있는 카드만 넣는다 (#77). links가 비면 부르지 않는다 (빈 SELECT는 SQL 오류).
     *
     * @return 넣은 행 수
     */
    int insertAll(@Param("analysisId") long analysisId, @Param("links") List<LinkRow> links);

    /** 파이프라인 추출 결과를 남긴다 (WP-5 AC34): 실패면 FAILED, 아니면 숨기지 않은 연결이 있으면 READY, 없으면 EMPTY. */
    void markExtracted(@Param("analysisId") long analysisId, @Param("failed") boolean failed);

    /** 다시 뽑기 접수: RUNNING으로 두고 횟수를 1 늘린다 (WP-5 AC35). 호출자가 분석 행을 잠근 뒤 부른다. */
    void startRerun(@Param("analysisId") long analysisId);

    /** RUNNING인 미삭제 분석 행을 잠근다. 아니면 empty (그 사이 삭제·재시작 정리). */
    java.util.Optional<Long> lockRerunning(
            @Param("analysisId") long analysisId, @Param("attempt") Integer attempt);

    /** 다시 뽑기 실행 번호 = 지금까지 다시 뽑기 수 (UC-1). 행이 없으면 null */
    Integer findRerunAttempt(@Param("analysisId") long analysisId);

    /** RUNNING이면 끝낸다: 실패면 FAILED, 아니면 READY·EMPTY (WP-5 AC35). */
    int finishRerun(
            @Param("analysisId") long analysisId,
            @Param("failed") boolean failed,
            @Param("attempt") Integer attempt);

    /** RUNNING인 다시 뽑기를 모두 FAILED로 (서버 재시작). */
    int failRunningReruns(@Param("before") LocalDateTime before);

    /** 실행기에서 시작한 시각 (UC-1 S2). 감시는 이 시각부터 재고, 시작 전 대기는 세지 않는다. 바꾼 행 수. */
    int markRerunStarted(@Param("analysisId") long analysisId, @Param("now") LocalDateTime now);

    /** 이 분석에 연결된 카드 id 전체 (숨긴 연결·손으로 단 연결 포함, WP-5 AC35). */
    List<Long> findLinkedConceptIds(@Param("analysisId") long analysisId);

    /**
     * 분석의 연결 전체와 카드 상태·파일 경로. 파일이 있는 것 먼저 {@code file_id} 오름차순, 그다음 {@code concept_id} 오름차순 (AC7).
     */
    List<LinkRow> findByAnalysis(@Param("analysisId") long analysisId);

    /** 연결 숨기기·되살리기 (WP-7 AC28). {@code hiddenAt}이 null이면 되살린다. 연결이 없으면 0. */
    int updateHidden(
            @Param("analysisId") long analysisId,
            @Param("conceptId") long conceptId,
            @Param("hiddenAt") LocalDateTime hiddenAt);

    /** 주인이 직접 연결 (source MANUAL, WP-7 AC28). 이미 있으면 {@code DuplicateKeyException}. */
    int insertManual(
            @Param("analysisId") long analysisId,
            @Param("conceptId") long conceptId,
            @Param("fileId") Long fileId);

    /** 퀴즈 프롬프트의 개념 목록 (F-14 AC2). HIDDEN 카드는 빼고 {@code concept_id} 오름차순. */
    List<LinkedConcept> findForQuiz(@Param("analysisId") long analysisId);

    /**
     * analysis_concepts 행 (+ 조회 때 카드 상태·파일 경로).
     *
     * @param status 조회 때만 채운다 ({@code concepts.status})
     * @param filePath 조회 때만 채운다
     * @param source 연결 출처 AI·MANUAL (조회 때만 채운다, WP-7 AC28)
     * @param hidden 주인이 숨긴 연결 (조회 때만 채운다, WP-7 AC28)
     * @param lineCount 연결 파일의 줄 수 (조회 때만 채운다, 파일이 없으면 null, WP-5 AC3)
     */
    // ── AX-1 AC28 개념 보강 (연결된 카드 id는 findLinkedConceptIds) ──

    /** 보강 연결을 {@code origin=EXPANDED}로 넣는다. 이미 연결된 카드·숨긴 카드는 건너뛴다. 넣은 행 수. */
    int insertExpanded(
            @Param("analysisId") long analysisId, @Param("links") List<ExpandedLink> links);

    /** 개념 상태가 EMPTY였으면 READY로 (보강 연결이 생겼을 때). */
    int markExpandedReady(@Param("analysisId") long analysisId);

    record LinkRow(
            long conceptId,
            Long fileId,
            String lineHint,
            String contextNote,
            String status,
            String filePath,
            String source,
            boolean hidden,
            Integer lineCount,
            boolean selected) {

        /** 파일 위치와 코드 메모를 뺀 연결 (비주인에게 보일 선별 밖 파일). */
        LinkRow withoutFile() {
            return new LinkRow(
                    conceptId, null, null, null, status, null, source, hidden, null, false);
        }

        static LinkRow of(long conceptId, Long fileId, String lineHint, String contextNote) {
            return new LinkRow(
                    conceptId, fileId, lineHint, contextNote, null, null, null, false, null, false);
        }
    }
}
