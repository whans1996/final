package com.vibenote.analysis.flow.unit;

import com.vibenote.analysis.full.RouteStep;
import com.vibenote.analysis.full.StaticRoute;
import com.vibenote.interview.FlowInterviewQuestion;
import com.vibenote.interview.InterviewService;
import com.vibenote.quiz.QuizSaveService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 선택 단원 생성 결과를 한 트랜잭션으로 저장한다 (FR-1d AC46): 단원 행(이름·한 줄·단계·DONE) → 확인 문항(분석 퀴즈에 덧붙임) → 면접 질문. ROUTE
 * 단원 저장({@link FlowUnitSaver})과 같은 문항·질문 규칙을 쓰되 다른 단원은 지우지 않는다.
 */
@Service
public class FlowUnitCustomSaver {

    private final FlowUnitMapper mapper;
    private final QuizSaveService quizSaveService;
    private final InterviewService interviewService;

    FlowUnitCustomSaver(
            FlowUnitMapper mapper,
            QuizSaveService quizSaveService,
            InterviewService interviewService) {
        this.mapper = mapper;
        this.quizSaveService = quizSaveService;
        this.interviewService = interviewService;
    }

    /**
     * @return 저장했으면 true. 그사이 FAILED가 됐으면(오래 걸려 정리됨·분석 삭제) 단원·확인 문항·면접 질문을 아무것도 쓰지 않고 false
     */
    @Transactional
    public boolean complete(
            FlowUnitRow unit,
            StaticRoute route,
            CustomUnitParser.Draft custom,
            FlowUnitGenerator.Generated generated,
            Map<Long, String> contents,
            String model) {
        // 첫 문장으로 분석을 잠근다: 같은 분석의 다른 선택 단원 완료가 끝난 뒤에 읽어야 면접 행·번호가 겹치지 않고,
        // 그사이 삭제됐으면 단원이 FAILED라 아래 completeCustom이 0행이다
        mapper.lockAnalysis(unit.analysisId());
        FlowUnitDraft d = generated.draft();
        List<FlowUnitStep> steps =
                route.steps().stream()
                        .map(
                                s -> {
                                    String why = custom.why().get(s.order());
                                    return FlowUnitStep.of(
                                            s, why != null ? why : d.why().get(s.order()));
                                })
                        .toList();
        int updated =
                mapper.completeCustom(
                        unit.id(),
                        custom.title(),
                        custom.oneLine() != null ? custom.oneLine() : d.oneLine(),
                        FlowUnitJson.write(steps),
                        custom.grounded() && generated.grounded(),
                        FlowUnitCustomGenerator.PROMPT_VERSION,
                        model);
        if (updated == 0) {
            return false;
        }
        // 예측 문항의 오답 후보로 같은 분석의 다른 단원 단계도 넘긴다 (그 단원 문항은 만들지 않는다)
        List<FlowCheckBuilder.Unit> units = new ArrayList<>();
        units.add(new FlowCheckBuilder.Unit(unit.id(), route.steps(), d));
        for (FlowUnitRow other : mapper.findUnits(unit.analysisId())) {
            if (other.id() != unit.id() && other.done()) {
                List<RouteStep> otherSteps =
                        other.stepList().stream().map(FlowUnitStep::asRouteStep).toList();
                units.add(new FlowCheckBuilder.Unit(other.id(), otherSteps, null));
            }
        }
        // 문항을 담을 퀴즈가 없으면 확인 단계 없는 단원이 되므로 되돌리고 FAILED로 둔다 (요청 때 막지만 그사이 지워진 경우)
        if (!quizSaveService.appendFlow(
                unit.analysisId(), FlowCheckBuilder.build(units, contents))) {
            throw new IllegalStateException("선택 단원 " + unit.id() + ": 확인 문항을 담을 퀴즈가 없음");
        }
        List<FlowInterviewQuestion> interview =
                d.interview().stream()
                        .limit(FlowUnitSaver.INTERVIEW_PER_FLOW)
                        .map(q -> FlowUnitSaver.question(unit.id(), d, q, route.steps()))
                        .toList();
        interviewService.attachFlowQuestions(unit.analysisId(), interview);
        return true;
    }

    /**
     * 커밋 뒤(AFTER_COMMIT) 리스너에서도 불리므로 따로 커밋한다 (PR #592 Codex, SelfExplanationSaveService.markFailed와
     * 같음).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void fail(long unitId) {
        mapper.failCustom(unitId);
    }

    /** 서버 재시작: 만들던 선택 단원을 모두 FAILED로. 바꾼 수를 돌려준다. */
    @Transactional
    public int failInterrupted() {
        return mapper.failInterruptedCustom();
    }
}
