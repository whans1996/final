package com.vibenote.llm;

import java.util.List;

/**
 * 글을 벡터로 바꾼다 (WP-11 K2 지연 임베딩, docs/specs/WP-11-qa-search.md 6절). 빈은 {@link EmbeddingConfig}가 하나만
 * 만든다: Gemini 키가 있고 {@code llm.provider}가 mock이 아니면 {@link GeminiEmbeddingClient}, 아니면 {@link
 * NoopEmbeddingClient}(쓸 수 없음 → 호출부가 키워드 순서를 쓴다).
 *
 * <p>{@code @Transactional} 안에서 부르지 않는다 ({@link LlmClient}와 같은 이유).
 */
public interface EmbeddingClient {

    /** 실제로 부를 수 있는지. false면 {@link #embed}를 부르지 않는다. */
    boolean enabled();

    /** 벡터를 저장·재사용할 때 함께 적는 모델 이름. */
    String model();

    /**
     * 한 번의 일괄 요청으로 임베딩한다. 첫 글은 질문({@code RETRIEVAL_QUERY}), 나머지는 문서({@code RETRIEVAL_DOCUMENT})다.
     *
     * @param query 질문
     * @param documents 코드 조각 원문 (빈 목록 가능)
     * @param userId 사용량 기록용 (모르면 null)
     * @param analysisId 사용량 기록용 (모르면 null)
     * @return {@code [질문 벡터, 문서 벡터...]}. 실패하면 {@link LlmUnavailableException}
     */
    List<float[]> embed(String query, List<String> documents, Long userId, Long analysisId);

    /**
     * 문서만 미리 임베딩한다 (AX-1 AC30). 기본 구현은 첫 문서를 질문 자리에 한 번 더 넣고 그 벡터를 버린다.
     *
     * @return 문서 순서의 벡터
     */
    default List<float[]> embedDocuments(List<String> documents, Long userId, Long analysisId) {
        if (documents.isEmpty()) {
            return List.of();
        }
        List<float[]> all = embed(documents.get(0), documents, userId, analysisId);
        return all.subList(1, all.size());
    }
}
