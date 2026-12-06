package com.vibenote.recommendation;

import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.llm.LlmBudget;
import com.vibenote.llm.LlmBudgetExceededException;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 카드 여러 장의 추천 이유를 LLM 1회로 만든다 (F-16 AC5·AC6). 형식 오류는 1회 재시도하고, 그래도 틀리거나 LLM이 응답하지 못하면 빈 맵을 돌려준다
 * (호출자가 규칙 문장으로 채운다).
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient} 주석).
 */
@Component
class RecommendationReasonGenerator {

    /**
     * 생성 결과 (WP-4 AC3·AC4).
     *
     * @param reasons 카드 id → 정리한 이유. 못 받은 카드는 없다
     * @param succeeded LLM이 형식에 맞게 답했는지. 형식 오류·실패면 false (실패 유예 판단)
     * @param called 공급자를 실제로 불렀는지. 비상 스위치·전체 하루 상한(비용 가드)으로 막혔으면 false라 호출로 세지 않는다 (AC3, Codex 리뷰)
     */
    record Generated(Map<Long, String> reasons, boolean succeeded, boolean called) {
        static Generated blocked() {
            return new Generated(Map.of(), false, false);
        }
    }

    private static final Logger log = LoggerFactory.getLogger(RecommendationReasonGenerator.class);

    private final LlmClient llm;
    private final PromptTemplates templates;
    private final LlmBudget budget;

    RecommendationReasonGenerator(LlmClient llm, PromptTemplates templates, LlmBudget budget) {
        this.llm = llm;
        this.templates = templates;
        this.budget = budget;
    }

    /**
     * @param cards 이유가 필요한 카드 (최대 10장, 추천 순서)
     * @return 카드 id → 정리한 이유(못 받은 카드는 없다)와 성공 여부
     */
    Generated generate(long userId, Level level, List<ScoredConcept> cards) {
        // 접수(mayCall) 뒤 대기열에 있는 동안 다른 요청이 전체 상한을 채웠으면 부르지 않는다
        if (!budget.available()) {
            return Generated.blocked();
        }
        List<ScoredConcept> asked = cards.stream().limit(RecommendationPrompts.MAX_CARDS).toList();
        Set<Long> ids = asked.stream().map(c -> c.concept().id()).collect(Collectors.toSet());
        String prompt =
                templates.render(
                        LlmStage.RECOMMEND,
                        level,
                        Map.of("cards", RecommendationPrompts.cards(asked, level)));
        LlmRequest request = new LlmRequest(LlmStage.RECOMMEND, level, prompt, userId, null);
        // 공급자까지 간 호출 수 (형식 오류 재시도 포함). 비용 가드가 막은 시도는 세지 않는다 (AC3·AC4, Codex 리뷰)
        AtomicInteger reached = new AtomicInteger();
        LlmClient counted =
                r -> {
                    try {
                        LlmResponse response = llm.complete(r);
                        reached.incrementAndGet();
                        return response;
                    } catch (LlmBudgetExceededException e) {
                        throw e;
                    } catch (RuntimeException e) {
                        reached.incrementAndGet();
                        throw e;
                    }
                };
        try {
            return LlmJsonCall.call(
                            counted, request, root -> RecommendationResponseParser.parse(root, ids))
                    .map(reasons -> new Generated(reasons, true, true))
                    .orElseGet(
                            () -> {
                                log.warn("회원 {} 추천 이유: 형식 오류로 규칙 문장 사용", userId);
                                return new Generated(Map.of(), false, true);
                            });
        } catch (BusinessException e) {
            if (reached.get() == 0) {
                // 한 번도 공급자까지 가지 않았다 (비용 가드가 첫 시도부터 막음): 호출로 세지 않는다
                log.info("회원 {} 추천 이유: 비용 가드로 막혀 규칙 문장 사용", userId);
                return Generated.blocked();
            }
            log.warn("회원 {} 추천 이유: LLM 실패로 규칙 문장 사용 ({})", userId, e.getErrorCode());
            return new Generated(Map.of(), false, true);
        }
    }
}
