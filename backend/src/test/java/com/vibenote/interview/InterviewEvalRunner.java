package com.vibenote.interview;

import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.vibenote.analysis.AnalysisSourceService;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.qa.QaFile;
import com.vibenote.common.Level;
import com.vibenote.llm.LiveLlmClients;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmProperties;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.StandardEnvironment;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * 면접 채점 평가 러너 (UX-17). <b>사람이 요청할 때만</b> {@code ./gradlew interviewEval}로 실행한다 (실제 LLM 요금). {@code
 * test}에서는 빠진다.
 *
 * <p>답과 정답을 사람이 정해 둔 {@code prompt-eval/interview-answers.json}(코드는 이 저장소)으로 서비스와 같은 경로의 피드백({@code
 * INTERVIEW_FEEDBACK})과 점수({@link InterviewMatchService})를 만들고, 원문과 정답을 함께 {@code
 * .harness/prompt-eval/interview-<이름>.json}에 남긴다. 집계는 {@code scripts/interview-eval.mjs}가 한다.
 *
 * <p>옵션: {@code -Pname}(결과 이름), {@code -Psplit}(tune|holdout|all), {@code -Prepeat}(기본 2, 답마다 반복),
 * {@code -Pjudge}(gemini|none: 세 수준 조언을 섞어 어느 수준인지 맞히고 쓸모를 1~5로 매긴다)
 */
@Tag("prompt-eval")
class InterviewEvalRunner {

    private static final Path ROOT = Path.of("..").toAbsolutePath().normalize();
    private static final ObjectMapper JSON = JsonMapper.builder().build();
    private static final int THREADS = 8;

    private static final String JUDGE =
            """
            아래는 같은 면접 답변에 대한 조언 세 개(A·B·C)다. 순서는 섞었다. 독자 수준은 beginner(막 배우기 시작한 사람), junior(기초 문법을 아는 사람), senior(서비스를 만들어 본 사람)가 하나씩이다.
            1. 조언마다 어느 수준의 독자에게 쓴 글인지 고른다 (세 수준을 한 번씩).
            2. 조언마다 쓸모를 1~5로 매긴다: 1 누구에게나 할 말, 3 이 답의 빠진 점을 짚지만 무엇을 할지 흐림, 5 이 답에서 무엇을 어떻게 보탤지 바로 알 수 있고 코드와 맞음.
            JSON 하나만 출력한다: {"A":{"level":"junior","useful":4},"B":{"level":"beginner","useful":3},"C":{"level":"senior","useful":5}}

            ## 질문
            %s

            ## 근거 코드
            %s

            ## 답변
            %s

            ## 조언 A
            %s

            ## 조언 B
            %s

            ## 조언 C
            %s
            """;

    private final AtomicLong calls = new AtomicLong();
    private final AtomicLong inputTokens = new AtomicLong();
    private final AtomicLong outputTokens = new AtomicLong();
    private final PromptTemplates templates = new PromptTemplates();
    private final InterviewFeedbackProperties props =
            new InterviewFeedbackProperties(10, 2000, 2, 60, 6000);

    @Test
    void run() throws Exception {
        StandardEnvironment environment = new StandardEnvironment();
        ConfigDataEnvironmentPostProcessor.applyTo(environment);
        LlmProperties llmProps = Binder.get(environment).bindOrCreate("llm", LlmProperties.class);
        Optional<LlmClient> live = LiveLlmClients.single(llmProps);
        assumeTrue(live.isPresent(), llmProps.provider() + " 키가 없어 건너뜀");
        LlmClient llm = counting(live.get());
        boolean judged =
                option("judge", "gemini").equals("gemini")
                        && llmProps.gemini().apiKey() != null
                        && !llmProps.gemini().apiKey().isBlank();
        LlmClient judge = judged ? LiveLlmClients.gemini(llmProps.gemini()) : null;

        String split = option("split", "tune");
        int repeat = Integer.parseInt(option("repeat", "2"));
        JsonNode set =
                JSON.readTree(
                        Files.readString(
                                Path.of("src/test/resources/prompt-eval/interview-answers.json")));
        List<Map<String, Object>> rows = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(THREADS)) {
            List<Future<List<Map<String, Object>>>> jobs = new ArrayList<>();
            for (JsonNode c : set.path("cases")) {
                if (!split.equals("all") && !split.equals(c.path("split").asString())) {
                    continue;
                }
                for (JsonNode a : c.path("answers")) {
                    for (int r = 0; r < repeat; r++) {
                        int round = r;
                        jobs.add(pool.submit(() -> levels(llm, judge, c, a, round)));
                    }
                }
            }
            for (Future<List<Map<String, Object>>> job : jobs) {
                rows.addAll(job.get());
            }
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("provider", llmProps.provider());
        report.put("split", split);
        report.put("repeat", repeat);
        report.put("judge", judged ? llmProps.gemini().model() : "none");
        report.put("calls", calls.get());
        report.put("inputTokens", inputTokens.get());
        report.put("outputTokens", outputTokens.get());
        report.put("rows", rows);
        Path out =
                ROOT.resolve(".harness/prompt-eval/interview-" + option("name", "run") + ".json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(report));
        System.out.printf(
                "[interview-eval] rows=%d calls=%d in=%d out=%d → %s%n",
                rows.size(), calls.get(), inputTokens.get(), outputTokens.get(), out);
    }

    private List<Map<String, Object>> levels(
            LlmClient llm, LlmClient judge, JsonNode c, JsonNode a, int round) throws Exception {
        String content =
                Files.readString(ROOT.resolve("backend").resolve(c.path("file").asString()));
        List<String> lines = content.lines().toList();
        int start = 1;
        while (!lines.get(start - 1).contains(c.path("start").asString())) {
            start++;
        }
        InterviewQuestionRow q = new InterviewQuestionRow();
        q.setId(1L);
        q.setCategory(InterviewCategory.valueOf(c.path("category").asString()));
        q.setQuestion(c.path("question").asString());
        q.setKeyPoints(
                c.path("keyPoints").valueStream().map(JsonNode::asString).toArray(String[]::new));
        q.setConceptIds(new Long[0]);
        String path = c.path("file").asString();
        q.setEvidence(
                new InterviewEvidence[] {
                    new InterviewEvidence(1, path, start, start + c.path("lines").asInt() - 1)
                });
        AnalysisFile file = new AnalysisFile();
        file.setId(1L);
        file.setPath(path);
        file.setContent(content);
        String text = a.path("answer").asString();
        InterviewFeedbackPrompts.Input input =
                InterviewFeedbackPrompts.input(q, List.of(file), List.of(), text, props);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Level level : Level.values()) {
            String prompt =
                    templates.render(
                            LlmStage.INTERVIEW_FEEDBACK,
                            level,
                            Map.of(
                                    "stack", "Spring Boot, MyBatis, Vue 3",
                                    "projectName", "왜이코드",
                                    "question", input.question(),
                                    "keyPoints", input.keyPoints(),
                                    "concepts", input.concepts(),
                                    "evidence", input.evidence(),
                                    "answer", input.answer()));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("split", c.path("split").asString());
            row.put("case", c.path("id").asString());
            row.put("answer", a.path("id").asString());
            row.put("level", level.name());
            row.put("round", round);
            row.put("expected", a);
            row.put("evidence", input.evidence());
            row.put(
                    "feedback",
                    LlmJsonCall.call(
                                    llm,
                                    new LlmRequest(LlmStage.INTERVIEW_FEEDBACK, level, prompt),
                                    root -> InterviewFeedbackParser.parse(root, input))
                            .orElse(null));
            rows.add(row);
        }
        InterviewFeedbackParser.Parsed first =
                (InterviewFeedbackParser.Parsed) rows.get(0).get("feedback");
        rows.get(0)
                .put(
                        "match",
                        FeedbackAgreement.apply(
                                match(llm, q, a, path, content),
                                text,
                                first == null ? List.of() : first.conceptErrors()));
        if (judge != null) {
            judge(judge, rows, input, text, round);
        }
        return rows;
    }

    /** 점수(왜·트레이드오프)는 수준과 상관없는 프롬프트라 답마다 한 번만 잰다. */
    private InterviewMatch match(
            LlmClient llm, InterviewQuestionRow q, JsonNode a, String path, String content) {
        AnalysisSourceService sources = mock(AnalysisSourceService.class);
        when(sources.findAllFiles(anyLong()))
                .thenReturn(List.of(new QaFile(1, path, true, content)));
        InterviewAnswer answer = new InterviewAnswer();
        answer.setId(1L);
        answer.setAnswer(a.path("answer").asString());
        answer.setSource(AnswerSource.TEXT);
        return new InterviewMatchService(llm, templates, sources)
                .match(answer, q.getQuestion(), 1L, Level.JUNIOR)
                .orElse(null);
    }

    private void judge(
            LlmClient judge,
            List<Map<String, Object>> rows,
            InterviewFeedbackPrompts.Input input,
            String answer,
            int round) {
        List<Integer> order = new ArrayList<>(List.of(0, 1, 2));
        java.util.Collections.shuffle(order, new java.util.Random(answer.hashCode() * 31L + round));
        List<String> advice = new ArrayList<>();
        for (int i : order) {
            if (!(rows.get(i).get("feedback") instanceof InterviewFeedbackParser.Parsed p)) {
                return;
            }
            advice.add(p.advice());
        }
        String prompt =
                JUDGE.formatted(
                        input.question(),
                        input.evidence(),
                        input.answer(),
                        advice.get(0),
                        advice.get(1),
                        advice.get(2));
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                JsonNode root =
                        JSON.readTree(
                                judge.complete(
                                                new LlmRequest(
                                                        LlmStage.INTERVIEW_FEEDBACK, null, prompt))
                                        .content());
                for (int k = 0; k < 3; k++) {
                    JsonNode one = root.path(String.valueOf((char) ('A' + k)));
                    rows.get(order.get(k)).put("judgedLevel", one.path("level").asString(""));
                    rows.get(order.get(k)).put("useful", one.path("useful").asInt());
                }
                return;
            } catch (RuntimeException e) {
                System.out.printf("[interview-eval] 판정 실패 %s%n", e.getMessage());
            }
        }
    }

    private LlmClient counting(LlmClient delegate) {
        return request -> {
            for (int retry = 0; ; retry++) {
                try {
                    LlmResponse response = delegate.complete(request);
                    calls.incrementAndGet();
                    inputTokens.addAndGet(response.inputTokens());
                    outputTokens.addAndGet(response.outputTokens());
                    return response;
                } catch (RuntimeException e) {
                    if (retry >= 2) {
                        throw e;
                    }
                    try {
                        Thread.sleep(4000L * (retry + 1));
                    } catch (InterruptedException i) {
                        Thread.currentThread().interrupt();
                        throw e;
                    }
                }
            }
        };
    }

    private static String option(String name, String fallback) {
        String value = System.getProperty("interviewEval." + name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
