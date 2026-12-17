package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** AX-1 AC15 캐시 키 모델 이름 (PR 리뷰: 날짜가 붙은 응답 모델 이름 때문에 운영에서 캐시가 맞지 않던 문제). */
class LlmModelNamesTest {

    @Test
    void AC15_날짜가_붙은_응답_모델은_요청한_모델_이름으로_저장해_다음_조회와_맞춘다() {
        assertThat(LlmModelNames.cacheModel("gpt-4.1-mini", "gpt-4.1-mini-2025-04-14"))
                .isEqualTo("gpt-4.1-mini");
        assertThat(LlmModelNames.cacheModel("gpt-4.1-mini", "gpt-4.1-mini"))
                .isEqualTo("gpt-4.1-mini");
    }

    @Test
    void AC15_폴백으로_다른_모델이_답하면_그_응답_이름을_남겨_요청_모델_캐시에_섞이지_않는다() {
        assertThat(LlmModelNames.cacheModel("gpt-4.1-mini", "qwen2.5-coder:7b"))
                .isEqualTo("qwen2.5-coder:7b");
        // 같은 이름으로 시작해도 날짜 접미사가 아니면 다른 모델이다
        assertThat(LlmModelNames.cacheModel("gpt-4.1", "gpt-4.1-mini-2025-04-14"))
                .isEqualTo("gpt-4.1-mini-2025-04-14");
        assertThat(LlmModelNames.cacheModel("gpt-4.1", "gpt-4.1-20250414")).isEqualTo("gpt-4.1");
    }

    @Test
    void AC15_응답_모델이_없으면_요청한_이름을_쓴다() {
        assertThat(LlmModelNames.cacheModel("gpt-4.1", null)).isEqualTo("gpt-4.1");
        assertThat(LlmModelNames.cacheModel("gpt-4.1", " ")).isEqualTo("gpt-4.1");
    }
}
