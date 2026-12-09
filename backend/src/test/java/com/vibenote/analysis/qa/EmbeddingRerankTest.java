package com.vibenote.analysis.qa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.llm.EmbeddingClient;
import com.vibenote.llm.LlmBudget;
import com.vibenote.llm.LlmUnavailableException;
import com.vibenote.llm.NoopEmbeddingClient;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** WP-11 K2 지연 임베딩 재정렬 (docs/specs/WP-11-qa-search.md AC23·AC24). 가짜 임베딩으로 결정적으로 검사한다. */
class EmbeddingRerankTest extends IntegrationTestBase {

    static final String MODEL = "fake-embed-wp11";

    @Autowired ChunkEmbeddingMapper mapper;
    @Autowired JdbcTemplate jdbc;

    final LlmBudget budget = mock(LlmBudget.class);

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM code_chunk_embeddings WHERE model = ?", MODEL);
    }

    /** "alpha"가 든 글은 (1,0), "beta"는 (0,1), 둘 다 없으면 (1,1). 보낸 글을 기록한다. */
    static class FakeEmbedding implements EmbeddingClient {
        final List<List<String>> calls = new ArrayList<>();
        boolean fail;

        @Override
        public boolean enabled() {
            return true;
        }

        @Override
        public String model() {
            return MODEL;
        }

        @Override
        public List<float[]> embed(
                String query, List<String> documents, Long userId, Long analysisId) {
            List<String> sent = new ArrayList<>();
            sent.add(query);
            sent.addAll(documents);
            calls.add(sent);
            if (fail) throw new IllegalStateException("boom");
            return sent.stream().map(FakeEmbedding::vector).toList();
        }

        static float[] vector(String text) {
            if (text.contains("alpha")) return new float[] {1, 0};
            if (text.contains("beta")) return new float[] {0, 1};
            return new float[] {1, 1};
        }
    }

    static CodeChunk chunk(long fileId, String text) {
        return new CodeChunk(fileId, "f" + fileId, 1, 1, text);
    }

    @Test
    void AC23_질문과_벡터가_없는_조각만_한_번에_임베딩하고_유사도로_다시_줄_세운다() {
        given(budget.available()).willReturn(true);
        FakeEmbedding fake = new FakeEmbedding();
        EmbeddingReranker reranker = new EmbeddingReranker(fake, mapper, budget);
        List<CodeChunk> keyword =
                List.of(chunk(1, "alpha one"), chunk(2, "beta two"), chunk(3, "alpha three"));

        List<CodeChunk> ranked = reranker.rerank("beta?", keyword, 1L, 2L);

        assertThat(ranked).extracting(CodeChunk::fileId).containsExactly(2L, 1L, 3L);
        assertThat(fake.calls).hasSize(1);
        assertThat(fake.calls.get(0))
                .containsExactly("beta?", "alpha one", "beta two", "alpha three");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_chunk_embeddings WHERE model = ?",
                                Long.class,
                                MODEL))
                .isEqualTo(3L);

        // 같은 내용 조각은 다른 분석(다른 파일 id)에서도 다시 임베딩하지 않는다
        reranker.rerank("alpha?", List.of(chunk(9, "beta two"), chunk(8, "gamma")), 1L, 3L);
        assertThat(fake.calls.get(1)).containsExactly("alpha?", "gamma");
        assertThat(
                        EmbeddingReranker.decode(
                                mapper.findVectors(List.of(chunk(0, "beta two").hash()), MODEL)
                                        .get(0)
                                        .vector()))
                .containsExactly(0f, 1f);
    }

    @Test
    void AC24_쓸_수_없거나_하루_상한이거나_실패하면_키워드_순서_그대로() {
        List<CodeChunk> keyword = List.of(chunk(1, "alpha"), chunk(2, "beta"));

        assertThat(
                        new EmbeddingReranker(new NoopEmbeddingClient(), mapper, budget)
                                .rerank("beta", keyword, 1L, 1L))
                .isSameAs(keyword);

        given(budget.available()).willReturn(false);
        FakeEmbedding fake = new FakeEmbedding();
        assertThat(new EmbeddingReranker(fake, mapper, budget).rerank("beta", keyword, 1L, 1L))
                .isSameAs(keyword);
        assertThat(fake.calls).isEmpty();

        given(budget.available()).willReturn(true);
        fake.fail = true;
        assertThat(new EmbeddingReranker(fake, mapper, budget).rerank("beta", keyword, 1L, 1L))
                .isSameAs(keyword);
        assertThat(fake.calls).hasSize(1);
    }

    @Test
    void AC24_공급자_예외도_키워드_순서로_돌린다() {
        given(budget.available()).willReturn(true);
        EmbeddingClient broken =
                new FakeEmbedding() {
                    @Override
                    public List<float[]> embed(String q, List<String> d, Long u, Long a) {
                        throw new LlmUnavailableException("Gemini 임베딩 응답 형식 오류");
                    }
                };
        List<CodeChunk> keyword = List.of(chunk(1, "alpha"), chunk(2, "beta"));
        assertThat(new EmbeddingReranker(broken, mapper, budget).rerank("beta", keyword, 1L, 1L))
                .isSameAs(keyword);
    }

    @Test
    void 벡터는_float32_little_endian으로_저장한다() {
        float[] v = {1.5f, -2f, 0f};
        assertThat(EmbeddingReranker.decode(EmbeddingReranker.encode(v))).containsExactly(v);
        assertThat(EmbeddingReranker.encode(new float[] {1f}))
                .containsExactly(0, 0, (byte) 0x80, 0x3f);
        assertThat(EmbeddingReranker.cosine(new float[] {1, 0}, new float[] {0, 1})).isZero();
        assertThat(EmbeddingReranker.cosine(new float[] {1, 0}, null)).isZero();
    }
}
