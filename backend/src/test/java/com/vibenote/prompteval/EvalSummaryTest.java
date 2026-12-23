package com.vibenote.prompteval;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.node.ObjectNode;

/** E-1 AC10: 채점 결과 여러 개를 공급자 × 오염 그룹으로 묶은 요약. 요약에는 점수·개수만 쓴다. */
class EvalSummaryTest {

    @TempDir Path dir;

    Map<String, Object> graded(String provider, String contamination) {
        return graded(provider, "eval", contamination, GradeFixtures.FIXTURE);
    }

    /** 합성 보고서를 채점한 결과. 그룹 키(분할·오염)와 중복 판단용 fixture id만 바꾼다. */
    Map<String, Object> graded(String provider, String split, String contamination, String id) {
        ObjectNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        report.put("fixture", id);
        report.put("provider", provider);
        report.put("split", split);
        report.put("contamination", contamination);
        return new EvalGrader(Optional.empty(), 42).grade(report, GradeFixtures.label());
    }

    /** v2 하한을 모두 넘는 채점 결과 (손으로 만든 값). */
    static Map<String, Object> passing(String provider, String contamination) {
        Map<String, Object> scores = new LinkedHashMap<>();
        scores.put("A", Map.of("overview", Map.of("firstPass", 1.0, "ok", 1.0)));
        scores.put("B", Map.of("unknownPath", 0.0, "unknownSymbol", 0.0, "forbiddenHits", 0));
        scores.put("D", Map.of("accuracy", 0.8, "judged", 9, "excluded", 0, "judge", "gemini"));
        scores.put("E", Map.of("mechanical", 1.0, "uniqueAnswer", 1.0, "questions", 6));
        scores.put("evidence", Map.of("valid", 0.95, "checked", 20));
        Map<String, Object> grade = new LinkedHashMap<>();
        grade.put("fixture", "DS-02-01");
        grade.put("provider", provider);
        grade.put("stage", "all");
        grade.put("split", "eval");
        grade.put("contamination", contamination);
        grade.put("scores", scores);
        return grade;
    }

    @Test
    void AC10_공급자와_오염_그룹으로_묶는다() {
        String md =
                EvalSummary.markdown(
                        List.of(
                                graded("gms", "eval", "high", "DS-02-01"),
                                graded("ollama", "low"),
                                graded("gms", "eval", "high", "DS-02-02"),
                                passing("gms", "none")));

        int none = md.indexOf("| gms | all | eval | none | 1 |");
        int high = md.indexOf("| gms | all | eval | high | 2 |");
        int ollama = md.indexOf("| ollama | all | eval | low | 1 |");
        assertThat(none).as(md).isPositive();
        // 공급자 이름순, 같은 공급자 안에서는 none → low → high
        assertThat(high).isGreaterThan(none);
        assertThat(ollama).isGreaterThan(high);

        // v2 하한: 통과 그룹은 ✅, 합성 보고서 그룹(퀴즈 최종 통과 2/3, 근거 57%)은 ❌, 판정 건너뜀은 -
        String passLine = line(md, "| gms | all | eval | none |", 1);
        assertThat(passLine).doesNotContain("❌").contains("✅");
        String failLine = line(md, "| gms | all | eval | high |", 1);
        assertThat(failLine).contains("❌").contains("-");
    }

    @Test
    void AC10_dev_결과는_eval_그룹에_섞이지_않고_다시_채점한_것은_최신만_센다() {
        String md =
                EvalSummary.markdown(
                        List.of(
                                passing("gms", "high"),
                                graded("gms", "dev", "high", "DS-02-01"),
                                graded("gms", "dev", "high", "DS-02-01")));

        // 같은 오염 high라도 dev는 eval과 다른 줄이고, eval 줄이 먼저 나온다
        int eval = md.indexOf("| gms | all | eval | high | 1 |");
        int dev = md.indexOf("| gms | all | dev | high | 1 |");
        assertThat(eval).as(md).isPositive();
        assertThat(dev).as(md).isGreaterThan(eval);
        // eval 줄의 하한은 dev 합성 결과(❌)에 끌려 내려가지 않는다
        assertThat(line(md, "| gms | all | eval | high |", 1)).doesNotContain("❌");
        assertThat(md).contains("하나만 셌다");
    }

    @Test
    void AC10_같은_저장소를_수준_하나로_다시_돌려도_세_수준_결과를_남긴다() {
        Map<String, Object> all = passing("gms", "high");
        all.put("levels", List.of("beginner", "junior", "senior"));
        // 수준 하나로 다시 돌린 결과: D(수준 구분)를 계산할 수 없고 최종 통과도 낮다
        Map<String, Object> junior = passing("gms", "high");
        junior.put("levels", List.of("junior"));
        Map<String, Object> scores = new LinkedHashMap<>(castScores(junior));
        scores.put("A", Map.of("overview", Map.of("firstPass", 0.0, "ok", 0.0)));
        scores.put("D", EvalGrader.JUDGE_SKIPPED);
        junior.put("scores", scores);

        // 뒤에 온 junior가 all을 대신하지 않고, 순서를 바꿔도 같다 (#223)
        for (List<Map<String, Object>> grades :
                List.of(List.of(all, junior), List.of(junior, all))) {
            String md = EvalSummary.markdown(grades);

            assertThat(md).as(md).contains("| gms | all | eval | high | 1 |");
            String floors = line(md, "| gms | all | eval | high |", 1);
            assertThat(floors).doesNotContain("❌").contains("✅ 80.0%");
        }
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> castScores(Map<String, Object> grade) {
        return (Map<String, Object>) grade.get("scores");
    }

    @Test
    void AC10_같은_저장소의_단계_구성이_다르면_다른_줄로_센다() {
        Map<String, Object> overviewOnly = passing("gms", "high");
        overviewOnly.put("stage", "overview");
        Map<String, Object> all = graded("gms", "eval", "high", "DS-02-01");

        String md = EvalSummary.markdown(List.of(overviewOnly, all));

        // overview만 돌린 결과(100%)가 all 결과(퀴즈 최종 2/3)와 평균되지 않고 저장소 수도 1씩
        assertThat(md).as(md).contains("| gms | all | eval | high | 1 |");
        assertThat(md).contains("| gms | overview | eval | high | 1 |");
        assertThat(line(md, "| gms | all | eval | high |", 1)).contains("❌");
    }

    @Test
    void AC10_요약에_라벨_내용이_나오지_않는다() {
        // 기준선 대비·쌍 비교 표까지 (E-2 AC10): 판정을 켜고 v1 합성 보고서를 기준선으로 채점한다
        ObjectNode v2 = GradeFixtures.report(GradeFixtures.zip(dir));
        ObjectNode v1 = GradeFixtures.baseline(GradeFixtures.zip(dir));
        EvalGrader grader = new EvalGrader(Optional.of(FakeJudge.client(new ArrayList<>())), 42);
        Map<String, Object> judged = grader.grade(v2, GradeFixtures.label(), List.of(v1));
        Map<String, Object> baseline = grader.grade(v1, GradeFixtures.label());

        String md =
                EvalSummary.markdown(
                        List.of(graded("gms", "high"), graded("gms", "low"), judged),
                        List.of(baseline));
        assertThat(md).contains("## 기준선 대비", "## 쌍 비교");

        for (String secret :
                List.of(
                        "@Transactional",
                        "의존성",
                        "MyBatis 매퍼",
                        "JPA",
                        "Redis",
                        "ArticlesApi",
                        "io/spring",
                        "/articles",
                        GradeFixtures.FIXTURE)) {
            assertThat(md).as(secret).doesNotContain(secret);
        }
    }

    /** 기준선 대비 표의 지표 열을 손으로 채운 채점 결과 (공급자 gms · 단계 all · 분할 eval · 오염 none). */
    static Map<String, Object> scored(String fixture, Map<String, Object> scores) {
        Map<String, Object> grade = new LinkedHashMap<>();
        grade.put("fixture", fixture);
        grade.put("provider", "gms");
        grade.put("stage", "all");
        grade.put("split", "eval");
        grade.put("contamination", "none");
        grade.put("scores", scores);
        return grade;
    }

    static Map<String, Object> scores(Object b, Object c, Object d, Object e) {
        Map<String, Object> scores = new LinkedHashMap<>();
        scores.put("B", b);
        scores.put("C", c);
        scores.put("D", d);
        scores.put("E", e);
        return scores;
    }

    static Map<String, Object> eRubric(
            double unique, double grounding, double distractors, double explanation) {
        return Map.of(
                "uniqueAnswer",
                unique,
                "rubric",
                Map.of(
                        "grounding",
                        grounding,
                        "distractors",
                        distractors,
                        "explanation",
                        explanation));
    }

    @Test
    void AC7_기준선_대비_표는_허용폭을_판정_지표에만_쓴다() {
        Map<String, Object> v1 =
                scored(
                        "DS-02-01",
                        scores(
                                Map.of("forbiddenHits", 1),
                                Map.of("mustRecall", 0.50),
                                Map.of("accuracy", 0.80, "rubric", Map.of("mean", 4.0)),
                                eRubric(1.0, 4.0, 3.0, 4.0)));
        Map<String, Object> v2 =
                scored(
                        "DS-02-01",
                        scores(
                                Map.of("forbiddenHits", 2),
                                Map.of("mustRecall", 0.48),
                                Map.of("accuracy", 0.78, "rubric", Map.of("mean", 3.9)),
                                eRubric(0.96, 3.8, 3.5, 4.0)));

        String md = EvalSummary.markdown(List.of(v2), List.of(v1));

        String g = "| gms | all | eval | none | ";
        assertThat(md)
                .as(md)
                .contains(
                        "## 기준선 대비",
                        // 판정 지표: 허용폭(비율 3%p · 1~5점 0.15점 · 금지 사실 +1건) 안의 하락은 유지
                        g + "D 수준 구분 | 80.0% | 78.0% | -2.0%p | ✅ 유지 |",
                        g + "D 기준표 | 4.00 | 3.90 | -0.10 | ✅ 유지 |",
                        g + "B 금지 사실(합) | 1 | 2 | +1 | ✅ 유지 |",
                        g + "E 정답 유일 | 100.0% | 96.0% | -4.0%p | ❌ |",
                        g + "E 근거 | 4.00 | 3.80 | -0.20 | ❌ |",
                        g + "E 오답 보기 | 3.00 | 3.50 | +0.50 | ✅ |",
                        g + "E 해설 | 4.00 | 4.00 | +0.00 | ✅ |",
                        // 판정 없는 지표는 조금만 내려가도 ❌
                        g + "C must 재현율 | 50.0% | 48.0% | -2.0%p | ❌ |");
    }

    @Test
    void AC7_낮을수록_좋은_지표는_줄어야_통과() {
        Map<String, Object> v1 =
                scored(
                        "DS-02-01",
                        scores(
                                Map.of("unknownPath", 0.10, "forbiddenHits", 1),
                                Map.of("wrongRate", 0.10),
                                Map.of(),
                                Map.of()));
        Map<String, Object> v2 =
                scored(
                        "DS-02-01",
                        scores(
                                Map.of("unknownPath", 0.05, "forbiddenHits", 3),
                                Map.of("wrongRate", 0.12),
                                Map.of(),
                                Map.of()));

        String md = EvalSummary.markdown(List.of(v2), List.of(v1));

        String g = "| gms | all | eval | none | ";
        assertThat(md)
                .as(md)
                .contains(
                        g + "B 없는 경로 | 10.0% | 5.0% | -5.0%p | ✅ |",
                        g + "C wrong | 10.0% | 12.0% | +2.0%p | ❌ |",
                        g + "B 금지 사실(합) | 1 | 3 | +2 | ❌ |");
    }

    @Test
    void AC7_기준선_값이_없으면_대시와_안내() {
        // 기준선 채점 결과가 E-2 전 채점기로 만든 것(기준표 없음)이고 라벨도 없었다
        Map<String, Object> v1 =
                scored(
                        "DS-02-01",
                        scores(
                                Map.of("forbiddenHits", EvalGrader.NO_LABEL),
                                EvalGrader.NO_LABEL,
                                Map.of("accuracy", 0.80),
                                Map.of("uniqueAnswer", 1.0)));
        Map<String, Object> v2 =
                scored(
                        "DS-02-01",
                        scores(
                                Map.of("forbiddenHits", 0),
                                Map.of("mustRecall", 0.5),
                                Map.of("accuracy", 0.80, "rubric", Map.of("mean", 3.9)),
                                eRubric(1.0, 4.0, 3.0, 4.0)));
        Map<String, Object> otherGroup = scored("DS-02-02", castScores(v2));
        otherGroup.put("contamination", "high");

        String md = EvalSummary.markdown(List.of(v2, otherGroup), List.of(v1));

        String g = "| gms | all | eval | none | ";
        assertThat(md)
                .as(md)
                .contains(
                        g + "D 기준표 | - | 3.90 | - | - |",
                        g + "C must 재현율 | - | 50.0% | - | - |",
                        g + "D 수준 구분 | 80.0% | 80.0% | +0.0%p | ✅ |",
                        // 기준선에 없는 그룹은 전부 -
                        "| gms | all | eval | high | D 수준 구분 | - | 80.0% | - | - |",
                        "기준선을 이 채점기로 다시 채점");
    }

    @Test
    void AC7_기준선과_저장소_수가_다르거나_기준선_채점_결과가_없으면_알린다() {
        Map<String, Object> v2a =
                scored(
                        "DS-02-01",
                        scores(Map.of("forbiddenHits", 1), Map.of(), Map.of(), Map.of()));
        Map<String, Object> v2b =
                scored(
                        "DS-02-02",
                        scores(Map.of("forbiddenHits", 1), Map.of(), Map.of(), Map.of()));
        Map<String, Object> v1 =
                scored(
                        "DS-02-01",
                        scores(Map.of("forbiddenHits", 1), Map.of(), Map.of(), Map.of()));

        // 금지 사실 합은 저장소 수에 좌우되므로 기준선 1개 · v2 2개면 알린다
        String md = EvalSummary.markdown(List.of(v2a, v2b), List.of(v1));
        assertThat(md).as(md).contains("| gms | all | eval | none |: 기준선 저장소 1개 · v2 2개");

        // -Pbaseline을 줬는데 기준선 채점 결과(*-grade.json)가 하나도 없으면 표 대신 안내
        String empty = EvalSummary.markdown(List.of(v2a), List.of());
        assertThat(empty).as(empty).contains("## 기준선 대비", "기준선 채점 결과(`*-grade.json`)가 없다");
    }

    static Map<String, Object> pairwise(
            int v2Wins, int v1Wins, int ties, int inconsistent, Map<String, Object> byStage) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("v2Wins", v2Wins);
        p.put("v1Wins", v1Wins);
        p.put("ties", ties);
        p.put("inconsistent", inconsistent);
        p.put("judged", v2Wins + v1Wins + ties);
        p.put("byStage", byStage);
        return p;
    }

    static Map<String, Object> stage(int v2Wins, int v1Wins, int ties) {
        return Map.of(
                "v2Wins", v2Wins, "v1Wins", v1Wins, "ties", ties, "judged", v2Wins + v1Wins + ties);
    }

    @Test
    void AC7_쌍_비교_표를_그룹별로_낸다() {
        Map<String, Object> first = scored("DS-02-01", new LinkedHashMap<>());
        castScores(first)
                .put(
                        "pairwise",
                        pairwise(
                                5,
                                1,
                                2,
                                1,
                                Map.of(
                                        "overview", stage(1, 0, 0),
                                        "file", stage(3, 1, 2),
                                        "quiz", stage(1, 0, 0))));
        Map<String, Object> second = scored("DS-02-02", new LinkedHashMap<>());
        castScores(second).put("pairwise", pairwise(1, 1, 0, 0, Map.of("file", stage(1, 1, 0))));
        Map<String, Object> noBaseline = scored("DS-02-03", new LinkedHashMap<>());
        castScores(noBaseline).put("pairwise", PairwiseJudge.NO_BASELINE);

        String md = EvalSummary.markdown(List.of(first, second, noBaseline), null);

        // 합: v2 6 · 기준선 2 · 무승부 2 · 엇갈림 1, 승률 (6 + 1) / 10. 단계별: 개요 1/1, 파일 (4 + 1) / 8, 흐름 없음, 퀴즈
        // 1/1
        assertThat(md)
                .as(md)
                .contains(
                        "## 쌍 비교",
                        "| gms | all | eval | none | 2 | 6 | 2 | 2 | 1 | 70.0% | 100.0% | 62.5% | -"
                                + " | 100.0% |");
        // 기준선 채점 결과가 없으면 기준선 대비 표는 쓰지 않는다
        assertThat(md).doesNotContain("## 기준선 대비");
    }

    /** 정답 수준 → 판정 수준 개수 (입문 3·0·0, 주니어 0·2·2, 시니어 0·1·3). */
    static Map<String, Object> confusion() {
        return Map.of(
                "beginner", Map.of("beginner", 3, "junior", 0, "senior", 0),
                "junior", Map.of("beginner", 0, "junior", 2, "senior", 2),
                "senior", Map.of("beginner", 0, "junior", 1, "senior", 3));
    }

    static Map<String, Object> eThreeD(double accuracy, double full) {
        return Map.of(
                "accuracy",
                accuracy,
                "full",
                Map.of("accuracy", full),
                "confusion",
                confusion(),
                "byStage",
                Map.of(
                        "overview", Map.of("judged", 3, "correct", 3),
                        "file", Map.of("judged", 6, "correct", 3),
                        "flow", Map.of("judged", 3, "correct", 2)));
    }

    static Map<String, Object> byStage(int file, int quiz, int unknown) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("forbiddenHits", file + quiz + unknown);
        b.put(
                "forbiddenByStage",
                Map.of(
                        "overview",
                        0,
                        "file",
                        file,
                        "flow",
                        0,
                        "concept",
                        0,
                        "quiz",
                        quiz,
                        "other",
                        0,
                        "unknown",
                        unknown));
        return b;
    }

    @Test
    void E3_AC8_새_필드_D_열과_D_혼동_B_단계별_절을_낸다() {
        Map<String, Object> v1 =
                scored(
                        "DS-02-01",
                        scores(
                                Map.of("forbiddenHits", 1),
                                Map.of(),
                                Map.of("accuracy", 0.80),
                                Map.of()));
        Map<String, Object> a =
                scored(
                        "DS-02-01",
                        scores(byStage(1, 1, 0), Map.of(), eThreeD(0.75, 0.80), Map.of()));
        Map<String, Object> b =
                scored(
                        "DS-02-02",
                        scores(byStage(1, 0, 1), Map.of(), eThreeD(0.75, 0.90), Map.of()));

        String md = EvalSummary.markdown(List.of(a, b), List.of(v1));

        String g = "| gms | all | eval | none | ";
        assertThat(md)
                .as(md)
                .contains(
                        "| D 수준 구분 | D 수준 구분(새 필드) |",
                        // 기준선(E-3 전 채점) 값이 없으면 -
                        g + "D 수준 구분(새 필드) | - | 85.0% | - | - |",
                        "## D 수준 혼동 (그룹별 합)",
                        "| 입문→입문 | 입문→주니어 | 입문→시니어 | 주니어→입문 | 주니어→주니어 | 주니어→시니어 |"
                                + " 시니어→입문 | 시니어→주니어 | 시니어→시니어 | 개요 | 파일 | 흐름 |",
                        g + "2 | 6 | 0 | 0 | 0 | 4 | 4 | 0 | 2 | 6 | 100.0% | 50.0% | 66.7% |",
                        "## B 금지 사실 단계별 (그룹별 합)",
                        "| 개요 | 파일 | 흐름 | 개념 | 퀴즈 | 그 밖 | 단계 모름 |",
                        g + "2 | 0 | 2 | 0 | 0 | 1 | 0 | 1 |");

        // 기준선이 E-3 전 채점기 결과면 B 금지 사실을 바로 비교하지 말고 다시 채점하라고 알린다
        assertThat(md).contains("> 기준선은 E-3 전 채점기로 채점한 결과다");
        Map<String, Object> rescored =
                scored(
                        "DS-02-01",
                        scores(byStage(1, 0, 0), Map.of(), eThreeD(0.80, 0.80), Map.of()));
        assertThat(EvalSummary.markdown(List.of(a, b), List.of(rescored)))
                .doesNotContain("E-3 전 채점기");

        // E-3 전 채점 결과만 있으면 두 절을 쓰지 않는다
        String old = EvalSummary.markdown(List.of(v1));
        assertThat(old).doesNotContain("## D 수준 혼동", "## B 금지 사실 단계별");
    }

    @Test
    void E3_AC9_새_출력도_scores에는_개수만_있고_라벨_내용은_details에만_있다() {
        ObjectNode report = GradeFixtures.report(GradeFixtures.zip(dir));
        LevelJudgeTest.addNewFields(report);
        // 금지 사실은 수준마다 1번 주장을 파일 절에서 했다고 답하고, 정답 판정은 늘 여럿을 고른다
        com.vibenote.llm.LlmClient judge =
                request -> {
                    String p = request.prompt();
                    String content =
                            p.contains("\n틀린 주장:\n")
                                    ? "{\"made\":[{\"no\":1,\"stages\":[\"file\"]}]}"
                                    : p.startsWith(FakeJudge.ANSWER)
                                            ? "{\"correct\":[0,1]}"
                                            : FakeJudge.answer(p, pairs -> List.of());
                    return new com.vibenote.llm.LlmResponse(content, "gemini-test", 1, 1);
                };
        Map<String, Object> grade =
                new EvalGrader(Optional.of(judge), 42).grade(report, GradeFixtures.label());
        String scores = GradeFixtures.JSON.valueToTree(grade.get("scores")).toString();
        String details = GradeFixtures.JSON.valueToTree(grade.get("details")).toString();
        String claim = GradeFixtures.label().path("forbidden").get(0).asString();

        assertThat(scores).contains("forbiddenByStage", "answerIssues", "confusion", "full");
        assertThat(scores).doesNotContain(claim, GradeFixtures.API, "/articles");
        assertThat(details).contains(claim, GradeFixtures.API, "levelGuesses", "quizNonUnique");

        String md = EvalSummary.markdown(List.of(grade));
        assertThat(md).contains("## D 수준 혼동", "## B 금지 사실 단계별");
        assertThat(md).doesNotContain(claim, "ArticlesApi", "io/spring", "/articles");
    }

    /** {@code prefix}로 시작하는 {@code nth}번째(0부터) 줄. 점수 표와 하한 표에 같은 그룹 줄이 하나씩 있다. */
    static String line(String md, String prefix, int nth) {
        return md.lines().filter(l -> l.startsWith(prefix)).toList().get(nth);
    }
}
