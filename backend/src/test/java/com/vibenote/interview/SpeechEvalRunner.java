package com.vibenote.interview;

import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.mock;

import com.vibenote.llm.LlmProperties;
import com.vibenote.llm.LlmUsageLogMapper;
import com.vibenote.llm.speech.OpenAiSpeechToTextClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * 받아쓰기 평가 러너 (UX-17 AC17). <b>사람이 요청할 때만</b> {@code ./gradlew interviewEval -Pkind=speech}로 실행한다
 * (실제 OpenAI 요금). {@code .harness/speech-eval/<질문>-<답>.wav}(면접 답안을 합성 음성으로 읽은 것)를 코드 이름을 알려 줄 때와 아닐
 * 때로 나눠 받아쓰고 {@code .harness/prompt-eval/speech.json}에 원문과 함께 남긴다. 집계는 {@code
 * scripts/speech-eval.mjs}.
 */
@Tag("prompt-eval")
class SpeechEvalRunner {

    private static final Path ROOT = Path.of("..").toAbsolutePath().normalize();
    private static final ObjectMapper JSON = JsonMapper.builder().build();
    private static final List<String> MODELS =
            List.of("gpt-4o-mini-transcribe", "gpt-4o-transcribe");

    @Test
    void run() throws Exception {
        StandardEnvironment environment = new StandardEnvironment();
        ConfigDataEnvironmentPostProcessor.applyTo(environment);
        LlmProperties.OpenAi props =
                Binder.get(environment).bindOrCreate("llm", LlmProperties.class).openai();
        assumeTrue(
                props != null && props.apiKey() != null && !props.apiKey().isBlank(),
                "OPENAI_API_KEY가 없어 건너뜀");
        JsonNode set =
                JSON.readTree(
                        Files.readString(
                                Path.of("src/test/resources/prompt-eval/interview-answers.json")));
        Path dir = ROOT.resolve(".harness/speech-eval");
        List<Future<Map<String, Object>>> jobs = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(6)) {
            for (JsonNode c : set.path("cases")) {
                InterviewQuestionRow q = new InterviewQuestionRow();
                q.setQuestion(c.path("question").asString());
                q.setKeyPoints(
                        c.path("keyPoints")
                                .valueStream()
                                .map(JsonNode::asString)
                                .toArray(String[]::new));
                q.setEvidence(
                        new InterviewEvidence[] {
                            new InterviewEvidence(1, c.path("file").asString(), 1, 1)
                        });
                String hint = TranscriptionHint.of(q);
                for (JsonNode a : c.path("answers")) {
                    String id = c.path("id").asString() + "-" + a.path("id").asString();
                    Path wav = dir.resolve(id + ".wav");
                    if (Files.exists(wav)) {
                        add(jobs, pool, props, wav, id, a.path("answer").asString(), hint);
                    }
                }
                if (c.path("id").asString().equals("login")) {
                    add(jobs, pool, props, dir.resolve("silence.wav"), "silence", "", hint);
                    addOffTopic(jobs, pool, props, dir, hint);
                }
            }
            for (Future<Map<String, Object>> job : jobs) {
                rows.add(job.get());
            }
        }
        Path out = ROOT.resolve(".harness/prompt-eval/speech.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(rows));
        System.out.printf("[speech-eval] rows=%d → %s%n", rows.size(), out);
    }

    /**
     * 질문과 다른 말·틀린 답·잡음만 있는 녹음 ({@code off-<이름>-<소리>.wav}, 말한 글은 {@code off.json}). 도움 글이 하지 않은
     * 말(정답)을 지어내게 하는지 본다. 정답을 읽은 녹음만으로는 드러나지 않는다.
     */
    private static void addOffTopic(
            List<Future<Map<String, Object>>> jobs,
            ExecutorService pool,
            LlmProperties.OpenAi props,
            Path dir,
            String hint)
            throws Exception {
        Path said = dir.resolve("off.json");
        if (!Files.exists(said)) {
            return;
        }
        JsonNode texts = JSON.readTree(Files.readString(said));
        try (Stream<Path> files = Files.list(dir)) {
            for (Path wav : files.filter(f -> f.toString().endsWith(".wav")).sorted().toList()) {
                String id = wav.getFileName().toString().replace(".wav", "");
                if (id.startsWith("off-")) {
                    String text = texts.path(id.split("-")[1]).asString("");
                    for (int i = 0; i < 3; i++) {
                        add(jobs, pool, props, wav, id, text, hint);
                    }
                }
            }
        }
    }

    /** 도움 글 없이 / 서비스가 보내는 도움 글({@link TranscriptionHint})로. */
    private static Map<String, String> hints(String hint) {
        Map<String, String> all = new LinkedHashMap<>();
        all.put("none", null);
        all.put("names", hint);
        return all;
    }

    private static void add(
            List<Future<Map<String, Object>>> jobs,
            ExecutorService pool,
            LlmProperties.OpenAi props,
            Path wav,
            String id,
            String reference,
            String hint) {
        for (String model : MODELS) {
            for (Map.Entry<String, String> kind : hints(hint).entrySet()) {
                jobs.add(
                        pool.submit(
                                () -> {
                                    SimpleClientHttpRequestFactory http =
                                            new SimpleClientHttpRequestFactory();
                                    http.setReadTimeout(Duration.ofSeconds(60));
                                    OpenAiSpeechToTextClient client =
                                            new OpenAiSpeechToTextClient(
                                                    RestClient.builder().requestFactory(http),
                                                    props.baseUrl(),
                                                    props.apiKey(),
                                                    model,
                                                    "ko",
                                                    mock(LlmUsageLogMapper.class));
                                    Map<String, Object> row = new LinkedHashMap<>();
                                    row.put("id", id);
                                    row.put("model", model);
                                    row.put("hinted", kind.getKey());
                                    row.put("reference", reference);
                                    try {
                                        String text =
                                                client.transcribe(
                                                                Files.readAllBytes(wav),
                                                                "wav",
                                                                kind.getValue(),
                                                                1L)
                                                        .text();
                                        row.put("text", text);
                                        row.put("echoed", TranscriptionHint.echoed(hint, text));
                                    } catch (RuntimeException e) {
                                        row.put("error", String.valueOf(e.getMessage()));
                                    }
                                    return row;
                                }));
            }
        }
    }
}
