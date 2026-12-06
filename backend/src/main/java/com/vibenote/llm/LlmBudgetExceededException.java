package com.vibenote.llm;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;

/**
 * 비용 가드({@link GuardedLlmClient})가 공급자를 부르지 않고 막았다 (비상 스위치·전체 하루 상한, WP-2).
 *
 * <p>응답·처리는 폴백까지 실패한 것과 같은 {@code LLM_503}이다. 호출 횟수를 세는 곳(WP-4 추천 이유 하루 한도·실패 유예)이 "공급자를 부르지 않았다"를
 * 예외 종류로 구분할 수 있게 따로 둔다. 예외 뒤 예산을 다시 조회해 추측하면, 상한 직전의 마지막 호출이 실패했을 때 그 호출을 놓친다 (WP-4 Codex 리뷰).
 */
public class LlmBudgetExceededException extends BusinessException {

    public LlmBudgetExceededException() {
        super(ErrorCode.LLM_503);
    }
}
