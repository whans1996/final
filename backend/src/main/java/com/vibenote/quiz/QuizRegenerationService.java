package com.vibenote.quiz;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.quiz.domain.Quiz;
import com.vibenote.quiz.dto.QuizMoreRequest;
import com.vibenote.quiz.dto.QuizRegenerationResponse;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 퀴즈 재생성 요청 접수 (L-1a AC5·AC7). 상태 전환은 조건부 UPDATE 한 문장이고, 생성은 커밋 뒤 짧은 작업 실행기에서 한다 ({@link
 * QuizRegenerationLauncher}).
 */
@Service
public class QuizRegenerationService {

    /** 분석당 문항 상한 (WP-7 AC20, 숨긴 문항 포함). */
    static final int MAX_QUESTIONS_PER_QUIZ = 30;

    static final String MAX_QUESTIONS_MESSAGE = "문항은 분석당 30개까지예요.";

    private final AnalysisService analysisService;
    private final QuizProperties properties;
    private final ApplicationEventPublisher events;
    private final QuizMapper quizMapper;

    public QuizRegenerationService(
            AnalysisService analysisService,
            QuizProperties properties,
            ApplicationEventPublisher events,
            QuizMapper quizMapper) {
        this.analysisService = analysisService;
        this.properties = properties;
        this.events = events;
        this.quizMapper = quizMapper;
    }

    public QuizRegenerationResponse request(long userId, long analysisId) {
        return request(userId, analysisId, new QuizMoreRequest(null, null));
    }

    /**
     * 내 DONE 분석의 실패한 퀴즈를 다시 만들기 시작한다. 시작하지 못하면 분석을 다시 읽어 사유를 고른다: 없거나 남의 것(팀 공유 포함)·삭제됨은
     * ANALYSIS_404, DONE이 아니거나 퀴즈가 FAILED가 아님은 QUIZ_409, 횟수 소진은 QUIZ_429.
     *
     * <p>WP-7 AC20: 퀴즈 행이 있으면(READY) 문항 더 만들기다. 같은 횟수를 쓰고, 덧붙인 뒤 문항이 {@value
     * #MAX_QUESTIONS_PER_QUIZ}개를 넘으면 QUIZ_409(details.count)로 롤백한다 (횟수도 그대로).
     */
    @Transactional
    public QuizRegenerationResponse request(long userId, long analysisId, QuizMoreRequest more) {
        int max = properties.maxRegenerations();
        Optional<Quiz> quiz = quizMapper.findByAnalysis(analysisId);
        boolean started =
                quiz.isPresent()
                        ? analysisService.startQuizAppend(userId, analysisId, max)
                        : analysisService.startQuizRegeneration(userId, analysisId, max);
        if (!started) {
            Analysis analysis =
                    analysisService
                            .findOwned(userId, analysisId)
                            .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
            QuizStatus startable = quiz.isPresent() ? QuizStatus.READY : QuizStatus.FAILED;
            if (analysis.getStatus() != AnalysisStatus.DONE
                    || analysis.getQuizStatus() != startable
                    || analysis.getQuizRegenerationsUsed() < max) {
                throw new BusinessException(ErrorCode.QUIZ_409);
            }
            throw new BusinessException(
                    ErrorCode.QUIZ_429,
                    ErrorCode.QUIZ_429.message().replace("{limit}", String.valueOf(max)),
                    null);
        }
        int used =
                analysisService
                        .findOwned(userId, analysisId)
                        .map(Analysis::getQuizRegenerationsUsed)
                        .orElse(max);
        if (quiz.isPresent()
                && quizMapper.countAllQuestions(quiz.get().getId()) + more.countValue()
                        > MAX_QUESTIONS_PER_QUIZ) {
            throw new BusinessException(ErrorCode.QUIZ_409, Map.of("count", MAX_QUESTIONS_MESSAGE));
        }
        events.publishEvent(
                new QuizRegenerationRequestedEvent(
                        analysisId, more.countValue(), more.difficultyValue()));
        return new QuizRegenerationResponse(
                analysisId,
                QuizStatus.GENERATING,
                Math.max(0, max - used),
                quiz.isPresent() ? QuizRegenerationMode.APPEND : QuizRegenerationMode.CREATE);
    }
}
