package com.vibenote.quiz;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.quiz.domain.Quiz;
import com.vibenote.quiz.domain.QuizQuestion;
import com.vibenote.quiz.dto.QuizMoreRequest;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 퀴즈 재생성 1회 (L-1a AC5·AC6). F-14 QUIZ 단계와 같은 입력(연결 개념·선별 파일·분석 수준)으로 LLM을 트랜잭션 밖에서 부르고 결과만 짧은
 * 트랜잭션으로 저장한다. 빈 결과·예기치 못한 예외는 FAILED이고 사용한 횟수는 돌려준다 (AU-1 AC5, L-1a AC6에서 바꿈). 짧은 작업
 * 실행기(quickExecutor) 스레드에서 부른다.
 */
@Component
public class QuizRegenerationRunner {

    private static final Logger log = LoggerFactory.getLogger(QuizRegenerationRunner.class);

    private final AnalysisService analysisService;
    private final AnalysisConceptService analysisConceptService;
    private final QuizGenerator generator;
    private final QuizSaveService quizSaveService;
    private final QuizMapper quizMapper;

    public QuizRegenerationRunner(
            AnalysisService analysisService,
            AnalysisConceptService analysisConceptService,
            QuizGenerator generator,
            QuizSaveService quizSaveService,
            QuizMapper quizMapper) {
        this.analysisService = analysisService;
        this.analysisConceptService = analysisConceptService;
        this.generator = generator;
        this.quizSaveService = quizSaveService;
        this.quizMapper = quizMapper;
    }

    public void run(long analysisId) {
        run(analysisId, QuizMoreRequest.DEFAULT_COUNT, QuizDifficulty.NORMAL);
    }

    /** 퀴즈가 없으면(FAILED) 다시 만들고, 있으면(READY) {@code count}개를 {@code difficulty}로 덧붙인다 (WP-7 AC20). */
    public void run(long analysisId, int count, QuizDifficulty difficulty) {
        Integer attempt = null;
        try {
            if (!analysisService.isQuizRegenerating(analysisId)) {
                // 그사이 삭제·탈퇴했으면 결과를 버리게 되므로 LLM을 부르지 않는다 (AC8)
                log.info("분석 {}이 삭제됐거나 재생성 중이 아니어서 퀴즈 재생성을 멈춤", analysisId);
                return;
            }
            // UC-1: 이 실행의 번호. 감시가 실패시킨 뒤 다시 요청되면 번호가 바뀌어 이 실행의 저장·실패 기록은 버려진다
            attempt = analysisService.quizAttempt(analysisId);
            Analysis analysis = analysisService.findForPipeline(analysisId);
            Optional<Quiz> existing = quizMapper.findByAnalysis(analysisId);
            if (existing.isPresent()) {
                long quizId = existing.get().getId();
                List<String> asked =
                        quizMapper.findAllQuestions(quizId).stream()
                                .map(QuizQuestion::question)
                                .toList();
                quizSaveService.saveMore(
                        analysisId,
                        quizId,
                        generator.generateMore(
                                analysis,
                                analysisConceptService.findForQuiz(analysisId),
                                analysisService.findFiles(analysisId),
                                count,
                                difficulty,
                                asked),
                        attempt);
                return;
            }
            quizSaveService.saveRegenerated(
                    analysisId,
                    generator.generateChecked(
                            analysis,
                            analysisConceptService.findForQuiz(analysisId),
                            analysisService.findFiles(analysisId)),
                    attempt);
        } catch (RuntimeException e) {
            log.error("분석 {} 퀴즈 재생성 오류", analysisId, e);
            analysisService.failQuizRegeneration(analysisId, attempt);
        } catch (Error e) {
            // GENERATING으로 남으면 화면이 계속 폴링하므로 FAILED로 바꾸고 스레드에는 그대로 알린다 (AnalysisPipeline과 같음)
            log.error("분석 {} 퀴즈 재생성 치명적 오류", analysisId, e);
            analysisService.failQuizRegeneration(analysisId, attempt);
            throw e;
        }
    }
}
