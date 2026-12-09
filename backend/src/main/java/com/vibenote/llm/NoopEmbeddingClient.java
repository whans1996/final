package com.vibenote.llm;

import java.util.List;

/** 임베딩을 쓸 수 없을 때(Gemini 키 없음·mock 프로필). 호출부는 키워드 순서를 그대로 쓴다 (WP-11 AC24). */
public class NoopEmbeddingClient implements EmbeddingClient {

    @Override
    public boolean enabled() {
        return false;
    }

    @Override
    public String model() {
        return "none";
    }

    @Override
    public List<float[]> embed(String query, List<String> documents, Long userId, Long analysisId) {
        throw new IllegalStateException("임베딩을 쓸 수 없습니다");
    }
}
