package com.vibenote.analysis.qa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.vibenote.analysis.full.FullRunMapper;
import com.vibenote.common.IntegrationTestBase;
import com.vibenote.common.TestBlobs;
import com.vibenote.common.TestProjects;
import com.vibenote.llm.EmbeddingClient;
import com.vibenote.llm.LlmBudget;
import com.vibenote.llm.NoopEmbeddingClient;
import com.vibenote.user.UserService;
import com.vibenote.user.dto.SignupRequest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.Query;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * AX-1 C4 AC30·AC31 저장소 전체 미리 임베딩과 벡터 후보. 해시 기반 결정적 가짜 임베딩(낱말 주머니)을 쓰고, "꼬리표"는 "tag"와 같은 낱말로
 * 본다(키워드로는 못 찾고 벡터로만 찾는 질문을 만들려고).
 */
class FullEmbedderTest extends IntegrationTestBase {

    static final String MODEL = "fake-embed-ax1";
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    @Autowired ChunkEmbeddingMapper embeddings;
    @Autowired CodeQuestionMapper questions;
    @Autowired FullRunMapper runs;
    @Autowired UserService userService;
    @Autowired JdbcTemplate jdbc;

    final LlmBudget budget = mock(LlmBudget.class);
    final HashEmbedding fake = new HashEmbedding();
    private String nonce;

    @BeforeEach
    void setUp() {
        given(budget.available()).willReturn(true);
        nonce = UUID.randomUUID().toString();
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM code_chunk_embeddings WHERE model = ?", MODEL);
        jdbc.update("DELETE FROM users WHERE email LIKE '%@ax1emb.test'");
    }

    /** 낱말마다 해시로 16차원 중 한 칸에 1을 더한다. "tag"가 든 낱말(과 "꼬리표")은 0번 칸이다. */
    static class HashEmbedding implements EmbeddingClient {
        private static final Pattern WORD = Pattern.compile("[A-Za-z가-힣]+");
        final List<List<String>> calls = new ArrayList<>();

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
            calls.add(documents);
            List<float[]> out = new ArrayList<>();
            out.add(vector(query));
            documents.forEach(d -> out.add(vector(d)));
            return out;
        }

        static float[] vector(String text) {
            float[] v = new float[16];
            Matcher m = WORD.matcher(text);
            while (m.find()) {
                String w = m.group().toLowerCase(Locale.ROOT);
                if (w.contains("tag") || w.equals("꼬리표")) {
                    v[0] += 3;
                } else {
                    v[1 + Math.floorMod(w.hashCode(), 15)] += 1;
                }
            }
            return v;
        }
    }

    private long analysis() {
        long userId =
                userService.signup(
                        new SignupRequest(
                                "u" + nonce.substring(0, 8) + "@ax1emb.test",
                                "vibe1234",
                                "emb" + nonce.substring(0, 6),
                                "JUNIOR"));
        jdbc.update(
                "INSERT INTO analyses (user_id, project_id, source_type, project_name, title,"
                        + " level, status, is_public, full_analysis, created_at) VALUES (?, ?,"
                        + " 'ZIP', 'todo-app', 'todo-app', 'JUNIOR', 'DONE', 0, 1, ?)",
                userId,
                TestProjects.zip(jdbc, userId),
                LocalDateTime.now(KST).withNano(0));
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM analyses WHERE user_id = ?", Long.class, userId);
    }

    private long userOf(long analysisId) {
        return jdbc.queryForObject(
                "SELECT user_id FROM analyses WHERE id = ?", Long.class, analysisId);
    }

    private long file(long analysisId, String path, boolean selected, String body) {
        jdbc.update(
                "INSERT INTO analysis_files (analysis_id, path, layer, selected, content_hash)"
                        + " VALUES (?, ?, 'service', ?, SHA2(?, 256))",
                analysisId,
                path,
                selected,
                TestBlobs.put(jdbc, body));
        return jdbc.queryForObject(
                "SELECT id FROM analysis_files WHERE analysis_id = ? AND path = ?",
                Long.class,
                analysisId,
                path);
    }

    /** 파일에 간단 해설 요약을 붙인다 (file_digests + analysis_files.digest_* 키). */
    private void digest(long fileId, String summary) {
        String hash =
                jdbc.queryForObject(
                        "SELECT content_hash FROM analysis_files WHERE id = ?",
                        String.class,
                        fileId);
        jdbc.update(
                "INSERT IGNORE INTO file_digests (content_hash, prompt_version, model, kind, role,"
                        + " summary, created_at) VALUES (?, 'test-v1', 'mock', 'CODE', '역할', ?,"
                        + " NOW())",
                hash,
                summary);
        jdbc.update(
                "UPDATE analysis_files SET digest_hash = ?, digest_prompt_version = 'test-v1',"
                        + " digest_model = 'mock' WHERE id = ?",
                hash,
                fileId);
    }

    private void embedDone(long analysisId) {
        runs.insertRun(
                analysisId,
                "[{\"phase\":\"EMBED\",\"status\":\"DONE\",\"done\":1,\"total\":1,\"failed\":0}]",
                LocalDateTime.now(KST).withNano(0));
    }

    /** 선별 Todo 파일 하나, 선별 밖 Tag 파일 하나, 원문에 tag가 없지만 요약에 "꼬리표"가 든 Labels 파일 하나. */
    private long sample() {
        long id = analysis();
        long todo =
                file(
                        id,
                        "be/web/TodoController.java",
                        true,
                        "// " + nonce + "\npublic class TodoController {\n    void list() {}\n}\n");
        file(
                id,
                "be/web/TagController.java",
                false,
                "// " + nonce + "\npublic class TagController {\n    void tags() {}\n}\n");
        long labels =
                file(
                        id,
                        "be/util/Labels.java",
                        false,
                        "// " + nonce + "\npublic class Labels {\n    void mark() {}\n}\n");
        digest(todo, "할 일 목록을 돌려주는 컨트롤러입니다 " + nonce);
        digest(labels, "꼬리표 꼬리표 이름을 정리하는 도우미입니다 " + nonce);
        return id;
    }

    private FullEmbedder embedder(EmbeddingClient client) {
        return new FullEmbedder(client, embeddings, questions, budget);
    }

    @Test
    void AC30_모든_조각과_요약을_미리_임베딩하고_있는_것은_다시_부르지_않는다() {
        long id = sample();
        List<int[]> progress = new ArrayList<>();

        FullEmbedder.Result first =
                embedder(fake)
                        .embed(
                                userOf(id),
                                id,
                                (done, total, failed) ->
                                        progress.add(new int[] {done, total, failed}));

        // 파일 3개 × 조각 1개 + 요약 2개
        assertThat(first.skipped()).isFalse();
        assertThat(first.total()).isEqualTo(5);
        assertThat(first.done()).isEqualTo(5);
        assertThat(first.failed()).isZero();
        assertThat(fake.calls).hasSize(1);
        assertThat(fake.calls.get(0)).hasSize(5);
        assertThat(progress).isNotEmpty();
        assertThat(progress.get(progress.size() - 1)).containsExactly(5, 5, 0);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_chunk_embeddings WHERE model = ?",
                                Integer.class,
                                MODEL))
                .isEqualTo(5);

        fake.calls.clear();
        FullEmbedder.Result second = embedder(fake).embed(userOf(id), id, (d, t, f) -> {});

        assertThat(second.done()).isEqualTo(5);
        assertThat(fake.calls).isEmpty();
    }

    @Test
    void AC7_AC30_설정_파일은_미리_임베딩하지_않는다_PR_리뷰() {
        long id = sample();
        file(
                id,
                "be/resources/application.yml",
                false,
                "# " + nonce + "\nspring:\n  datasource:\n    password: abc123\n");

        FullEmbedder.Result r = embedder(fake).embed(userOf(id), id, (d, t, f) -> {});

        assertThat(r.total()).isEqualTo(5);
        assertThat(fake.calls).hasSize(1);
        assertThat(fake.calls.get(0)).noneMatch(text -> text.contains("abc123"));
    }

    @Test
    void AC30_임베딩을_쓸_수_없으면_건너뛴다() {
        long id = sample();

        FullEmbedder.Result r =
                embedder(new NoopEmbeddingClient()).embed(userOf(id), id, (d, t, f) -> {});

        assertThat(r.skipped()).isTrue();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_chunk_embeddings WHERE model = ?",
                                Integer.class,
                                MODEL))
                .isZero();
    }

    @Test
    void AC17_예산이_다되면_건너뜀이_아니라_예산_소진으로_알린다_Codex_리뷰() {
        long id = sample();
        given(budget.available()).willReturn(false);

        FullEmbedder.Result r = embedder(fake).embed(userOf(id), id, (d, t, f) -> {});

        assertThat(r.skipped()).isFalse();
        assertThat(r.budgetOut()).isTrue();
        assertThat(fake.calls).isEmpty();
    }

    @Test
    void AC17_묶음_호출이_실패한_뒤_예산이_다됐으면_남은_것을_세고_예산_소진으로_알린다_Codex_리뷰() {
        long id = sample();
        java.util.concurrent.atomic.AtomicBoolean out =
                new java.util.concurrent.atomic.AtomicBoolean();
        given(budget.available()).willAnswer(inv -> !out.get());
        EmbeddingClient failing =
                new EmbeddingClient() {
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
                        out.set(true);
                        throw new IllegalStateException("budget");
                    }
                };

        FullEmbedder.Result r = embedder(failing).embed(userOf(id), id, (d, t, f) -> {});

        assertThat(r.budgetOut()).isTrue();
        assertThat(r.failed()).isEqualTo(r.total() - r.done());
    }

    private List<String> retrieve(long id, String question) {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put(QaChat.ANALYSIS_ID, id);
        ctx.put(QaChat.USER_ID, userOf(id));
        ctx.put(QaChat.SELECTED_ONLY, false);
        CodeChunkDocumentRetriever retriever =
                new CodeChunkDocumentRetriever(
                        questions,
                        new EmbeddingReranker(fake, embeddings, budget),
                        embeddings,
                        200);
        return retriever.retrieve(Query.builder().text(question).context(ctx).build()).stream()
                .map(Document::getMetadata)
                .map(m -> (String) m.get("path"))
                .toList();
    }

    @Test
    void AC31_벡터_후보_EMBED가_끝난_분석은_키워드에_없는_조각과_요약이_걸린_파일을_후보로_더한다() {
        long id = sample();
        embedder(fake).embed(userOf(id), id, (d, t, f) -> {});

        // EMBED 전: 낱말 "꼬리표"가 원문에 없으므로 후보가 없다
        assertThat(retrieve(id, "꼬리표 처리")).isEmpty();

        embedDone(id);
        List<String> paths = retrieve(id, "꼬리표 처리");

        assertThat(paths).contains("be/web/TagController.java", "be/util/Labels.java");
        // 벡터·요약이 가까운 파일이 먼저다
        assertThat(paths.get(0)).isIn("be/web/TagController.java", "be/util/Labels.java");
    }

    @Test
    void AC31_벡터_후보_임베딩을_쓸_수_없으면_키워드_순서_그대로다() {
        long id = sample();
        embedDone(id);
        given(budget.available()).willReturn(false);

        assertThat(retrieve(id, "꼬리표 처리")).isEmpty();
        assertThat(retrieve(id, "TodoController")).first().isEqualTo("be/web/TodoController.java");
    }
}
