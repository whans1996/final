package com.vibenote.quiz;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.quiz.domain.Quiz;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 생성한 퀴즈 저장 (F-14 AC1)과 퀴즈 상태 기록 (L-1a AC4·AC5). LLM 호출과 분리한 짧은 트랜잭션이다. 상태는 분석 도메인({@link
 * AnalysisService})이 쓰고 이 트랜잭션에 참여한다.
 */
@Service
public class QuizSaveService {

    private final QuizMapper mapper;
    private final AnalysisService analysisService;
    private final Clock clock;

    public QuizSaveService(QuizMapper mapper, AnalysisService analysisService, Clock clock) {
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.clock = clock;
    }

    /** QUIZ 단계: 문항이 있으면 quizzes 1행과 문항을 넣고 READY, 비었으면 FAILED를 같은 트랜잭션으로 기록한다. */
    @Transactional
    public void save(long analysisId, List<GeneratedQuestion> questions) {
        save(analysisId, new QuizGenerator.Result(questions, 0, false, null));
    }

    /** 생성 결과를 저장한다. 문항이 없으면 FAILED와 실패 이유를 함께 기록한다 (#559). */
    @Transactional
    public void save(long analysisId, QuizGenerator.Result result) {
        // WP-4 AC9: 그사이 취소·중단·삭제됐으면 퀴즈를 남기지 않는다
        if (!analysisService.lockInProgress(analysisId)) {
            return;
        }
        List<GeneratedQuestion> questions = result.questions();
        analysisService.updateQuizStatus(
                analysisId, questions.isEmpty() ? QuizStatus.FAILED : QuizStatus.READY);
        if (questions.isEmpty()) {
            analysisService.updateQuizFailReason(analysisId, result.failReason());
        }
        insert(analysisId, questions);
    }

    /**
     * 재생성 결과 (L-1a AC5·AC6·AC8). 분석이 아직 GENERATING이고 삭제되지 않았을 때만 상태를 바꾸고, 문항이 있으면 READY와 퀴즈를 한
     * 트랜잭션으로 넣는다. 그사이 삭제·탈퇴했으면 아무것도 하지 않는다.
     */
    @Transactional
    public void saveRegenerated(
            long analysisId, List<GeneratedQuestion> questions, Integer attempt) {
        saveRegenerated(analysisId, new QuizGenerator.Result(questions, 0, false, null), attempt);
    }

    /** {@link #saveRegenerated(long, List, Integer)}와 같고, 문항이 없으면 실패 이유도 기록한다 (#559). */
    @Transactional
    public void saveRegenerated(long analysisId, QuizGenerator.Result result, Integer attempt) {
        List<GeneratedQuestion> questions = result.questions();
        QuizStatus status = questions.isEmpty() ? QuizStatus.FAILED : QuizStatus.READY;
        // UC-1: 실행 번호가 다르면(감시가 실패시킨 뒤 다시 요청됨) 이 옛 실행의 결과는 버린다
        if (analysisService.finishQuizRegeneration(analysisId, status, attempt)) {
            if (questions.isEmpty()) {
                analysisService.updateQuizFailReason(analysisId, result.failReason());
            }
            insert(analysisId, questions);
        }
    }

    /**
     * 문항 더 만들기 결과 (WP-7 AC20). 아직 GENERATING이고 삭제되지 않았을 때만 READY로 돌리고, 문항이 있으면 지금 퀴즈에 덧붙인다 (빈 결과여도
     * 지금 문항이 있으니 READY).
     */
    @Transactional
    public void saveMore(
            long analysisId, long quizId, List<GeneratedQuestion> questions, Integer attempt) {
        // AU-1 AC5: 하나도 못 만들었으면 READY로 돌리되 쓴 횟수는 돌려준다
        if (analysisService.finishQuizRegeneration(
                        analysisId, QuizStatus.READY, attempt, questions.isEmpty())
                && !questions.isEmpty()) {
            long after = lockAndMaxId(quizId);
            mapper.insertQuestions(quizId, questions);
            hideUngrounded(quizId, after);
        }
    }

    /**
     * 전체 파일 보강 문항 (AX-1 AC29). 퀴즈가 있으면 뒤에 덧붙이고(기존 문항·풀이 기록은 그대로), 없으면 퀴즈를 만들고 READY로 둔다. 비면 아무것도 하지
     * 않는다.
     */
    @Transactional
    public void appendExpanded(long analysisId, List<GeneratedQuestion> questions) {
        if (questions.isEmpty()) {
            return;
        }
        Quiz quiz = mapper.findByAnalysis(analysisId).orElse(null);
        if (quiz == null) {
            quiz = Quiz.of(analysisId, LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
            mapper.insertQuiz(quiz);
            analysisService.updateQuizStatus(analysisId, QuizStatus.READY);
        }
        long after = lockAndMaxId(quiz.getId());
        mapper.insertExpandedQuestions(quiz.getId(), questions);
        hideUngrounded(quiz.getId(), after);
    }

    /**
     * 흐름 확인 문항 (UX-8a AC6·AC8). 분석 퀴즈가 있으면 뒤에 덧붙이고(기존 문항·풀이 기록은 그대로) true, 퀴즈가 없으면(생성 실패) 아무것도 하지
     * 않고 false다. 흐름 단원 저장 트랜잭션 안에서 부른다.
     */
    @Transactional
    public boolean appendFlow(long analysisId, List<FlowQuizQuestion> questions) {
        Quiz quiz = mapper.findByAnalysis(analysisId).orElse(null);
        if (quiz == null) {
            return false;
        }
        if (!questions.isEmpty()) {
            long after = lockAndMaxId(quiz.getId());
            mapper.insertFlowQuestions(quiz.getId(), questions);
            hideUngrounded(quiz.getId(), after);
        }
        return true;
    }

    /** questions가 비면 아무것도 하지 않는다. */
    private void insert(long analysisId, List<GeneratedQuestion> questions) {
        if (questions.isEmpty()) {
            return;
        }
        Quiz quiz = Quiz.of(analysisId, LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        mapper.insertQuiz(quiz);
        mapper.insertQuestions(quiz.getId(), questions);
        hideUngrounded(quiz.getId(), 0);
    }

    /** 덧붙이기 전: 퀴즈 행을 잠가(덧붙이기·숨김을 줄 세움) 지금 문항 id 상한을 얻는다. 이보다 큰 id가 이번에 넣은 문항이다. */
    private long lockAndMaxId(long quizId) {
        mapper.lockQuiz(quizId);
        return mapper.maxQuestionId(quizId);
    }

    /**
     * FR-1d AC44: 이번에 넣은 문항(id > afterId) 가운데 근거 줄이 없는 것을 지금 시각으로 숨긴다. 퀴즈에 근거 있는 보이는 문항이 하나도
     * 없으면(근거를 저장하기 전 형식) 숨기지 않는다: 퀴즈가 통째로 비지 않게. 그전에 있던 문항(주인이 되살린 것 포함)은 건드리지 않는다. 주인은 문항 관리(WP-7
     * AC19)에서 되살릴 수 있다.
     */
    private void hideUngrounded(long quizId, long afterId) {
        if (mapper.existsVisibleGrounded(quizId)) {
            mapper.hideUngroundedAfter(
                    quizId, afterId, LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        }
    }
}
