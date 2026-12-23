package com.vibenote.interview;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/interview/InterviewMapper.xml (I-1a). */
@Mapper
public interface InterviewMapper {

    Optional<AnalysisInterview> findByAnalysis(long analysisId);

    Optional<AnalysisInterview> findById(long id);

    /** 생성된 id를 {@code interview.id}에 채운다. */
    void insert(AnalysisInterview interview);

    /** FAILED를 PENDING으로 되돌리고 실패 코드를 비운다. 횟수는 바꾸지 않는다 (AC5). */
    int resetFailed(@Param("id") long id, @Param("max") int max, @Param("now") LocalDateTime now);

    /** DONE이고 횟수가 남았으면 PENDING으로 바꾸고 횟수를 1 늘린다 (AC6). 0이면 바꾸지 않았다. */
    int startRegeneration(
            @Param("id") long id, @Param("max") int max, @Param("now") LocalDateTime now);

    /**
     * PENDING을 DONE으로 (generated_at = now, owned_paths = 만들 때 쓴 담당 폴더 또는 null, T-1b). 이미 끝났으면 0.
     */
    int complete(
            @Param("id") long id,
            @Param("now") LocalDateTime now,
            @Param("ownedPaths") List<String> ownedPaths,
            @Param("attempt") Integer attempt);

    /** PENDING을 FAILED로. 이미 끝났으면 0. */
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

    /** 지금 묶음을 보관한다 (#460, 지우지 않는다). */
    int archiveQuestions(@Param("interviewId") long interviewId, @Param("now") LocalDateTime now);

    /** 흐름 질문만 붙은 면접(NONE)을 처음 만들기(PENDING)로 (UX-8a AC18). 바꿨으면 1. */
    int startFirst(@Param("id") long id, @Param("now") LocalDateTime now);

    /** 흐름 면접 질문 (묶음 번호 0, UX-8a AC17). questions가 비면 부르지 않는다. */
    void insertFlowQuestions(
            @Param("interviewId") long interviewId,
            @Param("questions") List<FlowInterviewQuestion> questions);

    /** 자소서 면접 질문 (묶음 번호 0, FR-1f AC67). questions가 비면 부르지 않는다. */
    void insertCoverLetterQuestions(
            @Param("interviewId") long interviewId,
            @Param("questions") List<CoverLetterInterviewQuestion> questions);

    /** 흐름 질문 다음 번호. */
    int nextFlowNo(long interviewId);

    /** 분석 행을 잠근다 (FR-1f 리뷰: 흐름·자소서 질문 붙이기와 묶음 만들기가 번호·면접 행을 겹쳐 만들지 않게). */
    Long lockAnalysis(long analysisId);

    /** 다음 묶음 번호 (면접 행을 잠근 트랜잭션 안에서 부른다). */
    int nextGeneration(long interviewId);

    /** questions가 비면 부르지 않는다. */
    void insertQuestions(
            @Param("interviewId") long interviewId,
            @Param("generation") int generation,
            @Param("questions") List<GeneratedQuestion> questions);

    /** 지금 묶음, no 오름차순. */
    List<InterviewQuestionRow> findQuestions(long interviewId);

    /** 보관한 묶음 수 (#460). */
    int countArchivedSets(long interviewId);

    /** 보관한 묶음 (#460). 최근 묶음 먼저, 묶음 안은 no 순. */
    List<InterviewQuestionRow> findArchivedQuestions(long interviewId);

    /** 분석의 면접 행을 지운다 (질문은 FK CASCADE, AC11). */
    int deleteByAnalysis(long analysisId);

    // ── 답·피드백 (I-1b) ──

    /** 내 미삭제 분석의 질문이면 그 질문의 분석·면접. 아니면 empty (AC6). */
    Optional<AnswerTarget> findQuestionTarget(
            @Param("questionId") long questionId, @Param("userId") long userId);

    /** 내 미삭제 분석의 답이면 그 답의 질문·분석·면접 (AC9·AC10). */
    Optional<AnswerTarget> findAnswerTarget(
            @Param("answerId") long answerId, @Param("userId") long userId);

    Optional<InterviewQuestionRow> findQuestion(long questionId);

    /** 생성된 id를 {@code answer.id}에 채운다. */
    void insertAnswer(InterviewAnswer answer);

    Optional<InterviewAnswer> findAnswer(long answerId);

    /** PENDING인 답 행을 잠근다 (피드백 저장 전, AC5). 이미 끝났거나 지워졌으면 empty. */
    Optional<Long> lockPendingAnswer(long answerId);

    /**
     * {@code since} 이후 피드백을 요청한(보냄·다시 시도, {@code requested_at}) 그 회원의 FAILED가 아닌 답 수 (F-28a 면접 피드백
     * 하루 한도, idx_interview_answers_user_requested).
     */
    long countFeedbackSince(@Param("userId") long userId, @Param("since") LocalDateTime since);

    /** 하루 한도 사용 기록 (V92). 같은 답이면 시각만 바꾼다. */
    void recordFeedbackUsage(
            @Param("userId") long userId,
            @Param("answerId") long answerId,
            @Param("requestedAt") LocalDateTime requestedAt);

    /** 실패한 답의 사용 기록을 지운다. answerId가 null이면 실패한 답 전부. */
    int deleteFailedFeedbackUsages(@Param("answerId") Long answerId);

    /** 그 질문의 PENDING 답 수 (AC7). */
    int countPendingAnswersOfQuestion(long questionId);

    /** 그 면접의 PENDING 답 수 (AC8). */
    int countPendingAnswersOfInterview(long interviewId);

    /** 그 면접 질문들의 답 (질문 id 오름차순, 답은 최신순). archived면 보관한 묶음 질문의 답 (#460). */
    List<InterviewAnswer> findAnswersOfInterview(
            @Param("interviewId") long interviewId, @Param("archived") boolean archived);

    /**
     * PENDING을 DONE으로 (피드백·등급·feedback_at, FR-1e 대조·점수). 이미 끝났거나 지워졌으면 0 (AC5).
     *
     * @param claims 주장별 대조 (FR-1e AC53). 대조가 실패했으면 null
     * @param rubric 항목 점수 (FR-1e AC56). 대조가 실패했으면 null
     */
    int completeAnswer(
            @Param("id") long id,
            @Param("grade") FeedbackGrade grade,
            @Param("feedback") StoredFeedback feedback,
            @Param("claims") AnswerClaim[] claims,
            @Param("rubric") AnswerRubric rubric,
            @Param("now") LocalDateTime now,
            @Param("attempt") Integer attempt);

    /** PENDING을 FAILED로. 이미 끝났으면 0. */
    int markAnswerFailed(
            @Param("id") long id,
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now,
            @Param("attempt") Integer attempt);

    /** FAILED를 PENDING으로 되돌리고 실패 코드를 비운다 (AC10). */
    int resetAnswerFailed(@Param("id") long id, @Param("now") LocalDateTime now);

    /** PENDING 답을 모두 FAILED로 (서버 재시작, AC11). */
    int failAllPendingAnswers(
            @Param("errorCode") String errorCode,
            @Param("now") LocalDateTime now,
            @Param("before") LocalDateTime before);

    /** 실행기에서 시작한 시각 (UC-1 S2). 감시는 이 시각부터 재고, 시작 전 대기는 세지 않는다. 바꾼 행 수. */
    int markStarted(@Param("id") long id, @Param("now") LocalDateTime now);

    /** 실행기에서 시작한 시각 (UC-1 S2). 감시는 이 시각부터 재고, 시작 전 대기는 세지 않는다. 바꾼 행 수. */
    int markAnswerStarted(@Param("id") long id, @Param("now") LocalDateTime now);

    /**
     * 내 프로젝트별 설명 준비도 (NU-3 AC17). 최근에 분석한 프로젝트 순(최신 미삭제 분석 시각 내림차순, 같으면 프로젝트 id 내림차순) {@code
     * limit}개, 프로젝트마다 그 최신 분석의 지금 질문 묶음(보관 제외)을 센다. 답은 원래 질문의 답(꼬리 답 제외)만 본다.
     */
    List<InterviewReadinessResponse.ProjectReadiness> findReadiness(
            @Param("userId") long userId, @Param("limit") int limit);
}
