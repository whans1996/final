package com.vibenote.prompteval;

import static com.vibenote.prompteval.GradeFixtures.JSON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmResponse;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * E-2 AC4~AC6: v1(기준선)·v2 합성 보고서(dev DS-02-01)의 블라인드 쌍 비교. v2 출력에는 "설명:", v1 출력에는 "요약:"이 있어 가짜 판정이
 * 고를 수 있다.
 */
class PairwiseJudgeTest {

    @TempDir Path dir;

    static final double EPS = 1e-3;

    ObjectNode v2() {
        ObjectNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        report.put("provider", "gms");
        report.put("model", "gpt-new-model");
        return report;
    }

    ObjectNode v1() {
        ObjectNode report = GradeFixtures.baseline(GradeFixtures.zip(dir));
        report.put("provider", "gms");
        report.put("model", "gpt-old-model");
        return report;
    }

    JsonNode judge(LlmClient client) {
        return JSON.valueToTree(
                new PairwiseJudge(client, 42).judge(v2(), v1(), new LinkedHashMap<>()));
    }

    @Test
    void AC4_같은_fixture와_공급자의_기준선을_고른다() {
        ObjectNode other = v1();
        other.put("fixture", "DS-02-02");
        ObjectNode ollama = v1();
        ollama.put("provider", "ollama");
        ObjectNode juniorOnly = v1();
        juniorOnly.putArray("levels").add("junior");
        ObjectNode first = v1();
        first.put("_pick", "first");
        ObjectNode last = v1();
        last.put("_pick", "last");
        // 같은 저장소를 개요 단계만 다시 돌린 보고서는 파일 이름이 뒤여도 고르지 않는다 (12-02 리뷰, 단계도 같아야 함)
        ObjectNode overviewOnly = v1();
        overviewOnly.put("stage", "overview");

        // 같은 fixture·공급자·단계 중 돌린 수준이 가장 많은 것, 같으면 목록(파일 이름순) 마지막
        JsonNode picked =
                PairwiseJudge.baseline(
                        v2(), List.of(other, first, juniorOnly, last, ollama, overviewOnly));
        assertThat(picked.path("_pick").asString()).isEqualTo("last");
        assertThat(PairwiseJudge.baseline(v2(), List.of(juniorOnly, other)).path("levels").size())
                .isEqualTo(1);
        assertThat(PairwiseJudge.baseline(v2(), List.of(other, ollama, overviewOnly))).isNull();

        // levels가 없는 보고서는 results의 수준 수로 센다: 수준 둘만 남긴 것보다 세 수준 보고서를 고른다
        ObjectNode noLevelsTwo = v1();
        noLevelsTwo.remove("levels");
        ((ObjectNode) noLevelsTwo.path("results")).remove("senior");
        noLevelsTwo.put("_pick", "two");
        ObjectNode noLevelsThree = v1();
        noLevelsThree.remove("levels");
        noLevelsThree.put("_pick", "three");
        assertThat(
                        PairwiseJudge.baseline(v2(), List.of(noLevelsThree, noLevelsTwo))
                                .path("_pick")
                                .asString())
                .isEqualTo("three");
    }

    @Test
    void AC4_한쪽에만_있는_단위는_unmatched로_센다() {
        List<String> prompts = new ArrayList<>();

        JsonNode pairwise = judge(FakeJudge.client(prompts));

        // 양쪽에 있는 key: 개요·ArticlesApi·POST 흐름 3개 × 3수준 + 퀴즈 3수준 = 12쌍, 호출은 (3 + 3) × 2
        // 한쪽에만: ArticleCommandService(v2)·ArticleMapper(v1)·GET 흐름(v1) × 3수준 = 9
        assertThat(prompts).hasSize(12);
        assertThat(pairwise.path("judged").asInt()).isEqualTo(12);
        assertThat(pairwise.path("unmatched").asInt()).isEqualTo(9);
        assertThat(pairwise.path("v2Wins").asInt()).isEqualTo(12);
        assertThat(pairwise.path("winRate").asDouble()).isEqualTo(1.0);
        assertThat(pairwise.path("byStage").path("file").path("judged").asInt()).isEqualTo(3);
        assertThat(pairwise.path("byStage").path("quiz").path("judged").asInt()).isEqualTo(3);
        assertThat(PairwiseJudge.calls(v2(), v1())).isEqualTo(12);
    }

    @Test
    void AC4_기준선이_없으면_기준선_없음() {
        ObjectNode other = v1();
        other.put("fixture", "DS-02-02");
        List<String> prompts = new ArrayList<>();

        JsonNode scores =
                JSON.valueToTree(
                                new EvalGrader(Optional.of(FakeJudge.client(prompts)), 42)
                                        .grade(v2(), null, List.of(other)))
                        .path("scores");

        assertThat(scores.path("pairwise").asString()).isEqualTo(PairwiseJudge.NO_BASELINE);
        assertThat(prompts).noneMatch(p -> p.startsWith(FakeJudge.PAIRWISE));
        // 기준선을 주지 않으면 쌍 비교 자체가 없다
        JsonNode without =
                JSON.valueToTree(
                                new EvalGrader(Optional.of(FakeJudge.client(new ArrayList<>())), 42)
                                        .grade(v2(), null))
                        .path("scores");
        assertThat(without.has("pairwise")).isFalse();
    }

    @Test
    void AC5_두_번_같은_쪽이면_승_엇갈리면_무승부() {
        // 개요: 첫 호출은 v2, 두 번째는 v1 → 엇갈림 3. 퀴즈 junior: 첫 호출 tie → 무승부(엇갈림 아님). ArticlesApi senior: 두
        // 번 다 v1
        Map<String, Integer> seen = new LinkedHashMap<>();
        LlmClient client =
                FakeJudge.client(
                        new ArrayList<>(),
                        pairs -> {
                            String unit = unitOf(pairs);
                            int nth = seen.merge(unit, 1, Integer::sum);
                            return pairs.stream()
                                    .map(
                                            pair -> {
                                                if (unit.equals("overview")) {
                                                    return nth == 1 ? pair.v2() : pair.v1();
                                                }
                                                if (unit.equals("quiz-junior") && nth == 1) {
                                                    return "tie";
                                                }
                                                if (unit.equals("file")
                                                        && pair.id().equals("senior")) {
                                                    return pair.v1();
                                                }
                                                return pair.v2();
                                            })
                                    .toList();
                        });

        JsonNode pairwise = judge(client);

        assertThat(pairwise.path("judged").asInt()).isEqualTo(12);
        assertThat(pairwise.path("v2Wins").asInt()).isEqualTo(7);
        assertThat(pairwise.path("v1Wins").asInt()).isEqualTo(1);
        assertThat(pairwise.path("ties").asInt()).isEqualTo(4);
        assertThat(pairwise.path("inconsistent").asInt()).isEqualTo(3);
        JsonNode overview = pairwise.path("byStage").path("overview");
        assertThat(overview.path("ties").asInt()).isEqualTo(3);
        assertThat(overview.path("inconsistent").asInt()).isEqualTo(3);
        assertThat(overview.path("winRate").asDouble()).isCloseTo(0.5, within(EPS));
        assertThat(pairwise.path("byStage").path("file").path("v1Wins").asInt()).isEqualTo(1);
        assertThat(pairwise.path("byStage").path("quiz").path("ties").asInt()).isEqualTo(1);
    }

    /** 프롬프트 항목으로 단위를 알아낸다 (개요는 readingOrder 줄, 퀴즈는 문항 번호, 파일은 "API", 흐름은 나머지). */
    static String unitOf(List<FakeJudge.Pair> pairs) {
        String a = pairs.get(0).a();
        if (a.contains("읽는 순서")) {
            return "overview";
        }
        if (a.startsWith("문항 1")) {
            return "quiz-" + pairs.get(0).id();
        }
        return a.contains("게시글 API") ? "file" : "flow";
    }

    @Test
    void AC5_형식_오류_key는_빼고_센다() {
        // ArticlesApi 첫 호출이 두 번 다 형식 오류 → 그 key의 3쌍을 빼고 두 번째 순서 호출도 하지 않는다
        int[] call = {0};
        List<String> prompts = new ArrayList<>();
        LlmClient fake = FakeJudge.client(prompts);
        LlmClient client =
                request -> {
                    boolean file =
                            request.prompt().startsWith(FakeJudge.PAIRWISE)
                                    && request.prompt().contains("게시글 API");
                    if (file) {
                        call[0]++;
                        return new LlmResponse("{\"pairs\":[]}", "gemini-test", 1, 1);
                    }
                    return fake.complete(request);
                };

        JsonNode pairwise = judge(client);

        assertThat(call[0]).isEqualTo(2);
        assertThat(prompts).hasSize(10);
        assertThat(pairwise.path("excluded").asInt()).isEqualTo(3);
        assertThat(pairwise.path("judged").asInt()).isEqualTo(9);
        assertThat(pairwise.path("byStage").path("file").path("judged").asInt()).isZero();
        assertThat(pairwise.path("byStage").path("file").path("winRate").isNull()).isTrue();
    }

    @Test
    void AC5_최상위가_쌍_배열이어도_읽는다() {
        // 판정 모델이 {"pairs":[...]} 대신 배열만 내는 경우 (12-02 dev 실호출에서 기준표 판정이 그랬다)
        List<String> prompts = new ArrayList<>();
        LlmClient fake = FakeJudge.client(prompts);
        String prefix = "{\"pairs\":";
        LlmClient client =
                request -> {
                    String content = fake.complete(request).content();
                    return new LlmResponse(
                            content.substring(prefix.length(), content.length() - 1),
                            "gemini-test",
                            1,
                            1);
                };

        JsonNode pairwise = judge(client);

        assertThat(prompts).hasSize(12);
        assertThat(pairwise.path("judged").asInt()).isEqualTo(12);
        assertThat(pairwise.path("excluded").asInt()).isZero();
    }

    @Test
    void AC5_승률은_무승부를_반으로_센다() {
        // 모두 tie면 승률 0.5, 절반 v1이면 그만큼 내려간다
        JsonNode ties =
                judge(
                        FakeJudge.client(
                                new ArrayList<>(),
                                pairs -> pairs.stream().map(p -> "tie").toList()));
        assertThat(ties.path("ties").asInt()).isEqualTo(12);
        assertThat(ties.path("inconsistent").asInt()).isZero();
        assertThat(ties.path("winRate").asDouble()).isCloseTo(0.5, within(EPS));

        JsonNode v1Wins =
                judge(
                        FakeJudge.client(
                                new ArrayList<>(),
                                pairs -> pairs.stream().map(FakeJudge.Pair::v1).toList()));
        assertThat(v1Wins.path("v1Wins").asInt()).isEqualTo(12);
        assertThat(v1Wins.path("winRate").asDouble()).isZero();
    }

    @Test
    void AC6_프롬프트에_버전과_모델_이름이_없다() {
        List<String> prompts = new ArrayList<>();

        judge(FakeJudge.client(prompts));

        assertThat(prompts).isNotEmpty();
        for (String prompt : prompts) {
            assertThat(prompt)
                    .doesNotContain(
                            "v1",
                            "v2",
                            "V1",
                            "V2",
                            "기준선",
                            "gpt-new-model",
                            "gpt-old-model",
                            "DS-02-01-all",
                            "DS-02-01-v1",
                            GradeFixtures.FIXTURE);
        }
    }

    @Test
    void AC6_같은_seed면_순서가_같고_두번째는_반대다() {
        List<String> first = new ArrayList<>();
        List<String> second = new ArrayList<>();

        new PairwiseJudge(FakeJudge.client(first), 42).judge(v2(), v1(), new LinkedHashMap<>());
        new PairwiseJudge(FakeJudge.client(second), 42).judge(v2(), v1(), new LinkedHashMap<>());

        assertThat(first).isEqualTo(second);
        // 호출은 key마다 (첫 순서, 뒤집은 순서)로 붙어 온다
        boolean v2FirstSomewhere = false;
        boolean v1FirstSomewhere = false;
        for (int i = 0; i < first.size(); i += 2) {
            List<FakeJudge.Pair> a = FakeJudge.pairs(first.get(i));
            List<FakeJudge.Pair> b = FakeJudge.pairs(first.get(i + 1));
            assertThat(b).hasSameSizeAs(a);
            for (int j = 0; j < a.size(); j++) {
                assertThat(b.get(j).id()).isEqualTo(a.get(j).id());
                assertThat(b.get(j).a()).isEqualTo(a.get(j).b());
                assertThat(b.get(j).b()).isEqualTo(a.get(j).a());
                v2FirstSomewhere |= a.get(j).aIsV2();
                v1FirstSomewhere |= !a.get(j).aIsV2();
            }
        }
        // seed로 섞으므로 v2가 늘 A인 것은 아니다
        assertThat(v2FirstSomewhere && v1FirstSomewhere).isTrue();

        boolean anyDiffers = false;
        for (long seed = 1; seed <= 10 && !anyDiffers; seed++) {
            List<String> other = new ArrayList<>();
            new PairwiseJudge(FakeJudge.client(other), seed)
                    .judge(v2(), v1(), new LinkedHashMap<>());
            anyDiffers = !other.equals(first);
        }
        assertThat(anyDiffers).as("seed가 다르면 순서가 달라진다").isTrue();
    }
}
