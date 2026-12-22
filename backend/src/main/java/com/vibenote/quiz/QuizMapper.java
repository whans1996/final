package com.vibenote.quiz;

import com.vibenote.quiz.domain.Quiz;
import com.vibenote.quiz.domain.QuizAttempt;
import com.vibenote.quiz.domain.QuizQuestion;
import com.vibenote.quiz.domain.WrongNoteRow;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * SQL: resources/mapper/quiz/QuizMapper.xml. quizzes·quiz_questions·quiz_attempts·quiz_answers
 * (F-14).
 */
@Mapper
public interface QuizMapper {

    void insertQuiz(Quiz quiz);

    /** questions가 비면 부르지 않는다 (VALUES가 빈 SQL 오류). 순서대로 넣어 id 순서 = 문항 번호가 된다. */
    void insertQuestions(
            @Param("quizId") long quizId, @Param("questions") List<GeneratedQuestion> questions);

    /** AX-1 AC29: 보강 문항을 {@code origin=EXPANDED}로 덧붙인다. questions가 비면 부르지 않는다. */
    void insertExpandedQuestions(
            @Param("quizId") long quizId, @Param("questions") List<GeneratedQuestion> questions);

    /** UX-8a AC6: 흐름 확인 문항을 {@code origin=FLOW}로 덧붙인다. questions가 비면 부르지 않는다. */
    void insertFlowQuestions(
            @Param("quizId") long quizId, @Param("questions") List<FlowQuizQuestion> questions);

    /**
     * 그 퀴즈 문항 id 가운데 가장 큰 것 (숨김 포함, 없으면 0). 덧붙이기 전에 불러 새 문항을 가른다 (FR-1d AC44). 잠금 읽기라 트랜잭션 앞쪽 스냅숏이
     * 아니라 커밋된 최신 값을 본다.
     */
    long maxQuestionId(@Param("quizId") long quizId);

    /** 그 퀴즈에 근거 있는 보이는 문항이 있는지 (FR-1d AC44). */
    boolean existsVisibleGrounded(@Param("quizId") long quizId);

    /** id가 {@code afterId}보다 큰 보이는 문항 가운데 근거 없는 것을 {@code now}로 숨긴다 (FR-1d AC44). 숨긴 행 수. */
    int hideUngroundedAfter(
            @Param("quizId") long quizId,
            @Param("afterId") long afterId,
            @Param("now") LocalDateTime now);

    Optional<Quiz> findByAnalysis(@Param("analysisId") long analysisId);

    /** 미삭제 분석의 퀴즈와 분석 주인 id({@code ownerId}). 없거나 분석이 삭제됐으면 empty. 권한은 호출자가 본다 (F-20b AC5). */
    Optional<Quiz> findActive(@Param("quizId") long quizId);

    /** 숨기지 않은 문항, id 오름차순 (WP-7 AC19). 풀이·채점·조회는 이것만 쓴다. */
    List<QuizQuestion> findQuestions(@Param("quizId") long quizId);

    /** 숨긴 문항까지 모두, id 오름차순. 지난 풀이 기록이 그때 문항을 그대로 보이게 쓴다. */
    List<QuizQuestion> findAllQuestions(@Param("quizId") long quizId);

    /** 숨긴 문항, id 오름차순 (주인에게만 보인다, WP-7 AC19). */
    List<QuizQuestion> findHiddenQuestions(@Param("quizId") long quizId);

    /** 그 퀴즈 행을 잠근다 (문항 숨김을 줄 세워 보이는 문항이 0개가 되지 않게). */
    Long lockQuiz(@Param("quizId") long quizId);

    /** 그 퀴즈 문항의 숨김 여부를 바꾼다. 바뀐 행 수(그 퀴즈 문항이 아니면 0). */
    int updateHidden(
            @Param("quizId") long quizId,
            @Param("questionId") long questionId,
            @Param("hiddenAt") LocalDateTime hiddenAt);

    /** UC-2 AC12: 신고 인정으로 무효가 된 문항인지. */
    boolean isInvalidated(@Param("quizId") long quizId, @Param("questionId") long questionId);

    /** UC-2 AC12: 퀴즈의 무효 문항 id. */
    List<Long> findInvalidatedQuestionIds(@Param("quizId") long quizId);

    /** 그 퀴즈 문항 수 (숨김 포함, WP-7 AC20 분석당 상한). */
    int countAllQuestions(@Param("quizId") long quizId);

    /** 그 문항이 그 퀴즈에 있는지(숨김 포함). */
    boolean existsQuestion(@Param("quizId") long quizId, @Param("questionId") long questionId);

    /** 그 퀴즈 문항이 다루는 검수 중(DRAFT) 카드 id (L-1c AC6). */
    List<Long> findDraftConceptIds(@Param("quizId") long quizId);

    /** TR-1 AC6: 흐름 문항들의 단계 파일에 연결된 카드 (숨긴 연결·숨김 카드 제외). questionIds가 비면 부르지 않는다. */
    List<FlowStepConcept> findFlowStepConcepts(
            @Param("analysisId") long analysisId,
            @Param("questionIds") Collection<Long> questionIds);

    /** 내 가장 최근 풀이 ({@code created_at}, 같으면 id가 큰 것). */
    Optional<QuizAttempt> findLastAttempt(
            @Param("quizId") long quizId, @Param("userId") long userId);

    /** 그 퀴즈의 내 풀이 최신순({@code created_at} 내림차순, 같으면 id 내림차순) {@code limit}개 (L-1b AC1). */
    List<QuizAttempt> findAttempts(
            @Param("quizId") long quizId, @Param("userId") long userId, @Param("limit") int limit);

    /** 그 퀴즈의 내 풀이 하나. 남의 풀이·다른 퀴즈의 풀이·없는 id면 empty (L-1b AC4). */
    Optional<QuizAttempt> findAttempt(
            @Param("quizId") long quizId,
            @Param("userId") long userId,
            @Param("attemptId") long attemptId);

    /** 풀이의 답 (문항 id 오름차순). */
    List<AnswerRow> findAnswers(@Param("attemptId") long attemptId);

    /** 지금 열 수 있는 분석에서 내 마지막 답이 틀린 문항 수 (L-1b AC5·AC7·AC8). */
    int countWrongNotes(@Param("userId") long userId);

    /** 위 문항을 마지막으로 답한 시각 내림차순 → 문항 id 오름차순으로 {@code limit}개. */
    List<WrongNoteRow> findWrongNotes(@Param("userId") long userId, @Param("limit") int limit);

    void insertAttempt(QuizAttempt attempt);

    /** answers가 비면 부르지 않는다. */
    void insertAnswers(
            @Param("attemptId") long attemptId, @Param("answers") List<AnswerRow> answers);

    /** quiz_answers 행. */
    record AnswerRow(long questionId, int selectedIndex, boolean correct, boolean confident) {}

    /** #464 AC1: 이 풀이의 답 가운데 [from, to)에 같은 회원이 다른 풀이로 답하지 않은 문항 수. */
    int countFirstAnswersOfDay(
            @Param("userId") long userId,
            @Param("attemptId") long attemptId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    /** #464 AC7: {@code conceptIds} 가운데 [from, to)에 그 회원이 한 번이라도 틀린 개념 id. */
    List<Long> findConceptsAnsweredWrong(
            @Param("userId") long userId,
            @Param("conceptIds") Collection<Long> conceptIds,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    /** TR-1 AC6: [from, to)에 그 회원이 틀린 흐름 문항 (숨긴 문항 제외). */
    List<WrongFlowQuestion> findFlowQuestionsAnsweredWrong(
            @Param("userId") long userId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    record WrongFlowQuestion(long analysisId, long questionId) {}
}
