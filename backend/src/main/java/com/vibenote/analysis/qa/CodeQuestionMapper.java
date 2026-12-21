package com.vibenote.analysis.qa;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/analysis/CodeQuestionMapper.xml (WP-11 K2). */
@Mapper
public interface CodeQuestionMapper {

    /**
     * 경로나 원문에 낱말(LIKE 이스케이프한 값) 하나라도 든 파일의 원문. selectedOnly면 선정 파일만 (AC19·AC20). 맞는 파일 중 limit개만
     * 메모리로 읽는다 (O-1a AC9: 경로 일치 → 선정 파일 → 일치 낱말 수 → 경로순으로 고름).
     */
    List<QaFile> findFiles(
            @Param("analysisId") long analysisId,
            @Param("selectedOnly") boolean selectedOnly,
            @Param("terms") Collection<String> terms,
            @Param("limit") int limit);

    /** 분석의 모든 파일 원문 (AX-1 AC30·AC31 전체 임베딩·벡터 후보). selectedOnly면 선정 파일만. */
    List<QaFile> findAllFiles(
            @Param("analysisId") long analysisId, @Param("selectedOnly") boolean selectedOnly);

    /** 이 분석에 연결된 개념 카드(숨김 제외)와 서랍에 연 카드 (FR-1c AC29). 카드마다 연결된 NCS 능력단위 이름을 함께 읽는다. */
    List<QaCard> findCards(
            @Param("analysisId") long analysisId, @Param("conceptId") Long conceptId);

    /** 이 분석에서 그 회원의 최근 틀린 문항(최대 3)과 설명 통과 흐름(최대 5) (FR-1c AC30). 본인 것만. */
    List<QaRecordRow> findRecord(
            @Param("analysisId") long analysisId, @Param("userId") long userId);

    /** 이 분석 퀴즈의 숨기지 않은 문항 (FR-1c AC33). 다른 분석의 문항이면 빈 값. */
    Optional<QaQuiz> findQuiz(
            @Param("analysisId") long analysisId, @Param("questionId") long questionId);

    /** 같은 분석 흐름 단원의 그 단계 근거 파일·줄 (FR-1c AC28). 단원·단계가 없으면 빈 값. */
    Optional<StepRange> findStepRange(
            @Param("analysisId") long analysisId,
            @Param("flowUnitId") long flowUnitId,
            @Param("stepOrder") int stepOrder);

    /** 분석의 파일 하나. selectedOnly면 선정 파일일 때만 (AC27). */
    Optional<QaFile> findFile(
            @Param("analysisId") long analysisId,
            @Param("fileId") long fileId,
            @Param("selectedOnly") boolean selectedOnly);

    /** 분석의 파일 하나를 경로로 (FR-1c AC33 문항 근거 인용). selectedOnly면 선정 파일일 때만. */
    Optional<QaFile> findFileByPath(
            @Param("analysisId") long analysisId,
            @Param("path") String path,
            @Param("selectedOnly") boolean selectedOnly);

    void insert(CodeQuestion question);

    /** 첫 질문은 자기 id를 대화 id로 (WP-15). */
    void startThread(@Param("id") long id);

    /** 그 회원·그 분석의 대화 상태 (WP-15 AC11·AC12). 없는 대화면 둘 다 0. */
    ThreadState threadState(
            @Param("analysisId") long analysisId,
            @Param("userId") long userId,
            @Param("threadId") long threadId);

    /** 대화의 직전 DONE 턴 최신순 limit개 (WP-15 AC9, ChatMemory). */
    List<CodeQuestion> findRecentTurns(@Param("threadId") long threadId, @Param("limit") int limit);

    /** 대화의 DONE 턴 전부, 오래된 순 (WP-15 AC14). */
    List<CodeQuestion> findTurns(
            @Param("analysisId") long analysisId,
            @Param("userId") long userId,
            @Param("threadId") long threadId);

    /** DONE 턴이 있는 내 대화, 마지막 질문 최신순 (WP-15 AC13). */
    List<CodeConversationSummary> findConversations(
            @Param("analysisId") long analysisId,
            @Param("userId") long userId,
            @Param("size") int size,
            @Param("offset") long offset);

    long countConversations(@Param("analysisId") long analysisId, @Param("userId") long userId);

    /** 대화의 질문 전부 (WP-15 AC14). 사용 기록은 남는다. */
    int deleteThread(
            @Param("analysisId") long analysisId,
            @Param("userId") long userId,
            @Param("threadId") long threadId);

    void insertUsage(
            @Param("userId") long userId,
            @Param("questionId") long questionId,
            @Param("requestedAt") LocalDateTime requestedAt);

    int complete(CodeQuestion question);

    int markFailed(@Param("id") long id);

    /** 그 시각보다 오래된(before가 null이면 모든) PENDING을 FAILED로 (O-1a AC7, #446). */
    int failPending(@Param("before") LocalDateTime before);

    /** 그 시각보다 오래된(before가 null이면 모든) FAILED 질문의 사용 기록을 지운다 (O-1a AC7). */
    void deleteFailedUsages(@Param("before") LocalDateTime before);

    /** FAILED는 하루 한도에 세지 않는다 (AC25·AC28). */
    void deleteUsage(@Param("questionId") long questionId);

    long countUsageSince(@Param("userId") long userId, @Param("since") LocalDateTime since);

    List<CodeQuestion> findDone(
            @Param("analysisId") long analysisId,
            @Param("userId") long userId,
            @Param("size") int size,
            @Param("offset") long offset);

    long countDone(@Param("analysisId") long analysisId, @Param("userId") long userId);

    /** 분석 삭제 (AC29). 사용 기록은 남는다 (question_id가 NULL이 된다). */
    void deleteByAnalysis(@Param("analysisId") long analysisId);

    /** 회원 탈퇴: 그 회원의 질문·사용 기록을 모두 지운다. */
    void deleteQuestionsOf(@Param("userId") long userId);

    void deleteUsagesOf(@Param("userId") long userId);
}
