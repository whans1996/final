package com.vibenote.quiz;

import static com.vibenote.quiz.QuizPromptsTest.PROPS;
import static com.vibenote.quiz.QuizPromptsTest.concept;
import static com.vibenote.quiz.QuizPromptsTest.file;
import static com.vibenote.quiz.QuizResponseParserTest.item;
import static com.vibenote.quiz.QuizResponseParserTest.questions;
import static com.vibenote.quiz.QuizResponseParserTest.valid;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.FakeLlmClient;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.llm.LlmStage;
import com.vibenote.quiz.domain.QuestionType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** F-14 AC2(요청 구성)·AC4(재시도와 실패 처리), F-27b AC8~AC10(정답 유일 2차 점검). 점검 호출이 늘어 기존 테스트에 점검 응답을 더했다. */
class QuizGeneratorTest {

    private static final List<LinkedConcept> CONCEPTS =
            List.of(concept(3, "의존성 주입 (DI)", "생성자로 받습니다."));

    private static final List<AnalysisFile> FILES =
            List.of(file(10, "web/A.java", "controller", "class A {}"));

    private static Analysis analysis(Level level) {
        Analysis analysis = new Analysis();
        analysis.setId(42L);
        analysis.setUserId(7L);
        analysis.setProjectName("todo-app");
        analysis.setLevel(level);
        return analysis;
    }

    private static List<GeneratedQuestion> generate(FakeLlmClient llm, Level level) {
        return new QuizGenerator(llm, new PromptTemplates(), PROPS)
                .generate(analysis(level), CONCEPTS, FILES);
    }

    private static String ok() {
        List<String> items = new ArrayList<>(valid(4));
        items.add(item(5, "3"));
        return questions(items);
    }

    @Test
    void AC2_수준별_quiz_프롬프트로_1회_부르고_입력을_채운다() {
        for (Level level : Level.values()) {
            FakeLlmClient llm = new FakeLlmClient().answer(ok()).answer(allUnique(5));

            List<GeneratedQuestion> result = generate(llm, level);

            assertThat(result).hasSize(5);
            assertThat(result.get(4).conceptId()).isEqualTo(3L);
            assertThat(llm.requests)
                    .extracting(r -> r.stage())
                    .containsExactly(LlmStage.QUIZ, LlmStage.QUIZ_CHECK);
            var request = llm.requests.get(0);
            assertThat(request.stage()).isEqualTo(LlmStage.QUIZ);
            assertThat(request.level()).isEqualTo(level);
            assertThat(request.userId()).isEqualTo(7L);
            assertThat(request.analysisId()).isEqualTo(42L);
            assertThat(request.prompt())
                    .contains("todo-app")
                    .contains("3 | 의존성 주입 (DI) | 생성자로 받습니다.")
                    .contains("<<<FILE no=1 path=web/A.java layer=controller>>>\n1: class A {}")
                    .contains("\"questions\"")
                    .doesNotContain("{{");
        }
    }

    @Test
    void AC2_수준마다_다른_프롬프트를_쓴다() {
        List<String> prompts = new ArrayList<>();
        for (Level level : Level.values()) {
            FakeLlmClient llm = new FakeLlmClient().answer(ok()).answer(allUnique(5));
            generate(llm, level);
            prompts.add(llm.requests.get(0).prompt());
        }

        assertThat(prompts).doesNotHaveDuplicates();
        assertThat(prompts.get(0)).contains("입문자");
        assertThat(prompts.get(1)).contains("주니어 개발자");
        assertThat(prompts.get(2)).contains("숙련 개발자");
    }

    @Test
    void AC4_형식_오류면_1회만_다시_부르고_두_번째가_맞으면_쓴다() {
        FakeLlmClient llm =
                new FakeLlmClient().answer("not json").answer(ok()).answer(allUnique(5));

        assertThat(generate(llm, Level.JUNIOR)).hasSize(5);
        assertThat(llm.requests).hasSize(3);
        assertThat(llm.requests.get(1)).isEqualTo(llm.requests.get(0));
    }

    @Test
    void AC4_형식이_두_번_다_틀리면_빈_결과() {
        // AU-1 AC4: 유효 문항이 1개라도 있으면 형식 오류가 아니므로, 두 번 다 유효 문항 0개인 응답으로 바꿨다
        FakeLlmClient llm =
                new FakeLlmClient().answer("{\"questions\": []}").answer("{\"questions\": 1}");

        assertThat(generate(llm, Level.JUNIOR)).isEmpty();
        assertThat(llm.requests).hasSize(2);
    }

    // ── AU-1 AC4: 모자라면 남은 문항을 살리고 모자란 수만 다시 만든다 ──

    @Test
    void AU1_AC4_유효_문항이_min보다_적으면_모자란_수만_더_받아_합친다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(questions(valid(3)))
                        .answer(questions(List.of(item(4, "null"), item(5, "null"))))
                        .answer(allUnique(5));

        List<GeneratedQuestion> result = generate(llm, Level.JUNIOR);

        assertThat(questionTexts(result)).containsExactly("질문 1", "질문 2", "질문 3", "질문 4", "질문 5");
        assertThat(llm.requests)
                .extracting(r -> r.stage())
                .containsExactly(LlmStage.QUIZ, LlmStage.QUIZ, LlmStage.QUIZ_CHECK);
        assertThat(llm.requests.get(1).prompt())
                .contains("## 문항 더 만들기")
                .contains("정확히 2개")
                .contains("질문 1");
    }

    @Test
    void AU1_AC4_보충이_실패해도_남은_문항으로_계속한다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(questions(valid(2)))
                        .answer("not json")
                        .answer("not json")
                        .answer(allUnique(2));

        List<GeneratedQuestion> result = generate(llm, Level.JUNIOR);

        assertThat(questionTexts(result)).containsExactly("질문 1", "질문 2");
        assertThat(llm.requests)
                .extracting(r -> r.stage())
                .containsExactly(LlmStage.QUIZ, LlmStage.QUIZ, LlmStage.QUIZ, LlmStage.QUIZ_CHECK);
    }

    @Test
    void AU1_AC4_보충에서_이미_있는_질문과_같은_문항은_빼고_합친다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(questions(valid(4)))
                        .answer(questions(List.of(item(4, "null"), item(6, "null"))))
                        .answer(allUnique(5));

        assertThat(questionTexts(generate(llm, Level.JUNIOR)))
                .containsExactly("질문 1", "질문 2", "질문 3", "질문 4", "질문 6");
    }

    @Test
    void AU1_AC4_보충을_합칠_때도_근거_파일별_상한을_첫_응답과_이어서_센다() {
        // Codex #549: 파서의 파일별 카운터는 호출마다 새로 세서, 합친 뒤 A 파일이 상한(2)을 넘었다
        List<GeneratedQuestion> first =
                List.of(
                        withEvidence(1, "A.java"),
                        withEvidence(2, "A.java"),
                        withEvidence(3, "B.java"));
        List<GeneratedQuestion> more =
                List.of(
                        withEvidence(4, "A.java"),
                        withEvidence(5, "A.java"),
                        withEvidence(6, "C.java"),
                        withEvidence(7, null),
                        withEvidence(8, "B.java"));

        assertThat(questionTexts(QuizGenerator.mergeTopUp(first, more, 5, 2)))
                .containsExactly("질문 1", "질문 2", "질문 3", "질문 6", "질문 7");
    }

    private static GeneratedQuestion withEvidence(int n, String path) {
        return new GeneratedQuestion(
                3L,
                "질문 " + n,
                List.of("가", "나", "다", "라"),
                0,
                "해설",
                QuestionType.MCQ,
                null,
                path == null ? null : new QuizEvidence(path, "class A {}"));
    }

    @Test
    void AC4_LLM_503이면_재시도_없이_빈_결과() {
        FakeLlmClient llm = new FakeLlmClient().fail(new BusinessException(ErrorCode.LLM_503));

        assertThat(generate(llm, Level.JUNIOR)).isEmpty();
        assertThat(llm.requests).hasSize(1);
    }

    // ── AX-1 AC29·#540 보강 문항: 생성 호출 실패를 예외로 올린다 ──

    private static List<GeneratedQuestion> generateMoreOrThrow(FakeLlmClient llm) {
        return new QuizGenerator(llm, new PromptTemplates(), PROPS)
                .generateMoreOrThrow(
                        analysis(Level.JUNIOR),
                        CONCEPTS,
                        FILES,
                        2,
                        QuizDifficulty.NORMAL,
                        List.of());
    }

    @Test
    void AC29_보강_문항은_LLM_503을_빈_결과_대신_그대로_올린다() {
        FakeLlmClient llm = new FakeLlmClient().fail(new BusinessException(ErrorCode.LLM_503));

        assertThatThrownBy(() -> generateMoreOrThrow(llm))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.LLM_503);
        assertThat(llm.requests).hasSize(1);
    }

    @Test
    void AC29_보강_문항은_형식_오류_2회도_예외다() {
        FakeLlmClient llm = new FakeLlmClient().answer("not json").answer("not json");

        assertThatThrownBy(() -> generateMoreOrThrow(llm))
                .isInstanceOf(LlmJsonCall.InvalidResponseException.class);
        assertThat(llm.requests).hasSize(2);
    }

    @Test
    void AC29_보강_문항도_점검이_모두_빼면_예외가_아니라_빈_목록이다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(questions(valid(2)))
                        .answer(checks("1:WRONG", "2:AMBIGUOUS"));

        assertThat(generateMoreOrThrow(llm)).isEmpty();
    }

    // ── F-27b AC8~AC10 정답 유일 2차 점검 ──

    /** 점검 응답: {@code no:verdict} 쌍 (예: {@code "1:UNIQUE"}). */
    static String checks(String... noVerdicts) {
        List<String> items = new ArrayList<>();
        for (String nv : noVerdicts) {
            String[] p = nv.split(":");
            items.add(
                    "{\"no\":%s,\"verdict\":\"%s\",\"reason\":\"근거 %s\"}"
                            .formatted(p[0], p[1], p[0]));
        }
        return "{\"checks\":[" + String.join(",", items) + "]}";
    }

    static String allUnique(int count) {
        String[] nv = new String[count];
        for (int i = 0; i < count; i++) {
            nv[i] = (i + 1) + ":UNIQUE";
        }
        return checks(nv);
    }

    private static QuizGenerator.Result generateChecked(FakeLlmClient llm) {
        return new QuizGenerator(llm, new PromptTemplates(), PROPS)
                .generateChecked(analysis(Level.SENIOR), CONCEPTS, FILES);
    }

    private static List<String> questionTexts(List<GeneratedQuestion> questions) {
        return questions.stream().map(GeneratedQuestion::question).toList();
    }

    @Test
    void AC8_형식을_통과하면_QUIZ_CHECK를_1회_부르고_문항과_같은_코드를_넣는다() {
        FakeLlmClient llm = new FakeLlmClient().answer(ok()).answer(allUnique(5));

        QuizGenerator.Result result = generateChecked(llm);

        assertThat(result.questions()).hasSize(5);
        assertThat(result.checkRemoved()).isZero();
        assertThat(result.checkFailed()).isFalse();
        assertThat(llm.requests).hasSize(2);
        var check = llm.requests.get(1);
        assertThat(check.stage()).isEqualTo(LlmStage.QUIZ_CHECK);
        assertThat(check.level()).isEqualTo(Level.SENIOR);
        assertThat(check.userId()).isEqualTo(7L);
        assertThat(check.analysisId()).isEqualTo(42L);
        GeneratedQuestion first = result.questions().get(0);
        assertThat(check.prompt())
                .contains("<<<QUESTION no=1>>>", "<<<QUESTION no=5>>>", "질문 1")
                .contains("1) " + first.choices().get(0), "4) " + first.choices().get(3))
                .contains("표시된 정답: " + (first.answerIndex() + 1))
                .contains("<<<FILE no=1 path=web/A.java layer=controller>>>\n1: class A {}")
                .contains("\"checks\"", "UNIQUE", "AMBIGUOUS", "WRONG")
                .doesNotContain("{{");
    }

    @Test
    void AC8_UNIQUE가_아닌_문항을_빼고_순서를_유지한다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(ok())
                        .answer(
                                checks(
                                        "1:UNIQUE",
                                        "2:AMBIGUOUS",
                                        "3:UNIQUE",
                                        "4:WRONG",
                                        "5:UNIQUE"));

        QuizGenerator.Result result = generateChecked(llm);

        assertThat(questionTexts(result.questions())).containsExactly("질문 1", "질문 3", "질문 5");
        assertThat(result.checkRemoved()).isEqualTo(2);
    }

    @Test
    void 이슈464_AC3_판정이_겹치거나_빠진_문항은_남기지_않고_범위_밖_번호는_무시한다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(ok())
                        .answer(
                                checks(
                                        "1:AMBIGUOUS",
                                        "0:WRONG",
                                        "6:WRONG",
                                        "2:WRONG",
                                        "2:UNIQUE",
                                        "3:UNIQUE",
                                        "4:UNIQUE"));

        QuizGenerator.Result result = generateChecked(llm);

        // 1 AMBIGUOUS, 2 판정이 둘(어느 쪽인지 모름), 5 판정 없음 → 뺀다 (fail-closed)
        assertThat(questionTexts(result.questions())).containsExactly("질문 3", "질문 4");
        assertThat(result.checkRemoved()).isEqualTo(3);
    }

    @Test
    void 이슈464_AC3_리뷰_범위_안_판정이_하나도_없으면_형식_오류로_다시_묻고_또_없으면_문항을_유지한다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(ok())
                        .answer("{\"checks\":[]}")
                        .answer(checks("9:WRONG"));

        QuizGenerator.Result result = generateChecked(llm);

        assertThat(result.questions()).hasSize(5);
        assertThat(result.checkFailed()).isTrue();
        assertThat(llm.requests)
                .extracting(r -> r.stage())
                .containsExactly(LlmStage.QUIZ, LlmStage.QUIZ_CHECK, LlmStage.QUIZ_CHECK);
    }

    @Test
    void AC9_점검이_형식_오류를_두_번_내면_점검_없이_원래_문항이다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(ok())
                        .answer("not json")
                        .answer("{\"checks\":[{\"no\":1,\"verdict\":\"MAYBE\",\"reason\":\"x\"}]}");

        QuizGenerator.Result result = generateChecked(llm);

        assertThat(result.questions()).hasSize(5);
        assertThat(result.checkFailed()).isTrue();
        assertThat(result.checkRemoved()).isZero();
        assertThat(llm.requests)
                .extracting(r -> r.stage())
                .containsExactly(LlmStage.QUIZ, LlmStage.QUIZ_CHECK, LlmStage.QUIZ_CHECK);
    }

    @Test
    void AC9_점검_LLM이_응답하지_못하면_원래_문항이다() {
        FakeLlmClient llm =
                new FakeLlmClient().answer(ok()).fail(new BusinessException(ErrorCode.LLM_503));

        QuizGenerator.Result result = generateChecked(llm);

        assertThat(result.questions()).hasSize(5);
        assertThat(result.checkFailed()).isTrue();
    }

    @Test
    void AC9_퀴즈_생성이_실패하면_점검을_부르지_않는다() {
        FakeLlmClient llm = new FakeLlmClient().answer("not json").answer("not json");

        QuizGenerator.Result result = generateChecked(llm);

        assertThat(result.questions()).isEmpty();
        assertThat(result.checkFailed()).isFalse();
        assertThat(llm.requests).extracting(r -> r.stage()).containsOnly(LlmStage.QUIZ);
    }

    @Test
    void AC10_모두_빠지면_빈_목록이다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(ok())
                        .answer(
                                checks(
                                        "1:WRONG",
                                        "2:AMBIGUOUS",
                                        "3:WRONG",
                                        "4:WRONG",
                                        "5:AMBIGUOUS"));

        QuizGenerator.Result result = generateChecked(llm);

        assertThat(result.questions()).isEmpty();
        assertThat(result.checkRemoved()).isEqualTo(5);
    }

    @Test
    void 이슈559_문항이_없으면_실패_이유를_돌려준다() {
        assertThat(
                        generateChecked(
                                        new FakeLlmClient()
                                                .fail(new BusinessException(ErrorCode.LLM_503)))
                                .failReason())
                .isEqualTo(QuizFailReason.LLM_UNAVAILABLE);
        assertThat(
                        generateChecked(new FakeLlmClient().answer("not json").answer("not json"))
                                .failReason())
                .isEqualTo(QuizFailReason.NO_VALID_QUESTIONS);
        assertThat(
                        generateChecked(
                                        new FakeLlmClient()
                                                .answer(ok())
                                                .answer(
                                                        checks(
                                                                "1:WRONG", "2:WRONG", "3:WRONG",
                                                                "4:WRONG", "5:WRONG")))
                                .failReason())
                .isEqualTo(QuizFailReason.ALL_REJECTED);
        assertThat(
                        generateChecked(new FakeLlmClient().answer(ok()).answer(allUnique(5)))
                                .failReason())
                .isNull();
    }

    // ── #559 정답만 긴 객관식: 점검이 오답을 다시 쓰고, 다시 쓴 문항만 한 번 더 점검한다 ──

    private static final String LONG_CORRECT = "정답은 다른 보기보다 훨씬 길게 자세히 쓴 문장입니다";
    private static final String LONGER_WRONG = "오답이지만 조건과 이유를 덧붙여 정답보다 더 길게 다시 쓴 문장입니다";

    private static String longQuiz() {
        List<String> items = new ArrayList<>();
        items.add(
                """
                {"conceptId": null, "question": "긴 정답 문항", "choices": ["%s", "짧은 오답", "오답 둘", "오답 셋"],
                 "answerIndex": 0, "explanation": "해설", "evidence": {"fileNo": 1, "quote": "class A {}"}}\
                """
                        .formatted(LONG_CORRECT));
        for (int n = 2; n <= 5; n++) {
            items.add(item(n, "null"));
        }
        return questions(items);
    }

    /** 섞은 뒤 첫 문항에서 정답이 아닌 첫 보기 번호(1부터). */
    private static int wrongChoiceNo() {
        GeneratedQuestion first =
                QuizResponseParser.parse(
                                tools.jackson.databind.json.JsonMapper.builder()
                                        .build()
                                        .readTree(longQuiz()),
                                java.util.Set.of(),
                                42L,
                                1,
                                10)
                        .get(0);
        return first.answerIndex() == 0 ? 2 : 1;
    }

    private static String checkWithRewrite() {
        return "{\"checks\":[{\"no\":1,\"verdict\":\"UNIQUE\",\"reason\":\"r\",\"rewriteChoice\":%d,\"rewriteText\":\"%s\"},%s]}"
                .formatted(
                        wrongChoiceNo(),
                        LONGER_WRONG,
                        String.join(
                                ",",
                                java.util.stream.IntStream.rangeClosed(2, 5)
                                        .mapToObj(
                                                n ->
                                                        "{\"no\":%d,\"verdict\":\"UNIQUE\",\"reason\":\"r\"}"
                                                                .formatted(n))
                                        .toList()));
    }

    @Test
    void 이슈559_다시_쓴_오답이_재점검에서_UNIQUE면_그대로_쓴다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(longQuiz())
                        .answer(checkWithRewrite())
                        .answer(checks("1:UNIQUE"));

        QuizGenerator.Result result = generateChecked(llm);

        assertThat(result.questions()).hasSize(5);
        assertThat(result.questions().get(0).choices()).contains(LONGER_WRONG);
        assertThat(QuizResponseParser.longestOnly(result.questions().get(0))).isFalse();
        assertThat(llm.requests)
                .extracting(r -> r.stage())
                .containsExactly(LlmStage.QUIZ, LlmStage.QUIZ_CHECK, LlmStage.QUIZ_CHECK);
        // 재점검에는 다시 쓴 문항만 넣는다
        assertThat(llm.requests.get(2).prompt()).contains(LONGER_WRONG).doesNotContain("질문 2");
    }

    @Test
    void 이슈559_재점검이_UNIQUE가_아니거나_실패하면_원래_보기로_돌리고_문항은_남긴다() {
        for (FakeLlmClient llm :
                List.of(
                        new FakeLlmClient()
                                .answer(longQuiz())
                                .answer(checkWithRewrite())
                                .answer(checks("1:AMBIGUOUS")),
                        new FakeLlmClient()
                                .answer(longQuiz())
                                .answer(checkWithRewrite())
                                .answer("not json")
                                .answer("not json"),
                        new FakeLlmClient()
                                .answer(longQuiz())
                                .answer(checkWithRewrite())
                                .fail(new BusinessException(ErrorCode.LLM_503)))) {
            QuizGenerator.Result result = generateChecked(llm);

            assertThat(result.questions()).hasSize(5);
            assertThat(result.questions().get(0).choices())
                    .contains(LONG_CORRECT)
                    .doesNotContain(LONGER_WRONG);
        }
    }

    @Test
    void AC10_min_questions보다_적게_남아도_그대로_돌려준다() {
        FakeLlmClient llm =
                new FakeLlmClient()
                        .answer(ok())
                        .answer(
                                checks(
                                        "1:UNIQUE",
                                        "2:WRONG",
                                        "3:UNIQUE",
                                        "4:AMBIGUOUS",
                                        "5:UNIQUE"));

        assertThat(questionTexts(generate(llm, Level.JUNIOR)))
                .containsExactly("질문 1", "질문 3", "질문 5");
    }
}
