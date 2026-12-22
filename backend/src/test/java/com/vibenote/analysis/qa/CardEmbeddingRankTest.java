package com.vibenote.analysis.qa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.vibenote.common.IntegrationTestBase;
import com.vibenote.llm.EmbeddingClient;
import com.vibenote.llm.LlmBudget;
import com.vibenote.llm.NoopEmbeddingClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * FR-1c AC40 (이슈 586): 개념 카드를 질문과의 임베딩 유사도로 다시 고른다. 가짜 임베딩으로 결정적으로 검사한다
 * (docs/specs/FR-1-flow-redesign.md 2.3절).
 */
class CardEmbeddingRankTest extends IntegrationTestBase {

    static final String MODEL = "fake-embed-fr1c-card";
    static final double MIN = 0.65;

    @Autowired ChunkEmbeddingMapper mapper;
    @Autowired JdbcTemplate jdbc;

    final LlmBudget budget = mock(LlmBudget.class);

    @BeforeEach
    void budgetLeft() {
        given(budget.available()).willReturn(true);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM code_chunk_embeddings WHERE model = ?", MODEL);
    }

    /** 뜻이 "되돌리기"인 글은 (1,0,0), "화면"은 (0,1,0), 그 밖은 (0,0,1). 보낸 글을 기록한다. */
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
            if (text.contains("취소") || text.contains("되돌")) return new float[] {1, 0, 0};
            if (text.contains("화면")) return new float[] {0, 1, 0};
            return new float[] {0, 0, 1};
        }
    }

    static final String QUESTION = "실패하면 앞에서 한 일도 같이 취소되나요?";

    /** 카드 이름(FR1c취소버튼)이 그대로 든 질문: 낱말 점수가 걸린다 */
    static final String NAMED = "FR1c취소버튼을 누르면 실패한 일도 같이 취소되나요?";

    final QaCard tx = new QaCard(901L, "FR1c원자성카드", "여러 작업을 한 단위로 묶어 모두 되돌린다", "데이터베이스 구현");
    final QaCard ui = new QaCard(902L, "FR1c컴포넌트카드", "화면을 나눈 조각", null);
    final QaCard etc = new QaCard(903L, "FR1c기타카드", "아무 상관 없는 이야기", null);

    @Test
    void FR1c_AC40_키워드가_안_겹쳐도_뜻이_가까운_카드가_2장_안에_들고_먼_카드는_빠진다() {
        List<QaCard> cards = List.of(ui, etc, tx);
        // 키워드 점수만으로는 한 장도 고르지 못한다
        assertThat(ConceptCardRetriever.pick(cards, QUESTION, null)).isEmpty();

        CardEmbeddingRanker ranker = new CardEmbeddingRanker(new FakeEmbedding(), mapper, budget);
        Map<Long, Double> similarity = ranker.similarities(QUESTION, cards, 1L, 2L);

        assertThat(similarity.get(tx.id())).isEqualTo(1.0);
        assertThat(similarity.get(ui.id())).isZero();
        assertThat(ConceptCardRetriever.pick(cards, QUESTION, null, similarity, MIN))
                .containsExactly(tx);
    }

    @Test
    void FR1c_AC40_유사도_높은_순으로_줄_세우고_키워드가_걸린_카드는_남기며_서랍에_연_카드는_맨_앞이다() {
        QaCard keyword = new QaCard(904L, "FR1c취소버튼", "화면의 버튼", null);
        QaCard opened = new QaCard(905L, "FR1c열린카드", "아무 상관 없는 이야기", null);
        List<QaCard> cards = List.of(keyword, ui, tx, opened);
        Map<Long, Double> similarity =
                Map.of(keyword.id(), 0.2, ui.id(), 0.1, tx.id(), 0.9, opened.id(), 0.0);

        // 연 카드가 맨 앞, 그다음 유사도 순 (최대 2장)
        assertThat(ConceptCardRetriever.pick(cards, NAMED, opened.id(), similarity, MIN))
                .containsExactly(opened, tx);
        // 유사도가 기준보다 낮아도 이름이 질문 낱말과 겹친 카드는 남는다 (유사도 높은 카드 뒤)
        assertThat(ConceptCardRetriever.pick(cards, NAMED, null, similarity, MIN))
                .containsExactly(tx, keyword);
        // 유사도가 없으면(임베딩 꺼짐) 예전 키워드 순서 그대로
        assertThat(ConceptCardRetriever.pick(cards, NAMED, null, Map.of(), MIN))
                .containsExactlyElementsOf(ConceptCardRetriever.pick(cards, NAMED, null));
    }

    @Test
    void FR1c_AC40_카드_벡터를_저장해_다시_쓰고_카드_글이_바뀌면_그_카드만_다시_임베딩한다() {
        FakeEmbedding fake = new FakeEmbedding();
        CardEmbeddingRanker ranker = new CardEmbeddingRanker(fake, mapper, budget);

        ranker.similarities(QUESTION, List.of(tx, ui), 1L, 2L);
        assertThat(fake.calls.get(0))
                .containsExactly(
                        QUESTION, CardEmbeddingRanker.text(tx), CardEmbeddingRanker.text(ui));
        assertThat(CardEmbeddingRanker.text(tx))
                .isEqualTo("FR1c원자성카드\n여러 작업을 한 단위로 묶어 모두 되돌린다\nNCS: 데이터베이스 구현");
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_chunk_embeddings WHERE model = ?",
                                Integer.class,
                                MODEL))
                .isEqualTo(2);

        // 다른 분석·다른 회원의 질문: 저장한 벡터를 쓰고 질문만 보낸다
        Map<Long, Double> again = ranker.similarities("화면은 어디서 그리나요?", List.of(tx, ui), 7L, 8L);
        assertThat(fake.calls.get(1)).containsExactly("화면은 어디서 그리나요?");
        assertThat(again.get(ui.id())).isEqualTo(1.0);

        // 카드 요약이 바뀌면 해시가 달라져 그 카드만 다시 보낸다
        QaCard edited = new QaCard(tx.id(), tx.name(), "실패하면 모두 취소한다", tx.ncsNames());
        ranker.similarities(QUESTION, List.of(edited, ui), 1L, 2L);
        assertThat(fake.calls.get(2)).containsExactly(QUESTION, CardEmbeddingRanker.text(edited));
    }

    @Test
    void FR1c_AC40_임베딩을_쓸_수_없거나_실패하면_빈_결과라_키워드_점수만_쓴다() {
        List<QaCard> cards = List.of(tx, ui);
        // mock 프로필·키 없음
        assertThat(
                        new CardEmbeddingRanker(new NoopEmbeddingClient(), mapper, budget)
                                .similarities(QUESTION, cards, 1L, 2L))
                .isEmpty();
        // 실패
        FakeEmbedding broken = new FakeEmbedding();
        broken.fail = true;
        assertThat(
                        new CardEmbeddingRanker(broken, mapper, budget)
                                .similarities(QUESTION, cards, 1L, 2L))
                .isEmpty();
        // 비상 스위치·하루 상한: 부르지 않는다
        given(budget.available()).willReturn(false);
        FakeEmbedding idle = new FakeEmbedding();
        assertThat(
                        new CardEmbeddingRanker(idle, mapper, budget)
                                .similarities(QUESTION, cards, 1L, 2L))
                .isEmpty();
        assertThat(idle.calls).isEmpty();
        // 카드가 없으면 질문도 보내지 않는다
        given(budget.available()).willReturn(true);
        assertThat(
                        new CardEmbeddingRanker(idle, mapper, budget)
                                .similarities(QUESTION, List.of(), 1L, 2L))
                .isEmpty();
        assertThat(idle.calls).isEmpty();
    }

    @Test
    void FR1c_AC40_한_질문에서_새로_임베딩하는_카드는_상한까지만_보내고_나머지는_유사도_없이_둔다() {
        List<QaCard> many = new ArrayList<>();
        for (int i = 0; i < CardEmbeddingRanker.MAX_NEW + 3; i++) {
            many.add(new QaCard(1000L + i, "FR1c카드" + i, "되돌리는 이야기 " + i, null));
        }
        FakeEmbedding fake = new FakeEmbedding();
        CardEmbeddingRanker ranker = new CardEmbeddingRanker(fake, mapper, budget);

        Map<Long, Double> first = ranker.similarities(QUESTION, many, 1L, 2L);
        assertThat(fake.calls.get(0)).hasSize(1 + CardEmbeddingRanker.MAX_NEW);
        assertThat(first).hasSize(CardEmbeddingRanker.MAX_NEW);

        // 다음 질문 때 나머지를 임베딩한다
        Map<Long, Double> second = ranker.similarities(QUESTION, many, 1L, 2L);
        assertThat(fake.calls.get(1)).hasSize(1 + 3);
        assertThat(second).hasSize(many.size());
    }
}
